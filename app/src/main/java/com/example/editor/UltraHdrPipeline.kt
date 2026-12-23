package com.example.editor

import android.graphics.Bitmap
import android.graphics.Gainmap
import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.os.Build
import androidx.annotation.RequiresApi
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt

/**
 * Compact scene analysis parameters produced in < 5ms from a 256×256 downsampled copy.
 * Shared identically by the GPU AGSL RuntimeShader preview (Android 13+),
 * the seam-free tile-based exporter (all Android versions), and the Android 14+ Gainmap builder.
 */
data class UltraHdrParams(
    val gainR: Float = 1f,
    val gainG: Float = 1f,
    val gainB: Float = 1f,
    val stretchLow: Float = 0f,       // 0..1 normalized
    val invRange: Float = 1f,         // 1 / (stretchHigh - stretchLow)
    val shadowLift: Float = 0.22f,
    val highlightRecover: Float = 0.16f,
    val sCurveMix: Float = 0.20f,
    val estNoise: Float = 4f,
    val lumaEdgeSigma: Float = 0.08f, // 0..1 normalized
    val chromaEdgeSigma: Float = 0.13f,
    val denoiseMix: Float = 0.30f,
    val coringThresh: Float = 0.02f,  // 0..1 normalized
    val sharpAmount: Float = 0.38f,
    val vibrance: Float = 0.20f,
    val meanLum: Float = 0.5f,
    val pHigh: Float = 0.96f,
)

object UltraHdrPipeline {

    private const val ANALYSIS_MAX_DIM = 256
    private const val EXPORT_TILE_SIZE = 512

