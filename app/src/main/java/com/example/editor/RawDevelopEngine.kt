package com.example.editor

import android.graphics.Bitmap
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt

enum class RawWhiteBalancePreset(
    val labelEn: String,
    val labelId: String,
    val tempKelvin: Float,
    val tint: Float = 0f,
) {
    AS_SHOT("As Shot", "Asli", 5500f, 0f),
    DAYLIGHT("Daylight", "Siang", 5800f, 0f),
    CLOUDY("Cloudy", "Berawan", 6500f, 6f),
    SHADE("Shade", "Teduh", 7500f, 10f),
    TUNGSTEN("Tungsten", "Lampu", 3400f, -4f),
    FLUORESCENT("Neon", "Neon", 4200f, 16f),
}

enum class RawToneCurvePreset(
    val labelEn: String,
    val labelId: String,
) {
    LINEAR("Natural", "Natural"),
    FILMIC_S("Filmic S", "Filmic S"),
    HIGH_KEY("High Key", "Terang"),
    MATTE_SHADOW("Matte", "Matte"),
    PUNCHY("Punchy", "Kontras"),
}

data class RawDevelopParams(
    val tempKelvin: Float = 5500f,       // 2500K .. 10000K (5500K neutral)
    val wbTint: Float = 0f,              // -100 .. +100 (green <-> magenta)
    val highlightRecovery: Float = 0f,   // 0 .. 100 (soft-knee highlight compression)
    val clarity: Float = 0f,             // -100 .. +100 (local micro-contrast)
    val vibrance: Float = 0f,            // -100 .. +100 (skin-safe saturation)
    val dehaze: Float = 0f,              // 0 .. 100 (atmospheric haze removal)
    val lumaNr: Float = 0f,              // 0 .. 100 (edge-preserving luminance NR)
    val chromaNr: Float = 0f,            // 0 .. 100 (YCbCr color blotch suppression)
    val toneCurve: RawToneCurvePreset = RawToneCurvePreset.LINEAR,
) {
    val isActive: Boolean
        get() = abs(tempKelvin - 5500f) > 15f ||
            abs(wbTint) > 0.5f ||
            highlightRecovery > 0.5f ||
            abs(clarity) > 0.5f ||
            abs(vibrance) > 0.5f ||
            dehaze > 0.5f ||
            lumaNr > 0.5f ||
            chromaNr > 0.5f ||
            toneCurve != RawToneCurvePreset.LINEAR
}

/**
 * Pure-Kotlin RAW Develop pipeline providing extended controls beyond standard JPEG editing:
 * - White Balance Kelvin + Green/Magenta Tint
 * - Highlight Recovery (smooth soft-knee shoulder protecting sky/specular detail)
 * - Tone Curve Presets (Natural, Filmic S-Curve, High Key, Matte Shadow, Punchy)
 * - Dehaze (black-floor lifting + saturation compensation)
 * - Skin-safe Vibrance
 * - Clarity (local tonal micro-contrast)
 * - Separate Luminance NR & YCbCr Chroma NR (eliminates color noise while preserving sharp edges)
 */
object RawDevelopEngine {

