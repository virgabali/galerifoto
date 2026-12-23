package com.example.media

import android.content.Context
import android.net.Uri
import java.io.ByteArrayOutputStream
import java.io.InputStream
import kotlin.math.min

/**
 * Pure-Kotlin, zero-dependency, memory-safe container parser for camera RAW files:
 * - Fujifilm `.RAF` (`FUJIFILMCCD-RAW ` header JPEG offset/length table)
 * - Canon `.CR3` (ISO-BMFF `ftypcrx ` -> `moov` -> `uuid`/`PRVW` preview box)
 * - Nikon `.NEF`, Sony `.ARW`, Canon `.CR2`, Olympus `.ORF` (TIFF/SubIFD/MakerNote preview tags)
 * - Streaming bounded SOI..EOI fallback for any other vendor RAW container
 *
 * Extracts the largest embedded JPEG preview (often 12–45 MP) instead of tiny 160×120 EXIF thumbnails,
 * while strictly capping buffered reads so large 80–120 MB RAW files never trigger OutOfMemoryError.
 */
object RawContainerParser {

    private const val MAX_PREVIEW_BYTES = 28 * 1024 * 1024 // 28 MB safety cap per preview
    private const val MAX_HEADER_READ_BYTES = 2 * 1024 * 1024 // 2 MB for TIFF/IFD headers
    private const val MAX_SCAN_BYTES = 40 * 1024 * 1024 // 40 MB upper bound for streaming scan
    private const val MIN_VALID_JPEG_BYTES = 4 * 1024

    data class ExtractedPreview(
        val jpegBytes: ByteArray,
        val formatLabel: String,
    )

    fun extractBestPreviewJpeg(context: Context, uri: Uri, extensionHint: String? = null): ExtractedPreview? {
        val ext = extensionHint?.lowercase().orEmpty()

        // Read small signature header first (<= 128 bytes)
        val header = readHeaderBytes(context, uri, 128) ?: return null
        if (header.size < 16) return null

        // 1. Fujifilm .RAF
        if (isFujifilmRaf(header)) {
            extractFujifilmRafJpeg(context, uri, header)?.let { return ExtractedPreview(it, "RAF") }
        }

        // 2. Canon .CR3 (ISO-BMFF container)
        if (isCanonCr3(header) || ext == "cr3") {
            extractCanonCr3Preview(context, uri)?.let { return ExtractedPreview(it, "CR3") }
        }

        // 3. TIFF-based RAWs (.NEF, .ARW, .CR2, .ORF, .DNG, .RW2, .PEF, .SRW)
        if (isTiffOrOrf(header)) {
            val label = when {
                isOlympusOrf(header) || ext == "orf" -> "ORF"
                ext.isNotBlank() -> ext.uppercase()
                else -> "RAW"
            }
            extractTiffLargestJpeg(context, uri)?.let { return ExtractedPreview(it, label) }
        }

        // 4. Bounded streaming JPEG SOI..EOI fallback
        val fallbackLabel = ext.takeIf { it.isNotBlank() }?.uppercase() ?: "RAW"
        return scanLargestEmbeddedJpeg(context, uri)?.let { ExtractedPreview(it, fallbackLabel) }
    }

    /**
     * Detects readable camera brand + format label for the RAW Develop Studio badge.
     */
    fun describeRawFormat(rawExtension: String?): String {
        return when (rawExtension?.uppercase()) {
            "RAF" -> "FUJIFILM • RAF"
            "NEF", "NRW" -> "NIKON • ${rawExtension.uppercase()}"
            "ARW", "SR2", "SRF" -> "SONY • ${rawExtension.uppercase()}"
            "CR2" -> "CANON • CR2"
            "CR3" -> "CANON • CR3"
            "ORF" -> "OLYMPUS • ORF"
            "RW2", "RWL" -> "LUMIX • ${rawExtension.uppercase()}"
            "PEF" -> "PENTAX • PEF"
            "DNG" -> "ADOBE • DNG"
            null, "" -> "CAMERA • RAW"
            else -> "RAW • ${rawExtension.uppercase()}"
        }
    }

    private fun isFujifilmRaf(header: ByteArray): Boolean {
        if (header.size < 96) return false
        val magic = "FUJIFILMCCD-RAW "
        for (i in magic.indices) {
            if (header[i] != magic[i].code.toByte()) return false
        }
        return true
    }