    /**
     * Step 1: Fast (< 5ms) downsampled scene & histogram analysis.
     * Computes Auto White Balance, dynamic-range percentiles, adaptive shadow/highlight
     * curve parameters, and flat-patch noise variance.
     */
    fun analyzeImage(source: Bitmap): UltraHdrParams {
        val srcW = source.width
        val srcH = source.height
        if (srcW < 4 || srcH < 4) return UltraHdrParams()

        val maxSide = max(srcW, srcH)
        val scale = if (maxSide > ANALYSIS_MAX_DIM) {
            ANALYSIS_MAX_DIM.toFloat() / maxSide.toFloat()
        } else {
            1f
        }
        val tw = max(4, (srcW * scale).roundToInt())
        val th = max(4, (srcH * scale).roundToInt())
        val small = if (scale < 1f) {
            Bitmap.createScaledBitmap(source, tw, th, true)
        } else {
            source
        }

        val total = tw * th
        val pixels = IntArray(total)
        small.getPixels(pixels, 0, tw, 0, 0, tw, th)
        if (small !== source) small.recycle()

        val hist = IntArray(256)
        var wbRSum = 0.0
        var wbGSum = 0.0
        var wbBSum = 0.0
        var wbCount = 0
        var lumSum = 0.0
        var shadowPixels = 0
        var noiseAcc = 0.0
        var noiseSamples = 0

        for (y in 0 until th) {
            val row = y * tw
            for (x in 0 until tw) {
                val idx = row + x
                val c = pixels[idx]
                val r = (c ushr 16) and 0xFF
                val g = (c ushr 8) and 0xFF
                val b = c and 0xFF
                val lum = ((r * 77 + g * 150 + b * 29) shr 8).coerceIn(0, 255)
                hist[lum]++
                lumSum += lum
                if (lum < 64) shadowPixels++

                val maxC = max(r, max(g, b))
                val minC = min(r, min(g, b))
                val chroma = maxC - minC
                if (lum in 32..232 && chroma < 68) {
                    // Hybrid gray-world + bright-patch neutral weighting
                    val wt = 1.0 + (lum / 255.0) * 0.65
                    wbRSum += r * wt
                    wbGSum += g * wt
                    wbBSum += b * wt
                    wbCount++
                }

                if (x in 1 until tw - 1) {
                    val cL = pixels[idx - 1]
                    val cR = pixels[idx + 1]
                    val lumL = (((cL ushr 16) and 0xFF) * 77 + ((cL ushr 8) and 0xFF) * 150 + (cL and 0xFF) * 29) shr 8
                    val lumR = (((cR ushr 16) and 0xFF) * 77 + ((cR ushr 8) and 0xFF) * 150 + (cR and 0xFF) * 29) shr 8
                    val lap = abs((lum shl 1) - lumL - lumR)
                    if (lap in 1..20) {
                        noiseAcc += lap
                        noiseSamples++
                    }
                }
            }
        }

        val meanLum255 = (lumSum / total).toFloat()
        val shadowFraction = (shadowPixels.toFloat() / total.toFloat()).coerceIn(0f, 1f)
        val estNoise = if (noiseSamples > 0) (noiseAcc / noiseSamples).toFloat().coerceIn(1.5f, 18f) else 4f

        // Gentle clamped WB gains so intentional sunset/warm tones remain intact
        var gainR = 1f
        var gainG = 1f
        var gainB = 1f
        if (wbCount > 48) {
            val avgR = (wbRSum / wbCount).toFloat().coerceAtLeast(16f)
            val avgG = (wbGSum / wbCount).toFloat().coerceAtLeast(16f)
            val avgB = (wbBSum / wbCount).toFloat().coerceAtLeast(16f)
            val avgGray = (avgR + avgG + avgB) / 3f
            val blend = 0.65f
            gainR = 1f + ((avgGray / avgR).coerceIn(0.87f, 1.15f) - 1f) * blend
            gainG = 1f + ((avgGray / avgG).coerceIn(0.92f, 1.08f) - 1f) * blend
            gainB = 1f + ((avgGray / avgB).coerceIn(0.87f, 1.15f) - 1f) * blend
        }

        // Dynamic range 1.2%..98.8% percentiles
        var cum = 0
        val lowTarget = (total * 0.012f).toInt().coerceAtLeast(1)
        val highTarget = (total * 0.988f).toInt().coerceAtLeast(lowTarget + 1)
        var pLow = 0
        var pHigh = 255
        var foundLow = false
        for (bin in 0..255) {
            cum += hist[bin]
            if (!foundLow && cum >= lowTarget) {
                pLow = bin
                foundLow = true
            }
            if (cum >= highTarget) {
                pHigh = bin
                break
            }
        }

        val spread = (pHigh - pLow).coerceAtLeast(40)
        // Only pull black point down when the image is genuinely hazy/washed out;
        // never crush dark photos before shadow recovery.
        val stretchLow255 = if (pLow > 18 && meanLum255 >= 112f) {
            ((pLow - 8).coerceIn(0, 34)) * 0.55f
        } else {
            0f
        }
        val stretchHigh255 = (255f - (255 - pHigh).coerceAtMost(38) * 0.62f).coerceAtLeast(stretchLow255 + 140f)
        val stretchLow = (stretchLow255 / 255f).coerceIn(0f, 0.25f)
        val invRange = (255f / (stretchHigh255 - stretchLow255)).coerceIn(0.9f, 1.85f)

        val darkness = ((132f - meanLum255) / 132f).coerceIn(0f, 1f)
        val shadowLift = (0.24f + darkness * 0.30f + shadowFraction * 0.24f).coerceIn(0.24f, 0.64f)
        val highlightRecover = 0.16f + if (pHigh > 246) 0.14f else 0.0f
        // Boost micro S-curve gently for flat/low-contrast images
        val sCurveMix = if (spread < 165) 0.24f else 0.16f

        val lumaEdgeSigma = ((estNoise * 2.4f + 10f).coerceIn(14f, 44f)) / 255f
        val chromaEdgeSigma = ((estNoise * 3.6f + 18f).coerceIn(22f, 64f)) / 255f
        val denoiseMix = ((estNoise - 2.2f) / 10f).coerceIn(0.18f, 0.72f)
        val coringThresh = ((estNoise * 0.85f + 2.4f).coerceIn(3.2f, 12f)) / 255f
        val sharpAmount = (0.50f - ((estNoise - 4f) * 0.022f)).coerceIn(0.20f, 0.54f)

        return UltraHdrParams(
            gainR = gainR,
            gainG = gainG,
            gainB = gainB,
            stretchLow = stretchLow,
            invRange = invRange,
            shadowLift = shadowLift,
            highlightRecover = highlightRecover,
            sCurveMix = sCurveMix,
            estNoise = estNoise,
            lumaEdgeSigma = lumaEdgeSigma,
            chromaEdgeSigma = chromaEdgeSigma,
            denoiseMix = denoiseMix,
            coringThresh = coringThresh,
            sharpAmount = sharpAmount,
            vibrance = 0.22f,
            meanLum = (meanLum255 / 255f).coerceIn(0f, 1f),
            pHigh = (pHigh / 255f).coerceIn(0f, 1f),
        )
    }