    fun applyRawDevelop(source: Bitmap, params: RawDevelopParams): Bitmap {
        if (!params.isActive || source.width <= 1 || source.height <= 1) return source

        val w = source.width
        val h = source.height
        val pixels = IntArray(w * h)
        source.getPixels(pixels, 0, w, 0, 0, w, h)

        // 1. Precompute combined tone LUT (Highlight Recovery + Dehaze + Tone Curve)
        val lut = IntArray(256)
        val hiRec = (params.highlightRecovery / 100f).coerceIn(0f, 1f)
        val dh = (params.dehaze / 100f).coerceIn(0f, 1f)
        for (i in 0..255) {
            var x = i / 255f

            // Highlight recovery: pull bright shoulder smoothly downward without flattening midtones
            if (hiRec > 0.005f && x > 0.50f) {
                val t = ((x - 0.50f) / 0.50f).coerceIn(0f, 1f)
                x -= hiRec * 0.24f * (t * t)
            }

            // Dehaze: deepen veiling glare floor & increase upper-mid separation
            if (dh > 0.005f) {
                val blackLift = dh * 0.095f
                x = ((x - blackLift) / max(0.2f, 1f - blackLift)).coerceIn(0f, 1f)
                x = x.pow(1f + dh * 0.28f)
            }

            // Tone curve preset
            x = when (params.toneCurve) {
                RawToneCurvePreset.LINEAR -> x
                RawToneCurvePreset.FILMIC_S -> {
                    val s = x * x * (3f - 2f * x)
                    x * 0.35f + s * 0.65f
                }
                RawToneCurvePreset.HIGH_KEY -> x.pow(0.80f)
                RawToneCurvePreset.MATTE_SHADOW -> 0.06f + x * 0.90f * (0.85f + 0.15f * x)
                RawToneCurvePreset.PUNCHY -> {
                    val s = x * x * (3f - 2f * x)
                    (x * 0.18f + s * 0.82f).pow(1.06f)
                }
            }

            lut[i] = (x.coerceIn(0f, 1f) * 255f).roundToInt()
        }

        // 2. White Balance Kelvin & Tint multipliers + fused LUT & Vibrance (parallel across CPU cores)
        val kelvinDelta = ((params.tempKelvin - 5500f) / 4500f).coerceIn(-1f, 1f)
        val tintDelta = (params.wbTint / 100f).coerceIn(-1f, 1f)
        val rGain = (1f + kelvinDelta * 0.24f + tintDelta * 0.08f).coerceIn(0.65f, 1.45f)
        val gGain = (1f - tintDelta * 0.14f).coerceIn(0.75f, 1.30f)
        val bGain = (1f - kelvinDelta * 0.26f + tintDelta * 0.08f).coerceIn(0.65f, 1.45f)

        // Fold WB gain directly into per-channel 256-entry LUTs when vibrance isn't active
        val vib = (params.vibrance / 100f).coerceIn(-1f, 1f)
        val satAmount = vib + dh * 0.22f
        val needSat = abs(satAmount) > 0.005f

        val lutR = FloatArray(256) { lut[it] * rGain }
        val lutG = FloatArray(256) { lut[it] * gGain }
        val lutB = FloatArray(256) { lut[it] * bGain }
        val lutRi = IntArray(256) { lutR[it].roundToInt().coerceIn(0, 255) }
        val lutGi = IntArray(256) { lutG[it].roundToInt().coerceIn(0, 255) }
        val lutBi = IntArray(256) { lutB[it].roundToInt().coerceIn(0, 255) }

        ParallelPixels.parallelRange(0, h) { startY, endY ->
            val startIdx = startY * w
            val endIdx = endY * w
            if (!needSat) {
                for (idx in startIdx until endIdx) {
                    val c = pixels[idx]
                    val a = c and 0xFF000000.toInt()
                    pixels[idx] = a or
                        (lutRi[(c ushr 16) and 0xFF] shl 16) or
                        (lutGi[(c ushr 8) and 0xFF] shl 8) or
                        lutBi[c and 0xFF]
                }
            } else {
                val satPositive = satAmount > 0f
                val satScaled = satAmount * 0.85f
                for (idx in startIdx until endIdx) {
                    val c = pixels[idx]
                    val a = c and 0xFF000000.toInt()
                    var r = lutR[(c ushr 16) and 0xFF]
                    var g = lutG[(c ushr 8) and 0xFF]
                    var b = lutB[c and 0xFF]

                    val maxC = max(r, max(g, b))
                    val minC = min(r, min(g, b))
                    val sat = if (maxC > 0.5f) (maxC - minC) / maxC else 0f
                    val luma = 0.2126f * r + 0.7152f * g + 0.0722f * b
                    val isSkin = r > g && g >= b && (r - b) > 15f
                    val skinMask = if (isSkin) 0.55f else 1f
                    val boost = 1f + (if (satPositive) (1f - sat) * satScaled * skinMask else satScaled)
                    r = luma + (r - luma) * boost
                    g = luma + (g - luma) * boost
                    b = luma + (b - luma) * boost

                    val ri = r.toInt().coerceIn(0, 255)
                    val gi = g.toInt().coerceIn(0, 255)
                    val bi = b.toInt().coerceIn(0, 255)
                    pixels[idx] = a or (ri shl 16) or (gi shl 8) or bi
                }
            }
        }

        val totalPx = w * h

        // 3. Separate YCbCr Chroma NR using precomputed fixed-point luma/chroma arrays
        //    (eliminates 9×–25× redundant float YCbCr conversions per pixel!)
        if (params.chromaNr > 0.5f && w > 4 && h > 4) {
            val strength = (params.chromaNr / 100f).coerceIn(0f, 1f)
            val strengthQ8 = (strength * 256f).roundToInt()
            val radius = if (strength > 0.55f) 2 else 1
            val yBuf = ShortArray(totalPx)
            val cbBuf = ShortArray(totalPx)
            val crBuf = ShortArray(totalPx)

            // Parallel precompute of fixed-point Y, Cb, Cr (× 256 precision -> accurate to ~0.004)
            ParallelPixels.parallelRange(0, h) { startY, endY ->
                val s = startY * w
                val e = endY * w
                for (i in s until e) {
                    val c = pixels[i]
                    val r = (c ushr 16) and 0xFF
                    val g = (c ushr 8) and 0xFF
                    val b = c and 0xFF
                    yBuf[i] = ((77 * r + 150 * g + 29 * b) shr 8).toShort()
                    cbBuf[i] = ((-43 * r - 85 * g + 128 * b) shr 8).toShort()
                    crBuf[i] = ((128 * r - 107 * g - 21 * b) shr 8).toShort()
                }
            }

            // Parallel edge-preserving chroma box average (zero floats in inner loop!)
            ParallelPixels.parallelRange(radius, h - radius) { startY, endY ->
                for (y in startY until endY) {
                    val row = y * w
                    for (x in radius until w - radius) {
                        val i = row + x
                        val a = pixels[i] and 0xFF000000.toInt()
                        val y0 = yBuf[i].toInt()
                        val cb0 = cbBuf[i].toInt()
                        val cr0 = crBuf[i].toInt()

                        var cbSum = cb0
                        var crSum = cr0
                        var wSum = 1
                        var dy = -radius
                        while (dy <= radius) {
                            val nr = (y + dy) * w + x
                            var dx = -radius
                            while (dx <= radius) {
                                if (dx != 0 || dy != 0) {
                                    val ni = nr + dx
                                    val dyAbs = abs(yBuf[ni].toInt() - y0)
                                    if (dyAbs < 38) {
                                        cbSum += cbBuf[ni].toInt()
                                        crSum += crBuf[ni].toInt()
                                        wSum++
                                    }
                                }
                                dx++
                            }
                            dy++
                        }
                        val cbAvg = cbSum / wSum
                        val crAvg = crSum / wSum
                        val cbOut = cb0 + (((cbAvg - cb0) * strengthQ8) shr 8)
                        val crOut = cr0 + (((crAvg - cr0) * strengthQ8) shr 8)

                        // Fixed-point YCbCr -> RGB (× 256)
                        val rOut = (y0 + ((359 * crOut) shr 8)).coerceIn(0, 255)
                        val gOut = (y0 - ((88 * cbOut + 183 * crOut) shr 8)).coerceIn(0, 255)
                        val bOut = (y0 + ((454 * cbOut) shr 8)).coerceIn(0, 255)
                        pixels[i] = a or (rOut shl 16) or (gOut shl 8) or bOut
                    }
                }
            }
        }

        val needLumaNr = params.lumaNr > 0.5f && w > 2 && h > 2
        val needClarity = abs(params.clarity) > 0.5f && w > 4 && h > 4
        var scratch: IntArray? = null

        // 4. Edge-preserving Luminance NR (parallel across CPU cores, integer inner loop)
        if (needLumaNr) {
            val strengthQ8 = (((params.lumaNr / 100f).coerceIn(0f, 1f) * 0.85f) * 256f).roundToInt()
            val threshold = (14f + ((params.lumaNr / 100f).coerceIn(0f, 1f) * 0.85f) * 30f).roundToInt()
            val src = pixels.copyOf()
            scratch = src

            ParallelPixels.parallelRange(1, h - 1) { startY, endY ->
                for (y in startY until endY) {
                    val row = y * w
                    val rowUp = row - w
                    val rowDn = row + w
                    for (x in 1 until w - 1) {
                        val i = row + x
                        val c = src[i]
                        val a = c and 0xFF000000.toInt()
                        val r0 = (c ushr 16) and 0xFF
                        val g0 = (c ushr 8) and 0xFF
                        val b0 = c and 0xFF
                        val lum0 = (r0 + (g0 shl 1) + b0) shr 2

                        var lumSum = lum0
                        var cnt = 1

                        var n = src[rowUp + x - 1]
                        var nl = (((n ushr 16) and 0xFF) + (((n ushr 8) and 0xFF) shl 1) + (n and 0xFF)) shr 2
                        if (abs(nl - lum0) <= threshold) { lumSum += nl; cnt++ }

                        n = src[rowUp + x]
                        nl = (((n ushr 16) and 0xFF) + (((n ushr 8) and 0xFF) shl 1) + (n and 0xFF)) shr 2
                        if (abs(nl - lum0) <= threshold) { lumSum += nl; cnt++ }

                        n = src[rowUp + x + 1]
                        nl = (((n ushr 16) and 0xFF) + (((n ushr 8) and 0xFF) shl 1) + (n and 0xFF)) shr 2
                        if (abs(nl - lum0) <= threshold) { lumSum += nl; cnt++ }

                        n = src[i - 1]
                        nl = (((n ushr 16) and 0xFF) + (((n ushr 8) and 0xFF) shl 1) + (n and 0xFF)) shr 2
                        if (abs(nl - lum0) <= threshold) { lumSum += nl; cnt++ }

                        n = src[i + 1]
                        nl = (((n ushr 16) and 0xFF) + (((n ushr 8) and 0xFF) shl 1) + (n and 0xFF)) shr 2
                        if (abs(nl - lum0) <= threshold) { lumSum += nl; cnt++ }

                        n = src[rowDn + x - 1]
                        nl = (((n ushr 16) and 0xFF) + (((n ushr 8) and 0xFF) shl 1) + (n and 0xFF)) shr 2
                        if (abs(nl - lum0) <= threshold) { lumSum += nl; cnt++ }

                        n = src[rowDn + x]
                        nl = (((n ushr 16) and 0xFF) + (((n ushr 8) and 0xFF) shl 1) + (n and 0xFF)) shr 2
                        if (abs(nl - lum0) <= threshold) { lumSum += nl; cnt++ }

                        n = src[rowDn + x + 1]
                        nl = (((n ushr 16) and 0xFF) + (((n ushr 8) and 0xFF) shl 1) + (n and 0xFF)) shr 2
                        if (abs(nl - lum0) <= threshold) { lumSum += nl; cnt++ }

                        val delta = ((lumSum / cnt - lum0) * strengthQ8) shr 8
                        val rOut = (r0 + delta).coerceIn(0, 255)
                        val gOut = (g0 + delta).coerceIn(0, 255)
                        val bOut = (b0 + delta).coerceIn(0, 255)
                        pixels[i] = a or (rOut shl 16) or (gOut shl 8) or bOut
                    }
                }
            }
        }

        // 5. Clarity (local midtone micro-contrast, unrolled zero-allocation ring, parallel rows)
        if (needClarity) {
            val amount = (params.clarity / 100f) * 0.85f
            val src = if (scratch != null) {
                System.arraycopy(pixels, 0, scratch, 0, totalPx)
                scratch
            } else {
                pixels.copyOf()
            }
            val w2 = w shl 1
            val o0 = -w2 - 2
            val o1 = -w2
            val o2 = -w2 + 2
            val o3 = -2
            val o4 = 2
            val o5 = w2 - 2
            val o6 = w2
            val o7 = w2 + 2

            ParallelPixels.parallelRange(2, h - 2) { startY, endY ->
                for (y in startY until endY) {
                    val row = y * w
                    for (x in 2 until w - 2) {
                        val i = row + x
                        val c = src[i]
                        val a = c and 0xFF000000.toInt()
                        val r0 = (c ushr 16) and 0xFF
                        val g0 = (c ushr 8) and 0xFF
                        val b0 = c and 0xFF
                        val lum0 = (r0 + (g0 shl 1) + b0) shr 2

                        var nc = src[i + o0]
                        var ring = (((nc ushr 16) and 0xFF) + (((nc ushr 8) and 0xFF) shl 1) + (nc and 0xFF)) shr 2
                        nc = src[i + o1]
                        ring += (((nc ushr 16) and 0xFF) + (((nc ushr 8) and 0xFF) shl 1) + (nc and 0xFF)) shr 2
                        nc = src[i + o2]
                        ring += (((nc ushr 16) and 0xFF) + (((nc ushr 8) and 0xFF) shl 1) + (nc and 0xFF)) shr 2
                        nc = src[i + o3]
                        ring += (((nc ushr 16) and 0xFF) + (((nc ushr 8) and 0xFF) shl 1) + (nc and 0xFF)) shr 2
                        nc = src[i + o4]
                        ring += (((nc ushr 16) and 0xFF) + (((nc ushr 8) and 0xFF) shl 1) + (nc and 0xFF)) shr 2
                        nc = src[i + o5]
                        ring += (((nc ushr 16) and 0xFF) + (((nc ushr 8) and 0xFF) shl 1) + (nc and 0xFF)) shr 2
                        nc = src[i + o6]
                        ring += (((nc ushr 16) and 0xFF) + (((nc ushr 8) and 0xFF) shl 1) + (nc and 0xFF)) shr 2
                        nc = src[i + o7]
                        ring += (((nc ushr 16) and 0xFF) + (((nc ushr 8) and 0xFF) shl 1) + (nc and 0xFF)) shr 2

                        val blurLum = ring shr 3
                        val normL = lum0 * (1f / 255f)
                        val midMask = 4f * normL * (1f - normL)
                        val delta = ((lum0 - blurLum) * amount * (0.35f + 0.65f * midMask)).toInt()

                        val rOut = (r0 + delta).coerceIn(0, 255)
                        val gOut = (g0 + delta).coerceIn(0, 255)
                        val bOut = (b0 + delta).coerceIn(0, 255)
                        pixels[i] = a or (rOut shl 16) or (gOut shl 8) or bOut
                    }
                }
            }
        }

        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        out.setPixels(pixels, 0, w, 0, 0, w, h)
        return out
    }
}