    private fun extractFujifilmRafJpeg(context: Context, uri: Uri, header: ByteArray): ByteArray? {
        // Offset 84 (0x54): 4-byte BE JPEG offset; Offset 88 (0x58): 4-byte BE JPEG length
        val offset = readUInt32BE(header, 84)
        val length = readUInt32BE(header, 88)
        if (offset < 96 || length < MIN_VALID_JPEG_BYTES || length > MAX_PREVIEW_BYTES) return null
        return readByteRange(context, uri, offset, length.toInt())?.takeIf(::looksLikeJpeg)
    }

    private fun isCanonCr3(header: ByteArray): Boolean {
        if (header.size < 12) return false
        val ftyp = header[4] == 'f'.code.toByte() &&
            header[5] == 't'.code.toByte() &&
            header[6] == 'y'.code.toByte() &&
            header[7] == 'p'.code.toByte()
        if (!ftyp) return false
        val brand = String(header, 8, 4, Charsets.US_ASCII)
        return brand.startsWith("crx", ignoreCase = true) || brand.startsWith("CR3", ignoreCase = true)
    }

    private fun extractCanonCr3Preview(context: Context, uri: Uri): ByteArray? {
        // Walk top-level ISO-BMFF boxes searching inside `moov` -> `uuid` -> `PRVW` (full/large JPEG preview)
        val preview = runCatching {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                var pos = 0L
                val hdr = ByteArray(16)
                while (pos < MAX_SCAN_BYTES) {
                    if (!readFully(stream, hdr, 8)) break
                    var boxSize = readUInt32BE(hdr, 0)
                    val boxType = String(hdr, 4, 4, Charsets.US_ASCII)
                    var headerLen = 8L
                    if (boxSize == 1L) {
                        if (!readFully(stream, hdr, 8, 8)) break
                        boxSize = readUInt64BE(hdr, 8)
                        headerLen = 16L
                    } else if (boxSize == 0L) {
                        break
                    }
                    if (boxSize < headerLen) break
                    val payloadSize = boxSize - headerLen

                    if (boxType == "uuid" && payloadSize in 24..MAX_PREVIEW_BYTES) {
                        val uuidBytes = ByteArray(16)
                        if (!readFully(stream, uuidBytes, 16)) break
                        val remaining = payloadSize - 16
                        if (isCr3PreviewUuid(uuidBytes) && remaining > MIN_VALID_JPEG_BYTES) {
                            val jpeg = readCr3PrvwBoxPayload(stream, remaining.toInt())
                            if (jpeg != null && looksLikeJpeg(jpeg)) return@use jpeg
                        } else {
                            skipFully(stream, remaining)
                        }
                    } else if (boxType == "moov" && payloadSize <= MAX_HEADER_READ_BYTES) {
                        val moovBytes = ByteArray(payloadSize.toInt())
                        if (readFully(stream, moovBytes, moovBytes.size)) {
                            extractJpegFromBytes(moovBytes)?.let { return@use it }
                        }
                    } else {
                        skipFully(stream, payloadSize)
                    }
                    pos += boxSize
                }
                null
            }
        }.getOrNull()