    /**
     * Step 2 & 3 (Preview GPU path - Android 13+ / API 33+):
     * True hardware-accelerated AGSL RuntimeShader executing at 60–120 FPS on the GPU
     * while the user drags the Ultra HDR intensity slider.
     */
    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    fun createAgslShader(): RuntimeShader? = runCatching {
        RuntimeShader(ULTRA_HDR_AGSL_SOURCE)
    }.getOrNull()

    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    fun createAgslRenderEffect(
        params: UltraHdrParams,
        strengthPercent: Float,
        viewportWidth: Float,
        viewportHeight: Float,
        shadowPercent: Float = 65f,
        blackLevelPercent: Float = 0f,
        cachedShader: RuntimeShader? = null,
    ): RenderEffect? {
        val strength = (strengthPercent / 100f).coerceIn(0f, 1f)
        if (strength <= 0.005f || viewportWidth < 4f || viewportHeight < 4f) return null
        val shadowScale = (shadowPercent / 65f).coerceIn(0f, 1.6f)
        val blackNorm = (blackLevelPercent / 100f).coerceIn(-1f, 1f)
        return runCatching {
            val shader = cachedShader ?: RuntimeShader(ULTRA_HDR_AGSL_SOURCE)
            shader.setFloatUniform("uResolution", viewportWidth, viewportHeight)
            shader.setFloatUniform("uStrength", strength)
            shader.setFloatUniform("uGain", params.gainR, params.gainG, params.gainB)
            shader.setFloatUniform("uStretch", params.stretchLow, params.invRange)
            shader.setFloatUniform("uTone", params.shadowLift, params.highlightRecover, params.sCurveMix)
            shader.setFloatUniform("uShadowBlack", shadowScale, blackNorm)
            shader.setFloatUniform("uDenoise", params.lumaEdgeSigma, params.chromaEdgeSigma, params.denoiseMix)
            shader.setFloatUniform("uSharp", params.coringThresh, params.sharpAmount, params.vibrance)
            RenderEffect.createRuntimeShaderEffect(shader, "uImage")
        }.getOrNull()
    }

    /**
     * Step 2 & 3 (Seam-free Tile-Based Export Path & API < 33 fallback):
     * Processes the image in 512×512 overlapping tiles with a 1px halo margin so
     * 3×3 bilateral denoise and unsharp masking remain seamless while slashing peak RAM
     * on 50MP+ photos and avoiding GPU max-texture-size limits (4096×4096).
     * Uses half-float precision awareness (ARGB_8888 final container with 32-bit float math).
     */
    fun processBitmapTiled(
        source: Bitmap,
        strengthPercent: Float,
        params: UltraHdrParams = analyzeImage(source),
        shadowPercent: Float = 65f,
        blackLevelPercent: Float = 0f,
    ): Bitmap {
        val strength = (strengthPercent / 100f).coerceIn(0f, 1f)
        if (strength <= 0.005f) return source

        val w = source.width
        val h = source.height
        if (w < 4 || h < 4) return source

        val shadowScale = (shadowPercent / 65f).coerceIn(0f, 1.6f)
        val blackNorm = (blackLevelPercent / 100f).coerceIn(-1f, 1f)
        val effShadowLift = params.shadowLift * shadowScale

        // Blend WB gains gently by strength for smooth slider response
        val gainR = 1f + (params.gainR - 1f) * strength
        val gainG = 1f + (params.gainG - 1f) * strength
        val gainB = 1f + (params.gainB - 1f) * strength

        // Precompute float HDR tone LUT (256 entries, 32-bit precision -> zero banding!)
        val toneLut = FloatArray(256)
        for (i in 0..255) {
            val raw = i / 255f
            val stretched = ((raw - params.stretchLow) * params.invRange).coerceIn(0f, 1f)
            // Filmic shadow bell lift anchored near pure black so details open without foggy blacks
            val toeRamp = (stretched / 0.16f).coerceIn(0f, 1f)
            val shadowMask = (1f - stretched).pow(1.45f) * (0.08f + 0.92f * toeRamp)
            val highlightMask = stretched.pow(2.25f)
            var y = (stretched +
                effShadowLift * shadowMask * 0.72f -
                params.highlightRecover * highlightMask * 0.42f).coerceIn(0f, 1f)
            // Midtone-weighted S-curve punches midtones WITHOUT crushing lifted shadows
            val sCurve = y * y * (3f - 2f * y)
            val midWeight = (4f * y * (1f - y)).coerceIn(0f, 1f)
            y = (y + (sCurve - y) * params.sCurveMix * midWeight).coerceIn(0f, 1f)
            // Explicit Black Level control (-1 = deeper blacks, +1 = lifted matte floor)
            if (blackNorm < 0f) {
                val blackPull = -blackNorm * 0.14f
                val pulled = ((y - blackPull) / (1f - blackPull)).coerceIn(0f, 1f)
                y = y * 0.12f + pulled * 0.88f
            } else if (blackNorm > 0f) {
                val blackFloor = blackNorm * 0.13f * (1f - y).pow(1.85f)
                y = (y + blackFloor).coerceIn(0f, 1f)
            }
            toneLut[i] = y.coerceIn(0f, 1f) * 255f
        }

        val lumaSigma = params.lumaEdgeSigma * 255f
        val chromaSigma = params.chromaEdgeSigma * 255f
        val denoiseMix = params.denoiseMix
        val chromaMix = (denoiseMix * 1.35f).coerceAtMost(0.88f)
        val coringThresh = params.coringThresh * 255f
        val sharpAmount = params.sharpAmount
        val maxHaloClamp = 18f

        val outConfig = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && source.config == Bitmap.Config.RGBA_F16) {
            Bitmap.Config.RGBA_F16
        } else {
            Bitmap.Config.ARGB_8888
        }
        val outBitmap = Bitmap.createBitmap(w, h, outConfig)

        val tileSize = EXPORT_TILE_SIZE
        val maxPadW = min(w, tileSize + 2)
        val maxPadH = min(h, tileSize + 2)
        val maxReadTotal = maxPadW * maxPadH
        val maxOutTotal = min(w, tileSize) * min(h, tileSize)

        val tilesX = (w + tileSize - 1) / tileSize
        val tilesY = (h + tileSize - 1) / tileSize
        val totalTiles = tilesX * tilesY
        val srcLock = Any()
        val dstLock = Any()

        // Thread-local scratch arrays reused across tiles handled by each worker thread
        class TileScratch {
            val srcTile = IntArray(maxReadTotal)
            val outTile = IntArray(maxOutTotal)
            val wbR = FloatArray(maxReadTotal)
            val wbG = FloatArray(maxReadTotal)
            val wbB = FloatArray(maxReadTotal)
            val lumBuf = FloatArray(maxReadTotal)
            val cbBuf = FloatArray(maxReadTotal)
            val crBuf = FloatArray(maxReadTotal)
            val nOffsets = IntArray(8)
        }
        val scratchLocal = object : ThreadLocal<TileScratch>() {
            override fun initialValue(): TileScratch = TileScratch()
        }

        ParallelPixels.parallelTasks(totalTiles) { tileIndex ->
            val scratch = scratchLocal.get() ?: TileScratch()
            val srcTile = scratch.srcTile
            val outTile = scratch.outTile
            val wbR = scratch.wbR
            val wbG = scratch.wbG
            val wbB = scratch.wbB
            val lumBuf = scratch.lumBuf
            val cbBuf = scratch.cbBuf
            val crBuf = scratch.crBuf
            val nOffsets = scratch.nOffsets

            val ty = tileIndex / tilesX
            val tx = tileIndex % tilesX
            val tileY = ty * tileSize
            val tileX = tx * tileSize

            val outH = min(tileSize, h - tileY)
            val outW = min(tileSize, w - tileX)
            val padTop = if (tileY > 0) 1 else 0
            val padBottom = if (tileY + outH < h) 1 else 0
            val padLeft = if (tileX > 0) 1 else 0
            val padRight = if (tileX + outW < w) 1 else 0
            val readY = tileY - padTop
            val readH = outH + padTop + padBottom
            val readX = tileX - padLeft
            val readW = outW + padLeft + padRight

            synchronized(srcLock) {
                source.getPixels(srcTile, 0, readW, readX, readY, readW, readH)
            }

            // Precompute WB RGB + YCbCr once per pixel (eliminates 8× redundant neighbor conversions)
            val readTotal = readW * readH
            for (i in 0 until readTotal) {
                val c = srcTile[i]
                val r = (((c ushr 16) and 0xFF) * gainR).coerceIn(0f, 255f)
                val g = (((c ushr 8) and 0xFF) * gainG).coerceIn(0f, 255f)
                val b = ((c and 0xFF) * gainB).coerceIn(0f, 255f)
                wbR[i] = r
                wbG[i] = g
                wbB[i] = b
                lumBuf[i] = 0.299f * r + 0.587f * g + 0.114f * b
                cbBuf[i] = -0.168736f * r - 0.331264f * g + 0.5f * b + 128f
                crBuf[i] = 0.5f * r - 0.418688f * g - 0.081312f * b + 128f
            }

            for (ly in 0 until outH) {
                val sy = ly + padTop
                val sRow = sy * readW
                val oRow = ly * outW
                val isGlobalBorderY = (tileY + ly) == 0 || (tileY + ly) == h - 1
                for (lx in 0 until outW) {
                    val sx = lx + padLeft
                    val si = sRow + sx
                    val origC = srcTile[si]
                    val a = origC and 0xFF000000.toInt()
                    val origR = (origC ushr 16) and 0xFF
                    val origG = (origC ushr 8) and 0xFF
                    val origB = origC and 0xFF

                    val rC = wbR[si]
                    val gC = wbG[si]
                    val bC = wbB[si]
                    val lC = lumBuf[si]
                    val cbC = cbBuf[si]
                    val crC = crBuf[si]

                    var cleanL = lC
                    var cleanCb = cbC
                    var cleanCr = crC
                    var localAvgL = lC

                    val gx = tileX + lx
                    if (!isGlobalBorderY && gx > 0 && gx < w - 1) {
                        var sumL = lC * 2f
                        var wtL = 2f
                        var sumCb = cbC * 2f
                        var sumCr = crC * 2f
                        var wtC = 2f
                        var avgLAcc = 0f

                        nOffsets[0] = si - readW
                        nOffsets[1] = si + readW
                        nOffsets[2] = si - 1
                        nOffsets[3] = si + 1
                        nOffsets[4] = si - readW - 1
                        nOffsets[5] = si - readW + 1
                        nOffsets[6] = si + readW - 1
                        nOffsets[7] = si + readW + 1
                        for (k in 0 until 8) {
                            val ni = nOffsets[k]
                            val nL = lumBuf[ni]
                            avgLAcc += nL * (if (k < 4) 0.16f else 0.09f)
                            val diffL = abs(nL - lC)
                            if (diffL < lumaSigma) {
                                val wL = (1f - diffL / lumaSigma) * (if (k < 4) 1f else 0.7f)
                                sumL += nL * wL
                                wtL += wL
                            }
                            if (diffL < chromaSigma) {
                                val wC = (1f - diffL / chromaSigma) * (if (k < 4) 1f else 0.75f)
                                sumCb += cbBuf[ni] * wC
                                sumCr += crBuf[ni] * wC
                                wtC += wC
                            }
                        }
                        localAvgL = avgLAcc
                        cleanL = lC + ((sumL / wtL) - lC) * denoiseMix
                        cleanCb = cbC + ((sumCb / wtC) - cbC) * chromaMix
                        cleanCr = crC + ((sumCr / wtC) - crC) * chromaMix
                    }

                    // Smooth skin-tone ellipse in YCbCr + RGB space
                    val isSkinR = rC > gC && gC >= bC && (rC - bC) > 10f
                    val skinWeight = if (isSkinR && cleanCb in 76f..128f && cleanCr in 131f..176f) {
                        val cbDist = abs(cleanCb - 104f) / 26f
                        val crDist = abs(cleanCr - 151f) / 23f
                        (1f - hypot(cbDist, crDist) * 0.72f).coerceIn(0f, 1f)
                    } else {
                        0f
                    }

                    // Float-interpolated HDR tone lookup (reduces sky banding)
                    val lPos = cleanL.coerceIn(0f, 254.999f)
                    val lLow = lPos.toInt()
                    val lFrac = lPos - lLow
                    var mappedL = toneLut[lLow] + (toneLut[lLow + 1] - toneLut[lLow]) * lFrac

                    // Coring + overshoot-clamped halo-free detail sharpening
                    val detail = cleanL - localAvgL
                    val absDetail = abs(detail)
                    if (absDetail > coringThresh) {
                        val excess = (absDetail - coringThresh) * (if (detail > 0f) 1f else -1f)
                        val skinDamp = 1f - skinWeight * 0.55f
                        val boost = (excess * sharpAmount * skinDamp).coerceIn(-maxHaloClamp, maxHaloClamp)
                        mappedL = (mappedL + boost).coerceIn(0f, 255f)
                    }

                    // Smart Vibrance with skin protection
                    val lRatio = if (cleanL > 8f) (mappedL / cleanL).coerceIn(0.75f, 1.38f) else 1f
                    val curChroma = hypot(cleanCb - 128f, cleanCr - 128f)
                    val satNorm = (curChroma / 96f).coerceIn(0f, 1f)
                    val vibranceBoost = (params.vibrance * (1f - satNorm * 0.75f)) * (1f - skinWeight * 0.65f)
                    val chromaScale = ((lRatio * 0.35f + 0.65f) * (1f + vibranceBoost)).coerceIn(0.88f, 1.34f)

                    var finalCb = 128f + (cleanCb - 128f) * chromaScale
                    var finalCr = 128f + (cleanCr - 128f) * chromaScale

                    if (skinWeight > 0.05f) {
                        finalCr += skinWeight * 2.2f
                        finalCb -= skinWeight * 1.4f
                    } else {
                        val normL = mappedL * (1f / 255f)
                        if (normL < 0.25f) {
                            finalCb += (0.25f - normL) * 4.4f
                        } else if (normL > 0.75f) {
                            finalCr += (normL - 0.75f) * 4.0f
                        }
                    }

                    val cbOff = finalCb - 128f
                    val crOff = finalCr - 128f
                    val enhR = (mappedL + 1.402f * crOff).coerceIn(0f, 255f)
                    val enhG = (mappedL - 0.344136f * cbOff - 0.714136f * crOff).coerceIn(0f, 255f)
                    val enhB = (mappedL + 1.772f * cbOff).coerceIn(0f, 255f)

                    val outR = (origR + (enhR - origR) * strength).roundToInt().coerceIn(0, 255)
                    val outG = (origG + (enhG - origG) * strength).roundToInt().coerceIn(0, 255)
                    val outB = (origB + (enhB - origB) * strength).roundToInt().coerceIn(0, 255)
                    outTile[oRow + lx] = a or (outR shl 16) or (outG shl 8) or outB
                }
            }

            synchronized(dstLock) {
                outBitmap.setPixels(outTile, 0, outW, tileX, tileY, outW, outH)
            }
        }