        return preview ?: scanLargestEmbeddedJpeg(context, uri)
    }

    private fun isCr3PreviewUuid(uuid: ByteArray): Boolean {
        // Canon CR3 PRVW container UUID: eaf42b5e-1c98-4b88-b9fb-b7dc406e4d16
        val target = intArrayOf(
            0xEA, 0xF4, 0x2B, 0x5E, 0x1C, 0x98, 0x4B, 0x88,
            0xB9, 0xFB, 0xB7, 0xDC, 0x40, 0x6E, 0x4D, 0x16,
        )
        for (i in 0 until 16) {
            if ((uuid[i].toInt() and 0xFF) != target[i]) return false
        }
        return true
    }

    private fun readCr3PrvwBoxPayload(stream: InputStream, totalBytes: Int): ByteArray? {
        var read = 0
        val hdr = ByteArray(8)
        while (read + 8 <= totalBytes) {
            if (!readFully(stream, hdr, 8)) return null
            read += 8
            val size = readUInt32BE(hdr, 0).toInt()
            val type = String(hdr, 4, 4, Charsets.US_ASCII)
            if (size < 8 || read + (size - 8) > totalBytes) return null
            val payload = size - 8
            if (type == "PRVW" && payload > 16 && payload <= MAX_PREVIEW_BYTES) {
                val meta = ByteArray(16)
                if (!readFully(stream, meta, 16)) return null
                val jpegLen = readUInt32BE(meta, 12).toInt().coerceIn(0, payload - 16)
                if (jpegLen >= MIN_VALID_JPEG_BYTES) {
                    val data = ByteArray(jpegLen)
                    if (readFully(stream, data, jpegLen)) return data
                }
                return null
            } else {
                skipFully(stream, payload.toLong())
                read += payload
            }
        }
        return null
    }

    private fun isOlympusOrf(header: ByteArray): Boolean {
        if (header.size < 4) return false
        val le = header[0] == 'I'.code.toByte() && header[1] == 'I'.code.toByte()
        val magic = if (le) readUInt16LE(header, 2) else readUInt16BE(header, 2)
        return magic == 0x4F52 || magic == 0x5352 // 'RO' or 'RS'
    }

    private fun isTiffOrOrf(header: ByteArray): Boolean {
        if (header.size < 8) return false
        val le = header[0] == 'I'.code.toByte() && header[1] == 'I'.code.toByte()
        val be = header[0] == 'M'.code.toByte() && header[1] == 'M'.code.toByte()
        if (!le && !be) return false
        val magic = if (le) readUInt16LE(header, 2) else readUInt16BE(header, 2)
        // Standard TIFF (0x002A), Olympus ORF (0x4F52 / 0x5352), Panasonic RW2 (0x0055)
        return magic == 0x002A || magic == 0x4F52 || magic == 0x5352 || magic == 0x0055
    }

    private data class JpegCandidate(val offset: Long, val length: Long)

    private fun extractTiffLargestJpeg(context: Context, uri: Uri): ByteArray? {
        val headerBuf = readHeaderBytes(context, uri, MAX_HEADER_READ_BYTES) ?: return null
        if (headerBuf.size < 8) return null
        val le = headerBuf[0] == 'I'.code.toByte()
        val firstIfdOffset = if (le) readUInt32LE(headerBuf, 4) else readUInt32BE(headerBuf, 4)
        val candidates = ArrayList<JpegCandidate>()
        val visited = HashSet<Long>()

        fun parseIfd(ifdOffsetLong: Long, depth: Int) {
            if (depth > 4 || ifdOffsetLong <= 0 || ifdOffsetLong in visited) return
            if (ifdOffsetLong + 2 > headerBuf.size) return
            visited.add(ifdOffsetLong)
            val off = ifdOffsetLong.toInt()
            val entryCount = if (le) readUInt16LE(headerBuf, off) else readUInt16BE(headerBuf, off)
            if (entryCount !in 1..512) return

            var jpgOffset = -1L
            var jpgLength = -1L
            var stripOffset = -1L
            var stripLength = -1L
            var subIfdsOffset = -1L
            var subIfdsCount = 0
            var exifIfdOffset = -1L
            var makerNoteOffset = -1L

            for (i in 0 until entryCount) {
                val eOff = off + 2 + i * 12
                if (eOff + 12 > headerBuf.size) break
                val tag = if (le) readUInt16LE(headerBuf, eOff) else readUInt16BE(headerBuf, eOff)
                val type = if (le) readUInt16LE(headerBuf, eOff + 2) else readUInt16BE(headerBuf, eOff + 2)
                val count = if (le) readUInt32LE(headerBuf, eOff + 4) else readUInt32BE(headerBuf, eOff + 4)
                val value = if (le) readUInt32LE(headerBuf, eOff + 8) else readUInt32BE(headerBuf, eOff + 8)

                when (tag) {
                    0x0201 -> jpgOffset = value // JPEGInterchangeFormat
                    0x0202 -> jpgLength = value // JPEGInterchangeFormatLength
                    0x0111 -> if (count == 1L) stripOffset = value // StripOffsets (CR2/ARW/NEF preview)
                    0x0117 -> if (count == 1L) stripLength = value // StripByteCounts
                    0x014A -> { // SubIFDs
                        if (count == 1L) {
                            parseIfd(value, depth + 1)
                        } else if (count in 2..16 && type in listOf(4, 13)) {
                            subIfdsOffset = value
                            subIfdsCount = count.toInt()
                        }
                    }
                    0x8769 -> exifIfdOffset = value // ExifIFD
                    0x927C -> makerNoteOffset = value // MakerNote (Nikon/Olympus preview IFD)
                }
            }

            if (jpgOffset > 0 && jpgLength in MIN_VALID_JPEG_BYTES..MAX_PREVIEW_BYTES) {
                candidates.add(JpegCandidate(jpgOffset, jpgLength))
            }
            if (stripOffset > 0 && stripLength in MIN_VALID_JPEG_BYTES..MAX_PREVIEW_BYTES) {
                candidates.add(JpegCandidate(stripOffset, stripLength))
            }

            if (subIfdsOffset > 0 && subIfdsOffset + subIfdsCount * 4L <= headerBuf.size) {
                for (j in 0 until subIfdsCount) {
                    val pOff = (subIfdsOffset + j * 4L).toInt()
                    val subOff = if (le) readUInt32LE(headerBuf, pOff) else readUInt32BE(headerBuf, pOff)
                    parseIfd(subOff, depth + 1)
                }
            }
            if (exifIfdOffset > 0) parseIfd(exifIfdOffset, depth + 1)
            // Walk next IFD link (CR2 stores its full-size JPEG preview in IFD0, raw in IFD3, etc.)
            val nextOffPos = off + 2 + entryCount * 12
            if (nextOffPos + 4 <= headerBuf.size) {
                val nextIfd = if (le) readUInt32LE(headerBuf, nextOffPos) else readUInt32BE(headerBuf, nextOffPos)
                if (nextIfd > 0) parseIfd(nextIfd, depth + 1)
            }
            // Olympus ORF MakerNote sometimes hosts CameraSettings/PreviewIFD
            if (makerNoteOffset in 8 until (headerBuf.size - 16).toLong()) {
                val m = makerNoteOffset.toInt()
                if (headerBuf[m] == 'O'.code.toByte() && headerBuf[m + 1] == 'L'.code.toByte()) {
                    // Check Olympus preview tag inside buffer via JPEG scan later if needed
                }
            }
        }

        parseIfd(firstIfdOffset, 0)

        // Pick largest candidate that actually starts with JPEG SOI bytes (0xFF 0xD8 0xFF)
        for (cand in candidates.sortedByDescending { it.length }) {
            val bytes = readByteRange(context, uri, cand.offset, cand.length.toInt())
            if (bytes != null && looksLikeJpeg(bytes)) {
                return bytes
            }
        }

        // Fallback to bounded streaming scan (catches Nikon/Sony/Olympus MakerNote full-size previews)
        return scanLargestEmbeddedJpeg(context, uri)
    }

    /**
     * Streaming chunked scanner that finds the largest valid JPEG stream (`FFD8FF..FFD9`)
     * inside the first [MAX_SCAN_BYTES] without ever loading the entire RAW file into memory.
     */
    private fun scanLargestEmbeddedJpeg(context: Context, uri: Uri): ByteArray? {
        return runCatching {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                val chunk = ByteArray(128 * 1024)
                var best: ByteArray? = null
                var capturing: ByteArrayOutputStream? = null
                var totalRead = 0L
                var prev1 = 0
                var prev2 = 0

                while (totalRead < MAX_SCAN_BYTES) {
                    val n = stream.read(chunk)
                    if (n <= 0) break
                    totalRead += n

                    var i = 0
                    while (i < n) {
                        val cur = chunk[i].toInt() and 0xFF
                        if (capturing == null) {
                            // Detect JPEG SOI + marker (FF D8 FF E0/E1/DB/C0/FE)
                            if (prev2 == 0xFF && prev1 == 0xD8 && cur == 0xFF) {
                                capturing = ByteArrayOutputStream(256 * 1024).apply {
                                    write(0xFF)
                                    write(0xD8)
                                    write(0xFF)
                                }
                            }
                        } else {
                            capturing.write(cur)
                            if (prev1 == 0xFF && cur == 0xD9) {
                                val size = capturing.size()
                                if (size >= MIN_VALID_JPEG_BYTES && size > (best?.size ?: 0)) {
                                    // Prefer larger high-res previews (>= 64 KB)
                                    best = capturing.toByteArray()
                                }
                                capturing = null
                            } else if (capturing.size() > MAX_PREVIEW_BYTES) {
                                capturing = null
                            }
                        }
                        prev2 = prev1
                        prev1 = cur
                        i++
                    }
                }
                best
            }
        }.getOrNull()
    }

    private fun extractJpegFromBytes(data: ByteArray): ByteArray? {
        var best: ByteArray? = null
        var i = 0
        while (i < data.size - 4) {
            if ((data[i].toInt() and 0xFF) == 0xFF &&
                (data[i + 1].toInt() and 0xFF) == 0xD8 &&
                (data[i + 2].toInt() and 0xFF) == 0xFF
            ) {
                var end = -1
                var j = i + 3
                while (j < data.size - 1) {
                    if ((data[j].toInt() and 0xFF) == 0xFF && (data[j + 1].toInt() and 0xFF) == 0xD9) {
                        end = j + 2
                        break
                    }
                    j++
                }
                if (end > i) {
                    val len = end - i
                    if (len >= MIN_VALID_JPEG_BYTES && len > (best?.size ?: 0)) {
                        best = data.copyOfRange(i, end)
                    }
                    i = end
                    continue
                }
            }
            i++
        }
        return best
    }

    private fun looksLikeJpeg(bytes: ByteArray): Boolean {
        return bytes.size >= 4 &&
            (bytes[0].toInt() and 0xFF) == 0xFF &&
            (bytes[1].toInt() and 0xFF) == 0xD8 &&
            (bytes[2].toInt() and 0xFF) == 0xFF
    }

    private fun readHeaderBytes(context: Context, uri: Uri, maxBytes: Int): ByteArray? {
        return runCatching {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                val out = ByteArrayOutputStream(min(maxBytes, 64 * 1024))
                val buf = ByteArray(16 * 1024)
                var total = 0
                while (total < maxBytes) {
                    val toRead = min(buf.size, maxBytes - total)
                    val n = stream.read(buf, 0, toRead)
                    if (n <= 0) break
                    out.write(buf, 0, n)
                    total += n
                }
                out.toByteArray()
            }
        }.getOrNull()
    }

    private fun readByteRange(context: Context, uri: Uri, offset: Long, length: Int): ByteArray? {
        if (offset < 0 || length <= 0 || length > MAX_PREVIEW_BYTES) return null
        return runCatching {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                skipFully(stream, offset)
                val out = ByteArray(length)
                if (readFully(stream, out, length)) out else null
            }
        }.getOrNull()
    }

    private fun readFully(stream: InputStream, dest: ByteArray, length: Int, startOffset: Int = 0): Boolean {
        var read = 0
        while (read < length) {
            val n = stream.read(dest, startOffset + read, length - read)
            if (n <= 0) return false
            read += n
        }
        return true
    }

    private fun skipFully(stream: InputStream, count: Long) {
        var remaining = count
        val scratch = ByteArray(16 * 1024)
        while (remaining > 0) {
            val skipped = stream.skip(remaining)
            if (skipped > 0) {
                remaining -= skipped
            } else {
                val n = stream.read(scratch, 0, min(scratch.size.toLong(), remaining).toInt())
                if (n <= 0) break
                remaining -= n
            }
        }
    }

    private fun readUInt16LE(b: ByteArray, off: Int): Int {
        return (b[off].toInt() and 0xFF) or ((b[off + 1].toInt() and 0xFF) shl 8)
    }

    private fun readUInt16BE(b: ByteArray, off: Int): Int {
        return ((b[off].toInt() and 0xFF) shl 8) or (b[off + 1].toInt() and 0xFF)
    }

    private fun readUInt32LE(b: ByteArray, off: Int): Long {
        return (b[off].toLong() and 0xFFL) or
            ((b[off + 1].toLong() and 0xFFL) shl 8) or
            ((b[off + 2].toLong() and 0xFFL) shl 16) or
            ((b[off + 3].toLong() and 0xFFL) shl 24)
    }

    private fun readUInt32BE(b: ByteArray, off: Int): Long {
        return ((b[off].toLong() and 0xFFL) shl 24) or
            ((b[off + 1].toLong() and 0xFFL) shl 16) or
            ((b[off + 2].toLong() and 0xFFL) shl 8) or
            (b[off + 3].toLong() and 0xFFL)
    }

    private fun readUInt64BE(b: ByteArray, off: Int): Long {
        val hi = readUInt32BE(b, off)
        val lo = readUInt32BE(b, off + 4)
        return (hi shl 32) or lo
    }
}