        return outBitmap
    }

    /**
     * Step 4 (Android 14+ / API 34+ Native Ultra HDR Gain Map):
     * Synthesizes a smooth 1/4-resolution luminance gain map so OLED displays illuminate
     * skies, reflections, and bright highlights above SDR white.
     */
    @RequiresApi(Build.VERSION_CODES.UPSIDE_DOWN_CAKE)
    fun attachUltraHdrGainmap(bitmap: Bitmap, strengthPercent: Float) {
        val strength = (strengthPercent / 100f).coerceIn(0f, 1f)
        if (strength <= 0.05f || bitmap.width < 16 || bitmap.height < 16) return
        runCatching {
            val gmW = max(16, bitmap.width / 4)
            val gmH = max(16, bitmap.height / 4)
            val scaled = Bitmap.createScaledBitmap(bitmap, gmW, gmH, true)
            val total = gmW * gmH
            val srcPx = IntArray(total)
            scaled.getPixels(srcPx, 0, gmW, 0, 0, gmW, gmH)
            if (scaled !== bitmap) scaled.recycle()

            val gmPx = IntArray(total)
            for (i in 0 until total) {
                val c = srcPx[i]
                val r = (c ushr 16) and 0xFF
                val g = (c ushr 8) and 0xFF
                val b = c and 0xFF
                val lum = ((r * 77 + g * 150 + b * 29) shr 8) / 255f
                // Soft highlight curve: only upper midtones & speculars emit extra HDR headroom
                val normalized = ((lum - 0.50f) / 0.50f).coerceIn(0f, 1f)
                val shaped = normalized * normalized * (3f - 2f * normalized)
                val v = (shaped * strength * 255f).roundToInt().coerceIn(0, 255)
                gmPx[i] = (0xFF shl 24) or (v shl 16) or (v shl 8) or v
            }

            val gmContents = Bitmap.createBitmap(gmW, gmH, Bitmap.Config.ARGB_8888)
            gmContents.setPixels(gmPx, 0, gmW, 0, 0, gmW, gmH)

            val maxRatio = 1.0f + strength * 2.2f // up to 3.2× HDR peak brightness
            val gainmap = Gainmap(gmContents).apply {
                setRatioMin(1.0f, 1.0f, 1.0f)
                setRatioMax(maxRatio, maxRatio, maxRatio)
                setGamma(1.0f, 1.0f, 1.0f)
                setEpsilonSdr(0.0f, 0.0f, 0.0f)
                setEpsilonHdr(0.0f, 0.0f, 0.0f)
                setMinDisplayRatioForHdrTransition(1.0f)
                setDisplayRatioForFullHdr(maxRatio)
            }
            bitmap.gainmap = gainmap
        }
    }

    /**
     * AGSL Fragment Shader for real-time 60–120 FPS Ultra HDR Auto-Enhance on Android 13+.
     */
    private const val ULTRA_HDR_AGSL_SOURCE = """
        uniform shader uImage;
        uniform float2 uResolution;
        uniform float uStrength;
        uniform float3 uGain;
        uniform float2 uStretch;
        uniform float3 uTone;
        uniform float2 uShadowBlack;
        uniform float3 uDenoise;
        uniform float3 uSharp;

        float3 rgbToYCbCr(float3 rgb) {
            float y  =  0.299000 * rgb.r + 0.587000 * rgb.g + 0.114000 * rgb.b;
            float cb = -0.168736 * rgb.r - 0.331264 * rgb.g + 0.500000 * rgb.b + 0.5;
            float cr =  0.500000 * rgb.r - 0.418688 * rgb.g - 0.081312 * rgb.b + 0.5;
            return float3(y, cb, cr);
        }

        float3 yCbCrToRgb(float3 ycc) {
            float cb = ycc.y - 0.5;
            float cr = ycc.z - 0.5;
            float r = ycc.x + 1.402000 * cr;
            float g = ycc.x - 0.344136 * cb - 0.714136 * cr;
            float b = ycc.x + 1.772000 * cb;
            return clamp(float3(r, g, b), 0.0, 1.0);
        }

        float3 sampleWb(float2 coord) {
            float2 c = clamp(coord, float2(0.5), uResolution - float2(0.5));
            half4 px = uImage.eval(c);
            return clamp(float3(px.r, px.g, px.b) * uGain, 0.0, 1.0);
        }

        half4 main(float2 fragCoord) {
            half4 origPx = uImage.eval(fragCoord);
            float3 origRgb = float3(origPx.r, origPx.g, origPx.b);
            if (uStrength <= 0.004 || origPx.a <= 0.004) {
                return origPx;
            }

            float3 wbCenter = clamp(origRgb * uGain, 0.0, 1.0);
            float3 yccC = rgbToYCbCr(wbCenter);

            float lumaSigma = max(0.01, uDenoise.x);
            float chromaSigma = max(0.01, uDenoise.y);
            float denoiseMix = uDenoise.z;

            // 8-tap edge-preserving bilateral luma/chroma denoise + local average for unsharp mask
            float sumL = yccC.x * 2.0;
            float wtL = 2.0;
            float sumCb = yccC.y * 2.0;
            float sumCr = yccC.z * 2.0;
            float wtC = 2.0;
            float avgL = 0.0;

            float2 offsets[8];
            offsets[0] = float2( 0.0, -1.0);
            offsets[1] = float2( 0.0,  1.0);
            offsets[2] = float2(-1.0,  0.0);
            offsets[3] = float2( 1.0,  0.0);
            offsets[4] = float2(-1.0, -1.0);
            offsets[5] = float2( 1.0, -1.0);
            offsets[6] = float2(-1.0,  1.0);
            offsets[7] = float2( 1.0,  1.0);

            for (int k = 0; k < 8; k++) {
                float3 nRgb = sampleWb(fragCoord + offsets[k]);
                float3 nYcc = rgbToYCbCr(nRgb);
                float baseW = (k < 4) ? 1.0 : 0.72;
                float avgW = (k < 4) ? 0.16 : 0.09;
                avgL += nYcc.x * avgW;

                float diffL = abs(nYcc.x - yccC.x);
                if (diffL < lumaSigma) {
                    float wL = (1.0 - diffL / lumaSigma) * baseW;
                    sumL += nYcc.x * wL;
                    wtL += wL;
                }
                if (diffL < chromaSigma) {
                    float wC = (1.0 - diffL / chromaSigma) * baseW;
                    sumCb += nYcc.y * wC;
                    sumCr += nYcc.z * wC;
                    wtC += wC;
                }
            }

            float cleanL = mix(yccC.x, sumL / wtL, denoiseMix);
            float chromaMix = clamp(denoiseMix * 1.35, 0.0, 0.88);
            float cleanCb = mix(yccC.y, sumCb / wtC, chromaMix);
            float cleanCr = mix(yccC.z, sumCr / wtC, chromaMix);

            // Smooth skin-tone protection ellipse in YCbCr + RGB ordering
            float skinWeight = 0.0;
            if (wbCenter.r > wbCenter.g && wbCenter.g >= wbCenter.b && (wbCenter.r - wbCenter.b) > 0.039) {
                if (cleanCb >= 0.298 && cleanCb <= 0.502 && cleanCr >= 0.514 && cleanCr <= 0.690) {
                    float cbDist = abs(cleanCb - 0.408) / 0.102;
                    float crDist = abs(cleanCr - 0.592) / 0.090;
                    skinWeight = clamp(1.0 - length(float2(cbDist, crDist)) * 0.72, 0.0, 1.0);
                }
            }

            // Auto-levels stretch + Filmic Shadow Bell Lift + midtone S-curve + Black Level
            float stretched = clamp((cleanL - uStretch.x) * uStretch.y, 0.0, 1.0);
            float toeRamp = clamp(stretched / 0.16, 0.0, 1.0);
            float shadowMask = pow(max(1.0 - stretched, 0.0001), 1.45) * (0.08 + 0.92 * toeRamp);
            float highlightMask = pow(max(stretched, 0.0001), 2.25);
            float effShadowLift = uTone.x * uShadowBlack.x;
            float mappedL = clamp(
                stretched +
                    effShadowLift * shadowMask * 0.72 -
                    uTone.y * highlightMask * 0.42,
                0.0,
                1.0
            );
            float sCurve = mappedL * mappedL * (3.0 - 2.0 * mappedL);
            float midWeight = clamp(4.0 * mappedL * (1.0 - mappedL), 0.0, 1.0);
            mappedL = clamp(mappedL + (sCurve - mappedL) * uTone.z * midWeight, 0.0, 1.0);

            if (uShadowBlack.y < 0.0) {
                float blackPull = -uShadowBlack.y * 0.14;
                float pulled = clamp((mappedL - blackPull) / max(1.0 - blackPull, 0.5), 0.0, 1.0);
                mappedL = mappedL * 0.12 + pulled * 0.88;
            } else if (uShadowBlack.y > 0.0) {
                float blackFloor = uShadowBlack.y * 0.13 * pow(max(1.0 - mappedL, 0.0001), 1.85);
                mappedL = clamp(mappedL + blackFloor, 0.0, 1.0);
            }

            // Coring + overshoot-clamped halo-free detail/sharpening
            float detail = cleanL - avgL;
            float absDetail = abs(detail);
            if (absDetail > uSharp.x) {
                float sgn = (detail >= 0.0) ? 1.0 : -1.0;
                float excess = (absDetail - uSharp.x) * sgn;
                float skinDamp = 1.0 - skinWeight * 0.55;
                float boost = clamp(excess * uSharp.y * skinDamp, -0.071, 0.071);
                mappedL = clamp(mappedL + boost, 0.0, 1.0);
            }

            // Smart vibrance + skin warmth + subtle shadow/highlight color balance
            float lRatio = (cleanL > 0.031) ? clamp(mappedL / cleanL, 0.75, 1.38) : 1.0;
            float satNorm = clamp(length(float2(cleanCb - 0.5, cleanCr - 0.5)) / 0.376, 0.0, 1.0);
            float vibranceBoost = (uSharp.z * (1.0 - satNorm * 0.75)) * (1.0 - skinWeight * 0.65);
            float chromaScale = clamp((lRatio * 0.35 + 0.65) * (1.0 + vibranceBoost), 0.88, 1.34);

            float finalCb = 0.5 + (cleanCb - 0.5) * chromaScale;
            float finalCr = 0.5 + (cleanCr - 0.5) * chromaScale;

            if (skinWeight > 0.05) {
                finalCr += skinWeight * 0.0086;
                finalCb -= skinWeight * 0.0055;
            } else {
                if (mappedL < 0.25) {
                    finalCb += (0.25 - mappedL) * 4.0 * 0.0043;
                } else if (mappedL > 0.75) {
                    finalCr += (mappedL - 0.75) * 4.0 * 0.0039;
                }
            }

            float3 enhRgb = yCbCrToRgb(float3(mappedL, finalCb, finalCr));
            float3 finalRgb = mix(origRgb, enhRgb, uStrength);
            return half4(finalRgb.r, finalRgb.g, finalRgb.b, origPx.a);
        }
    """
}
