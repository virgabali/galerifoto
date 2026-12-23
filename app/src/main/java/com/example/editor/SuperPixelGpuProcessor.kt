package com.example.editor

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.Rect
import android.opengl.EGL14
import android.opengl.EGLConfig
import android.opengl.EGLContext
import android.opengl.EGLDisplay
import android.opengl.EGLSurface
import android.opengl.GLES20
import android.opengl.GLUtils
import android.os.Build
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import kotlin.math.max
import kotlin.math.min

data class SuperPixelGpuStatus(
    val glesAvailable: Boolean,
    val agslAvailable: Boolean,
    val renderer: String,
    val maxTextureSize: Int,
    val tileSize: Int,
)

/**
 * Multi-pass OpenGL ES 2.0 tiled GPU Photo Unblur processor for Super Pixel (1:1 native res).
 *
 * Works on ALL Android versions (API 24+) directly on the mobile GPU with zero extra APK size:
 * - Runs **3 exact ping-pong Richardson-Lucy deconvolution iterations** on luminance
 *   (6 fast 9-tap passes) using the detected directional motion-blur or isotropic defocus PSF,
 *   preventing chroma ringing while recovering smeared edges, text, and fine detail.
 * - Finishes with **AMD FidelityFX CAS + 2-scale bilateral micro-texture reconstruction**,
 *   adaptive noise coring, soft de-halo limiter, and YCbCr skin-tone protection.
 * - Preserves exact 1:1 original resolution (width × height — NO upscaling).
 * - Processes 12–108 MP photos seamlessly in GPU tiles with a 10px halo margin so
 *   tile seams are invisible while respecting GL_MAX_TEXTURE_SIZE with low peak VRAM.
 */
object SuperPixelGpuProcessor {

    private const val HALO_PX = 10
    private const val MAX_TILE_DIM = 768
    private const val MIN_TILE_DIM = 128
    private const val RL_ITERATIONS = 3

    private val glLock = Any()

    @Volatile
    private var cachedStatus: SuperPixelGpuStatus? = null

    fun inspectGpuStatus(forceRefresh: Boolean = false): SuperPixelGpuStatus {
        if (!forceRefresh) {
            cachedStatus?.let { return it }
        }
        val agslOk = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
        val status = runCatching {
            val display = EGL14.eglGetDisplay(EGL14.EGL_DEFAULT_DISPLAY)
            if (display == EGL14.EGL_NO_DISPLAY) {
                return@runCatching SuperPixelGpuStatus(false, agslOk, "GPU", 0, 512)
            }
            val version = IntArray(2)
            if (!EGL14.eglInitialize(display, version, 0, version, 1)) {
                return@runCatching SuperPixelGpuStatus(false, agslOk, "GPU", 0, 512)
            }
            var eglContext: EGLContext = EGL14.EGL_NO_CONTEXT
            var eglSurface: EGLSurface = EGL14.EGL_NO_SURFACE
            try {
                val config = chooseEglConfig(display)
                    ?: return@runCatching SuperPixelGpuStatus(false, agslOk, "GPU", 0, 512)
                val ctxAttribs = intArrayOf(EGL14.EGL_CONTEXT_CLIENT_VERSION, 2, EGL14.EGL_NONE)
                eglContext = EGL14.eglCreateContext(display, config, EGL14.EGL_NO_CONTEXT, ctxAttribs, 0)
                if (eglContext == EGL14.EGL_NO_CONTEXT) {
                    return@runCatching SuperPixelGpuStatus(false, agslOk, "GPU", 0, 512)
                }
                val surfAttribs = intArrayOf(EGL14.EGL_WIDTH, 1, EGL14.EGL_HEIGHT, 1, EGL14.EGL_NONE)
                eglSurface = EGL14.eglCreatePbufferSurface(display, config, surfAttribs, 0)
                if (eglSurface == EGL14.EGL_NO_SURFACE) {
                    return@runCatching SuperPixelGpuStatus(false, agslOk, "GPU", 0, 512)
                }
                if (!EGL14.eglMakeCurrent(display, eglSurface, eglSurface, eglContext)) {
                    return@runCatching SuperPixelGpuStatus(false, agslOk, "GPU", 0, 512)
                }
                val maxSizeBuf = IntArray(1)
                GLES20.glGetIntegerv(GLES20.GL_MAX_TEXTURE_SIZE, maxSizeBuf, 0)
                val maxTex = maxSizeBuf[0]
                val renderer = GLES20.glGetString(GLES20.GL_RENDERER)
                    ?.trim()
                    .takeUnless { it.isNullOrEmpty() } ?: "GPU"
                val tile = computeTileSize(maxTex)
                SuperPixelGpuStatus(
                    glesAvailable = maxTex >= 256,
                    agslAvailable = agslOk,
                    renderer = renderer,
                    maxTextureSize = maxTex,
                    tileSize = tile,
                )
            } finally {
                runCatching {
                    EGL14.eglMakeCurrent(display, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_CONTEXT)
                }
                if (eglSurface != EGL14.EGL_NO_SURFACE) runCatching { EGL14.eglDestroySurface(display, eglSurface) }
                if (eglContext != EGL14.EGL_NO_CONTEXT) runCatching { EGL14.eglDestroyContext(display, eglContext) }
                runCatching { EGL14.eglTerminate(display) }
            }
        }.getOrElse {
            SuperPixelGpuStatus(false, agslOk, "GPU", 0, 512)
        }
        cachedStatus = status
        return status
    }

    /**
     * Executes multi-iteration Richardson-Lucy Photo Unblur + CAS/2-scale bilateral polish
     * directly on the GPU in seamless tiles, preserving exact 1:1 original resolution.
     * Returns null if EGL/GLES fails so the caller can fall back to the CPU tiled engine.
     */
    fun processBitmap(
        source: Bitmap,
        strengthPercent: Float,
        detailPercent: Float = 65f,
        blurParams: SuperPixelBlurParams = SuperPixelBlurParams(),
    ): Bitmap? {
        val strength = (strengthPercent / 100f).coerceIn(0f, 1f)
        val detail = (detailPercent / 100f).coerceIn(0f, 1f)
        if (strength <= 0.005f) return source

        val w = source.width
        val h = source.height
        if (w < 8 || h < 8) return source

        val deblurAmt = strength * (0.45f + blurParams.blurScore * 0.55f)
        val stepGain = (0.48f + detail * 0.24f) * deblurAmt
        val blurDirX = blurParams.dirX
        val blurDirY = blurParams.dirY
        val blurRadius = blurParams.blurRadius.coerceIn(1.05f, 2.5f)
        val motionWeight = blurParams.motionWeight.coerceIn(0f, 1f)

        synchronized(glLock) {
            var display: EGLDisplay = EGL14.EGL_NO_DISPLAY
            var eglContext: EGLContext = EGL14.EGL_NO_CONTEXT
            var eglSurface: EGLSurface = EGL14.EGL_NO_SURFACE
            var initLumaProg = 0
            var ratioProg = 0
            var updateProg = 0
            var polishProg = 0
            val texIds = IntArray(5) // 0=orig, 1=estA, 2=estB, 3=ratio, 4=out
            val fboIds = IntArray(4) // 0=estA, 1=estB, 2=ratio, 3=out
            var outBitmap: Bitmap? = null
            var tileOutBitmap: Bitmap? = null

            try {
                display = EGL14.eglGetDisplay(EGL14.EGL_DEFAULT_DISPLAY)
                if (display == EGL14.EGL_NO_DISPLAY) return null
                val version = IntArray(2)
                if (!EGL14.eglInitialize(display, version, 0, version, 1)) return null

                val config = chooseEglConfig(display) ?: return null
                val ctxAttribs = intArrayOf(EGL14.EGL_CONTEXT_CLIENT_VERSION, 2, EGL14.EGL_NONE)
                eglContext = EGL14.eglCreateContext(display, config, EGL14.EGL_NO_CONTEXT, ctxAttribs, 0)
                if (eglContext == EGL14.EGL_NO_CONTEXT) return null

                val surfAttribs = intArrayOf(EGL14.EGL_WIDTH, 1, EGL14.EGL_HEIGHT, 1, EGL14.EGL_NONE)
                eglSurface = EGL14.eglCreatePbufferSurface(display, config, surfAttribs, 0)
                if (eglSurface == EGL14.EGL_NO_SURFACE) return null

                if (!EGL14.eglMakeCurrent(display, eglSurface, eglSurface, eglContext)) return null

                val maxSizeBuf = IntArray(1)
                GLES20.glGetIntegerv(GLES20.GL_MAX_TEXTURE_SIZE, maxSizeBuf, 0)
                val maxTex = maxSizeBuf[0]
                if (maxTex < 256) return null
                val tileSize = computeTileSize(maxTex)

                initLumaProg = createProgram(VERTEX_SHADER_ES2, INIT_LUMA_FRAGMENT_ES2)
                ratioProg = createProgram(VERTEX_SHADER_ES2, RL_RATIO_FRAGMENT_ES2)
                updateProg = createProgram(VERTEX_SHADER_ES2, RL_UPDATE_FRAGMENT_ES2)
                polishProg = createProgram(VERTEX_SHADER_ES2, POLISH_FRAGMENT_ES2)
                if (initLumaProg == 0 || ratioProg == 0 || updateProg == 0 || polishProg == 0) {
                    return null
                }

                // Cache uniform/attrib locations
                val initAPos = GLES20.glGetAttribLocation(initLumaProg, "aPosition")
                val initATex = GLES20.glGetAttribLocation(initLumaProg, "aTexCoord")
                val initUOrig = GLES20.glGetUniformLocation(initLumaProg, "uOrigTex")

                val ratAPos = GLES20.glGetAttribLocation(ratioProg, "aPosition")
                val ratATex = GLES20.glGetAttribLocation(ratioProg, "aTexCoord")
                val ratUOrig = GLES20.glGetUniformLocation(ratioProg, "uOrigTex")
                val ratUEst = GLES20.glGetUniformLocation(ratioProg, "uEstTex")
                val ratUTexel = GLES20.glGetUniformLocation(ratioProg, "uTexelSize")
                val ratUDir = GLES20.glGetUniformLocation(ratioProg, "uBlurDir")
                val ratURad = GLES20.glGetUniformLocation(ratioProg, "uBlurRadius")
                val ratUMot = GLES20.glGetUniformLocation(ratioProg, "uMotionWeight")

                val updAPos = GLES20.glGetAttribLocation(updateProg, "aPosition")
                val updATex = GLES20.glGetAttribLocation(updateProg, "aTexCoord")
                val updUOrig = GLES20.glGetUniformLocation(updateProg, "uOrigTex")
                val updUEst = GLES20.glGetUniformLocation(updateProg, "uEstTex")
                val updURat = GLES20.glGetUniformLocation(updateProg, "uRatioTex")
                val updUTexel = GLES20.glGetUniformLocation(updateProg, "uTexelSize")
                val updUDir = GLES20.glGetUniformLocation(updateProg, "uBlurDir")
                val updURad = GLES20.glGetUniformLocation(updateProg, "uBlurRadius")
                val updUMot = GLES20.glGetUniformLocation(updateProg, "uMotionWeight")
                val updUStep = GLES20.glGetUniformLocation(updateProg, "uStepGain")
                val updUAmt = GLES20.glGetUniformLocation(updateProg, "uDeblurAmt")

                val polAPos = GLES20.glGetAttribLocation(polishProg, "aPosition")
                val polATex = GLES20.glGetAttribLocation(polishProg, "aTexCoord")
                val polUOrig = GLES20.glGetUniformLocation(polishProg, "uOrigTex")
                val polUEst = GLES20.glGetUniformLocation(polishProg, "uEstTex")
                val polUTexel = GLES20.glGetUniformLocation(polishProg, "uTexelSize")
                val polUStr = GLES20.glGetUniformLocation(polishProg, "uStrength")
                val polUDet = GLES20.glGetUniformLocation(polishProg, "uDetail")
                val polUMot = GLES20.glGetUniformLocation(polishProg, "uMotionWeight")
                val polUDir = GLES20.glGetUniformLocation(polishProg, "uBlurDir")
                val polURad = GLES20.glGetUniformLocation(polishProg, "uBlurRadius")

                GLES20.glGenTextures(5, texIds, 0)
                GLES20.glGenFramebuffers(4, fboIds, 0)

                val origTex = texIds[0]
                val estATex = texIds[1]
                val estBTex = texIds[2]
                val ratioTex = texIds[3]
                val outTex = texIds[4]

                val fboEstA = fboIds[0]
                val fboEstB = fboIds[1]
                val fboRatio = fboIds[2]
                val fboOut = fboIds[3]

                for (t in texIds) {
                    configureTexture(t)
                }

                val maxOutW = min(w, tileSize)
                val maxOutH = min(h, tileSize)

                allocateFboTexture(outTex, fboOut, maxOutW, maxOutH)
                if (!isFboComplete(fboOut)) return null

                var allocReadW = 0
                var allocReadH = 0

                // Quad covering NDC [-1..1] with row 0 mapped to top (v=0) so glReadPixels matches Android Bitmap order directly
                val posBuffer = makeFloatBuffer(
                    floatArrayOf(
                        -1f, -1f,
                         1f, -1f,
                        -1f,  1f,
                         1f,  1f,
                    )
                )
                val fullUvBuffer = makeFloatBuffer(
                    floatArrayOf(
                        0f, 0f,
                        1f, 0f,
                        0f, 1f,
                        1f, 1f,
                    )
                )
                val cropUvArray = FloatArray(8)
                val cropUvBuffer = makeFloatBuffer(cropUvArray)

                val readBuffer = ByteBuffer.allocateDirect(maxOutW * maxOutH * 4).order(ByteOrder.nativeOrder())
                val outBmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                outBitmap = outBmp
                val outCanvas = Canvas(outBmp)
                val copyPaint = Paint().apply {
                    isFilterBitmap = false
                    isAntiAlias = false
                    xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC)
                }
                val srcRect = Rect()
                val dstRect = Rect()
                val reusableTileBmp = Bitmap.createBitmap(maxOutW, maxOutH, Bitmap.Config.ARGB_8888)
                tileOutBitmap = reusableTileBmp

                GLES20.glDisable(GLES20.GL_BLEND)
                GLES20.glDisable(GLES20.GL_DEPTH_TEST)

                val singleTileFits = w <= tileSize && h <= tileSize

                var tileY = 0
                while (tileY < h) {
                    val outH = min(tileSize, h - tileY)
                    val padTop = min(HALO_PX, tileY)
                    val padBottom = min(HALO_PX, h - (tileY + outH))
                    val readY = tileY - padTop
                    val readH = outH + padTop + padBottom

                    var tileX = 0
                    while (tileX < w) {
                        val outW = min(tileSize, w - tileX)
                        val padLeft = min(HALO_PX, tileX)
                        val padRight = min(HALO_PX, w - (tileX + outW))
                        val readX = tileX - padLeft
                        val readW = outW + padLeft + padRight

                        // Reallocate ping-pong textures only when tile dimensions change (interior tiles reuse them)
                        if (readW != allocReadW || readH != allocReadH) {
                            allocateFboTexture(estATex, fboEstA, readW, readH)
                            allocateFboTexture(estBTex, fboEstB, readW, readH)
                            allocateFboTexture(ratioTex, fboRatio, readW, readH)
                            if (!isFboComplete(fboEstA) || !isFboComplete(fboEstB) || !isFboComplete(fboRatio)) {
                                return null
                            }
                            allocReadW = readW
                            allocReadH = readH
                        }

                        val sliceSrc = if (singleTileFits && source.config == Bitmap.Config.ARGB_8888) {
                            source
                        } else {
                            val sub = Bitmap.createBitmap(source, readX, readY, readW, readH)
                            if (sub.config != Bitmap.Config.ARGB_8888) {
                                val converted = sub.copy(Bitmap.Config.ARGB_8888, false)
                                if (sub !== source) sub.recycle()
                                converted
                            } else {
                                sub
                            }
                        }

                        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
                        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, origTex)
                        GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, sliceSrc, 0)
                        if (sliceSrc !== source) sliceSrc.recycle()

                        val invW = 1f / readW.toFloat()
                        val invH = 1f / readH.toFloat()

                        // Pass 0: Extract initial luminance estimate into estATex
                        GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, fboEstA)
                        GLES20.glViewport(0, 0, readW, readH)
                        GLES20.glUseProgram(initLumaProg)
                        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
                        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, origTex)
                        GLES20.glUniform1i(initUOrig, 0)
                        bindQuad(initAPos, posBuffer, initATex, fullUvBuffer)
                        GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)

                        var currentEstTex = estATex
                        var nextEstTex = estBTex
                        var nextEstFbo = fboEstB
                        var currentEstFbo = fboEstA

                        // Passes 1..3: Exact ping-pong damped Richardson-Lucy deconvolution on luminance
                        if (deblurAmt > 0.015f) {
                            for (iter in 0 until RL_ITERATIONS) {
                                // Pass A: ratio = clamp(origL / PSF(estL))
                                GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, fboRatio)
                                GLES20.glViewport(0, 0, readW, readH)
                                GLES20.glUseProgram(ratioProg)
                                GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
                                GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, origTex)
                                GLES20.glUniform1i(ratUOrig, 0)
                                GLES20.glActiveTexture(GLES20.GL_TEXTURE1)
                                GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, currentEstTex)
                                GLES20.glUniform1i(ratUEst, 1)
                                GLES20.glUniform2f(ratUTexel, invW, invH)
                                GLES20.glUniform2f(ratUDir, blurDirX, blurDirY)
                                GLES20.glUniform1f(ratURad, blurRadius)
                                GLES20.glUniform1f(ratUMot, motionWeight)
                                bindQuad(ratAPos, posBuffer, ratATex, fullUvBuffer)
                                GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)

                                // Pass B: estNew = est * damped(PSF(ratio)) with anti-ringing clamping
                                GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, nextEstFbo)
                                GLES20.glViewport(0, 0, readW, readH)
                                GLES20.glUseProgram(updateProg)
                                GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
                                GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, origTex)
                                GLES20.glUniform1i(updUOrig, 0)
                                GLES20.glActiveTexture(GLES20.GL_TEXTURE1)
                                GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, currentEstTex)
                                GLES20.glUniform1i(updUEst, 1)
                                GLES20.glActiveTexture(GLES20.GL_TEXTURE2)
                                GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, ratioTex)
                                GLES20.glUniform1i(updURat, 2)
                                GLES20.glUniform2f(updUTexel, invW, invH)
                                GLES20.glUniform2f(updUDir, blurDirX, blurDirY)
                                GLES20.glUniform1f(updURad, blurRadius)
                                GLES20.glUniform1f(updUMot, motionWeight)
                                GLES20.glUniform1f(updUStep, stepGain * (1f - iter * 0.12f))
                                GLES20.glUniform1f(updUAmt, deblurAmt)
                                bindQuad(updAPos, posBuffer, updATex, fullUvBuffer)
                                GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)

                                val tmpT = currentEstTex; currentEstTex = nextEstTex; nextEstTex = tmpT
                                val tmpF = currentEstFbo; currentEstFbo = nextEstFbo; nextEstFbo = tmpF
                            }
                        }

                        // Final Pass: Blend deconvolved luminance + AMD FidelityFX CAS + 2-scale bilateral + skin protection
                        val u0 = padLeft.toFloat() * invW
                        val u1 = (padLeft + outW).toFloat() * invW
                        val v0 = padTop.toFloat() * invH
                        val v1 = (padTop + outH).toFloat() * invH
                        cropUvArray[0] = u0; cropUvArray[1] = v0
                        cropUvArray[2] = u1; cropUvArray[3] = v0
                        cropUvArray[4] = u0; cropUvArray[5] = v1
                        cropUvArray[6] = u1; cropUvArray[7] = v1
                        cropUvBuffer.position(0)
                        cropUvBuffer.put(cropUvArray)
                        cropUvBuffer.position(0)

                        GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, fboOut)
                        GLES20.glViewport(0, 0, outW, outH)
                        GLES20.glUseProgram(polishProg)
                        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
                        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, origTex)
                        GLES20.glUniform1i(polUOrig, 0)
                        GLES20.glActiveTexture(GLES20.GL_TEXTURE1)
                        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, currentEstTex)
                        GLES20.glUniform1i(polUEst, 1)
                        GLES20.glUniform2f(polUTexel, invW, invH)
                        GLES20.glUniform1f(polUStr, strength)
                        GLES20.glUniform1f(polUDet, detail)
                        GLES20.glUniform1f(polUMot, motionWeight)
                        GLES20.glUniform2f(polUDir, blurDirX, blurDirY)
                        GLES20.glUniform1f(polURad, blurRadius)
                        bindQuad(polAPos, posBuffer, polATex, cropUvBuffer)
                        GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)

                        readBuffer.position(0)
                        readBuffer.limit(outW * outH * 4)
                        GLES20.glReadPixels(0, 0, outW, outH, GLES20.GL_RGBA, GLES20.GL_UNSIGNED_BYTE, readBuffer)
                        readBuffer.position(0)

                        if (outW == maxOutW && outH == maxOutH) {
                            reusableTileBmp.copyPixelsFromBuffer(readBuffer)
                            outCanvas.drawBitmap(reusableTileBmp, tileX.toFloat(), tileY.toFloat(), copyPaint)
                        } else {
                            val edgeBmp = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
                            edgeBmp.copyPixelsFromBuffer(readBuffer)
                            srcRect.set(0, 0, outW, outH)
                            dstRect.set(tileX, tileY, tileX + outW, tileY + outH)
                            outCanvas.drawBitmap(edgeBmp, srcRect, dstRect, copyPaint)
                            edgeBmp.recycle()
                        }

                        readBuffer.clear()
                        tileX += tileSize
                    }
                    tileY += tileSize
                }

                if (GLES20.glGetError() != GLES20.GL_NO_ERROR) {
                    outBmp.recycle()
                    outBitmap = null
                    return null
                }

                val finished = outBmp
                outBitmap = null
                return finished
            } catch (_: Throwable) {
                outBitmap?.recycle()
                return null
            } finally {
                tileOutBitmap?.recycle()
                runCatching { GLES20.glDeleteFramebuffers(4, fboIds, 0) }
                runCatching { GLES20.glDeleteTextures(5, texIds, 0) }
                if (initLumaProg != 0) runCatching { GLES20.glDeleteProgram(initLumaProg) }
                if (ratioProg != 0) runCatching { GLES20.glDeleteProgram(ratioProg) }
                if (updateProg != 0) runCatching { GLES20.glDeleteProgram(updateProg) }
                if (polishProg != 0) runCatching { GLES20.glDeleteProgram(polishProg) }
                if (display != EGL14.EGL_NO_DISPLAY) {
                    runCatching {
                        EGL14.eglMakeCurrent(display, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_CONTEXT)
                    }
                    if (eglSurface != EGL14.EGL_NO_SURFACE) runCatching { EGL14.eglDestroySurface(display, eglSurface) }
                    if (eglContext != EGL14.EGL_NO_CONTEXT) runCatching { EGL14.eglDestroyContext(display, eglContext) }
                    runCatching { EGL14.eglTerminate(display) }
                }
            }
        }
    }

    private fun configureTexture(texId: Int) {
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texId)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_NEAREST)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_NEAREST)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE)
    }

    private fun allocateFboTexture(texId: Int, fboId: Int, width: Int, height: Int) {
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texId)
        GLES20.glTexImage2D(
            GLES20.GL_TEXTURE_2D, 0, GLES20.GL_RGBA,
            width, height, 0, GLES20.GL_RGBA, GLES20.GL_UNSIGNED_BYTE, null,
        )
        GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, fboId)
        GLES20.glFramebufferTexture2D(
            GLES20.GL_FRAMEBUFFER, GLES20.GL_COLOR_ATTACHMENT0,
            GLES20.GL_TEXTURE_2D, texId, 0,
        )
    }

    private fun isFboComplete(fboId: Int): Boolean {
        GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, fboId)
        return GLES20.glCheckFramebufferStatus(GLES20.GL_FRAMEBUFFER) == GLES20.GL_FRAMEBUFFER_COMPLETE
    }

    private fun bindQuad(aPosLoc: Int, posBuf: FloatBuffer, aTexLoc: Int, uvBuf: FloatBuffer) {
        GLES20.glEnableVertexAttribArray(aPosLoc)
        GLES20.glVertexAttribPointer(aPosLoc, 2, GLES20.GL_FLOAT, false, 0, posBuf)
        GLES20.glEnableVertexAttribArray(aTexLoc)
        GLES20.glVertexAttribPointer(aTexLoc, 2, GLES20.GL_FLOAT, false, 0, uvBuf)
    }

    private fun computeTileSize(maxTex: Int): Int {
        return max(MIN_TILE_DIM, min(MAX_TILE_DIM, maxTex - HALO_PX * 2 - 4))
    }

    private fun chooseEglConfig(display: EGLDisplay): EGLConfig? {
        val attribList = intArrayOf(
            EGL14.EGL_RENDERABLE_TYPE, EGL14.EGL_OPENGL_ES2_BIT,
            EGL14.EGL_SURFACE_TYPE, EGL14.EGL_PBUFFER_BIT,
            EGL14.EGL_RED_SIZE, 8,
            EGL14.EGL_GREEN_SIZE, 8,
            EGL14.EGL_BLUE_SIZE, 8,
            EGL14.EGL_ALPHA_SIZE, 8,
            EGL14.EGL_NONE,
        )
        val configs = arrayOfNulls<EGLConfig>(1)
        val numConfigs = IntArray(1)
        if (!EGL14.eglChooseConfig(display, attribList, 0, configs, 0, 1, numConfigs, 0) || numConfigs[0] == 0) {
            return null
        }
        return configs[0]
    }

    private fun makeFloatBuffer(values: FloatArray): FloatBuffer {
        return ByteBuffer.allocateDirect(values.size * 4)
            .order(ByteOrder.nativeOrder())
            .asFloatBuffer()
            .apply {
                put(values)
                position(0)
            }
    }

    private fun createProgram(vertexSrc: String, fragmentSrc: String): Int {
        val vs = compileShader(GLES20.GL_VERTEX_SHADER, vertexSrc)
        if (vs == 0) return 0
        val fs = compileShader(GLES20.GL_FRAGMENT_SHADER, fragmentSrc)
        if (fs == 0) {
            GLES20.glDeleteShader(vs)
            return 0
        }
        val program = GLES20.glCreateProgram()
        if (program == 0) {
            GLES20.glDeleteShader(vs)
            GLES20.glDeleteShader(fs)
            return 0
        }
        GLES20.glAttachShader(program, vs)
        GLES20.glAttachShader(program, fs)
        GLES20.glLinkProgram(program)
        val linked = IntArray(1)
        GLES20.glGetProgramiv(program, GLES20.GL_LINK_STATUS, linked, 0)
        GLES20.glDeleteShader(vs)
        GLES20.glDeleteShader(fs)
        if (linked[0] == 0) {
            GLES20.glDeleteProgram(program)
            return 0
        }
        return program
    }

    private fun compileShader(type: Int, src: String): Int {
        val shader = GLES20.glCreateShader(type)
        if (shader == 0) return 0
        GLES20.glShaderSource(shader, src)
        GLES20.glCompileShader(shader)
        val compiled = IntArray(1)
        GLES20.glGetShaderiv(shader, GLES20.GL_COMPILE_STATUS, compiled, 0)
        if (compiled[0] == 0) {
            GLES20.glDeleteShader(shader)
            return 0
        }
        return shader
    }

    private const val VERTEX_SHADER_ES2 = """
        attribute vec4 aPosition;
        attribute vec2 aTexCoord;
        varying vec2 vTexCoord;
        void main() {
            gl_Position = aPosition;
            vTexCoord = aTexCoord;
        }
    """

    /**
     * Pass 0: Extracts straight luminance into RGBA8 for clean, chroma-safe RL deconvolution.
     */
    private const val INIT_LUMA_FRAGMENT_ES2 = """
        #ifdef GL_FRAGMENT_PRECISION_HIGH
        precision highp float;
        #else
        precision mediump float;
        #endif

        varying vec2 vTexCoord;
        uniform sampler2D uOrigTex;

        void main() {
            vec4 px = texture2D(uOrigTex, vTexCoord);
            vec3 rgb = (px.a > 0.004) ? clamp(px.rgb / px.a, 0.0, 1.0) : vec3(0.0);
            float l = 0.299000 * rgb.r + 0.587000 * rgb.g + 0.114000 * rgb.b;
            gl_FragColor = vec4(l, l, l, 1.0);
        }
    """

    /**
     * Pass A of Richardson-Lucy iteration:
     * Computes forward re-blurred estimate PSF(est) and encodes ratio = I / PSF(est) in [0.5..2.0].
     */
    private const val RL_RATIO_FRAGMENT_ES2 = """
        #ifdef GL_FRAGMENT_PRECISION_HIGH
        precision highp float;
        #else
        precision mediump float;
        #endif

        varying vec2 vTexCoord;
        uniform sampler2D uOrigTex;
        uniform sampler2D uEstTex;
        uniform vec2 uTexelSize;
        uniform vec2 uBlurDir;
        uniform float uBlurRadius;
        uniform float uMotionWeight;

        float lumaOfOrig(vec2 uv) {
            vec4 px = texture2D(uOrigTex, clamp(uv, vec2(0.0), vec2(1.0)));
            vec3 rgb = (px.a > 0.004) ? clamp(px.rgb / px.a, 0.0, 1.0) : vec3(0.0);
            return 0.299000 * rgb.r + 0.587000 * rgb.g + 0.114000 * rgb.b;
        }

        float estAt(vec2 uv) {
            return texture2D(uEstTex, clamp(uv, vec2(0.0), vec2(1.0))).r;
        }

        float convolvePsf(vec2 uv) {
            float c = estAt(uv);
            vec2 stepIso = uTexelSize * uBlurRadius;
            vec2 stepDiag = stepIso * 0.72;
            float iso = c * 0.28 +
                (estAt(uv + vec2(0.0, -stepIso.y)) +
                 estAt(uv + vec2(0.0,  stepIso.y)) +
                 estAt(uv + vec2(-stepIso.x, 0.0)) +
                 estAt(uv + vec2( stepIso.x, 0.0))) * 0.125 +
                (estAt(uv + vec2(-stepDiag.x, -stepDiag.y)) +
                 estAt(uv + vec2( stepDiag.x, -stepDiag.y)) +
                 estAt(uv + vec2(-stepDiag.x,  stepDiag.y)) +
                 estAt(uv + vec2( stepDiag.x,  stepDiag.y))) * 0.055;

            vec2 d1 = uBlurDir * uTexelSize * uBlurRadius;
            vec2 d2 = d1 * 1.85;
            float mot = c * 0.28 +
                (estAt(uv + d1) + estAt(uv - d1)) * 0.22 +
                (estAt(uv + d2) + estAt(uv - d2)) * 0.14;

            return mix(iso, mot, uMotionWeight);
        }

        void main() {
            float origL = lumaOfOrig(vTexCoord);
            float reblur = convolvePsf(vTexCoord);
            float ratio = clamp(origL / max(reblur, 0.03), 0.55, 1.70);
            float enc = clamp((ratio - 0.5) / 1.5, 0.0, 1.0);
            gl_FragColor = vec4(enc, enc, enc, 1.0);
        }
    """

    /**
     * Pass B of Richardson-Lucy iteration:
     * Back-projects ratio with PSFᵀ, applies edge/shadow/skin damping and local anti-ringing bounds.
     */
    private const val RL_UPDATE_FRAGMENT_ES2 = """
        #ifdef GL_FRAGMENT_PRECISION_HIGH
        precision highp float;
        #else
        precision mediump float;
        #endif

        varying vec2 vTexCoord;
        uniform sampler2D uOrigTex;
        uniform sampler2D uEstTex;
        uniform sampler2D uRatioTex;
        uniform vec2 uTexelSize;
        uniform vec2 uBlurDir;
        uniform float uBlurRadius;
        uniform float uMotionWeight;
        uniform float uStepGain;
        uniform float uDeblurAmt;

        float lumaOfRgb(vec3 rgb) {
            return 0.299000 * rgb.r + 0.587000 * rgb.g + 0.114000 * rgb.b;
        }

        float origLumAt(vec2 uv) {
            vec4 px = texture2D(uOrigTex, clamp(uv, vec2(0.0), vec2(1.0)));
            vec3 rgb = (px.a > 0.004) ? clamp(px.rgb / px.a, 0.0, 1.0) : vec3(0.0);
            return lumaOfRgb(rgb);
        }

        float ratioAt(vec2 uv) {
            float enc = texture2D(uRatioTex, clamp(uv, vec2(0.0), vec2(1.0))).r;
            return 0.5 + enc * 1.5;
        }

        float convolvePsfRatio(vec2 uv) {
            float c = ratioAt(uv);
            vec2 stepIso = uTexelSize * uBlurRadius;
            vec2 stepDiag = stepIso * 0.72;
            float iso = c * 0.28 +
                (ratioAt(uv + vec2(0.0, -stepIso.y)) +
                 ratioAt(uv + vec2(0.0,  stepIso.y)) +
                 ratioAt(uv + vec2(-stepIso.x, 0.0)) +
                 ratioAt(uv + vec2( stepIso.x, 0.0))) * 0.125 +
                (ratioAt(uv + vec2(-stepDiag.x, -stepDiag.y)) +
                 ratioAt(uv + vec2( stepDiag.x, -stepDiag.y)) +
                 ratioAt(uv + vec2(-stepDiag.x,  stepDiag.y)) +
                 ratioAt(uv + vec2( stepDiag.x,  stepDiag.y))) * 0.055;

            vec2 d1 = uBlurDir * uTexelSize * uBlurRadius;
            vec2 d2 = d1 * 1.85;
            float mot = c * 0.28 +
                (ratioAt(uv + d1) + ratioAt(uv - d1)) * 0.22 +
                (ratioAt(uv + d2) + ratioAt(uv - d2)) * 0.14;

            return mix(iso, mot, uMotionWeight);
        }

        void main() {
            vec4 origPx = texture2D(uOrigTex, vTexCoord);
            vec3 rgb = (origPx.a > 0.004) ? clamp(origPx.rgb / origPx.a, 0.0, 1.0) : vec3(0.0);
            float origL = lumaOfRgb(rgb);
            float prevEst = texture2D(uEstTex, vTexCoord).r;

            float corr = convolvePsfRatio(vTexCoord);

            float lN = origLumAt(vTexCoord + vec2(0.0, -uTexelSize.y));
            float lS = origLumAt(vTexCoord + vec2(0.0,  uTexelSize.y));
            float lW = origLumAt(vTexCoord + vec2(-uTexelSize.x, 0.0));
            float lE = origLumAt(vTexCoord + vec2( uTexelSize.x, 0.0));
            float mn1 = min(min(lN, lS), min(min(lW, lE), origL));
            float mx1 = max(max(lN, lS), max(max(lW, lE), origL));
            float edgeGate = clamp(((mx1 - mn1) - 0.015) / 0.085, 0.20, 1.0);
            float shadowGate = clamp((origL - 0.025) / 0.12, 0.25, 1.0);

            float cb = -0.168736 * rgb.r - 0.331264 * rgb.g + 0.500000 * rgb.b + 0.5;
            float cr =  0.500000 * rgb.r - 0.418688 * rgb.g - 0.081312 * rgb.b + 0.5;
            float skinWeight = 0.0;
            if (rgb.r > rgb.g && rgb.g >= rgb.b && (rgb.r - rgb.b) > 0.039) {
                if (cb >= 0.298 && cb <= 0.502 && cr >= 0.514 && cr <= 0.690) {
                    float cbDist = abs(cb - 0.408) / 0.102;
                    float crDist = abs(cr - 0.592) / 0.090;
                    skinWeight = clamp(1.0 - length(vec2(cbDist, crDist)) * 0.72, 0.0, 1.0);
                }
            }

            float gain = uStepGain * edgeGate * shadowGate * (1.0 - skinWeight * 0.48);
            float updated = prevEst * (1.0 + (corr - 1.0) * gain);

            float haloMargin = 0.045 + 0.045 * uDeblurAmt;
            float clamped = clamp(updated, max(0.0, mn1 - haloMargin), min(1.0, mx1 + haloMargin));
            gl_FragColor = vec4(clamped, clamped, clamped, 1.0);
        }
    """

    /**
     * Final Polish Pass:
     * Applies deconvolved luminance delta back onto original chroma + AMD FidelityFX CAS
     * + directional motion edge crispness + 2-scale bilateral texture + skin protection.
     */
    private const val POLISH_FRAGMENT_ES2 = """
        #ifdef GL_FRAGMENT_PRECISION_HIGH
        precision highp float;
        #else
        precision mediump float;
        #endif

        varying vec2 vTexCoord;
        uniform sampler2D uOrigTex;
        uniform sampler2D uEstTex;
        uniform vec2 uTexelSize;
        uniform float uStrength;
        uniform float uDetail;
        uniform float uMotionWeight;
        uniform vec2 uBlurDir;
        uniform float uBlurRadius;

        float lumaOf(vec3 rgb) {
            return 0.299000 * rgb.r + 0.587000 * rgb.g + 0.114000 * rgb.b;
        }

        float estLum(vec2 uv) {
            return texture2D(uEstTex, clamp(uv, vec2(0.0), vec2(1.0))).r;
        }

        float bilateralW(float nL, float cL, float sigma, float spatialW) {
            float d = abs(nL - cL);
            return (d < sigma) ? (1.0 - d / sigma) * spatialW : 0.0;
        }

        float softCore(float v, float thresh) {
            float a = abs(v);
            if (a <= thresh) return 0.0;
            return (v >= 0.0) ? (a - thresh) : -(a - thresh);
        }

        float softClamp(float v, float maxMag) {
            return v / (1.0 + abs(v) / max(maxMag, 0.0001));
        }

        void main() {
            vec4 origPx = texture2D(uOrigTex, vTexCoord);
            if (uStrength <= 0.004 || origPx.a <= 0.004) {
                gl_FragColor = origPx;
                return;
            }

            vec3 rgb = clamp(origPx.rgb / origPx.a, 0.0, 1.0);
            float origL = lumaOf(rgb);
            float lC = estLum(vTexCoord);

            // 1. AMD FidelityFX CAS on deconvolved luminance
            float lN  = estLum(vTexCoord + vec2( 0.0, -uTexelSize.y));
            float lS  = estLum(vTexCoord + vec2( 0.0,  uTexelSize.y));
            float lW  = estLum(vTexCoord + vec2(-uTexelSize.x,  0.0));
            float lE  = estLum(vTexCoord + vec2( uTexelSize.x,  0.0));
            float lNW = estLum(vTexCoord + vec2(-uTexelSize.x, -uTexelSize.y));
            float lNE = estLum(vTexCoord + vec2( uTexelSize.x, -uTexelSize.y));
            float lSW = estLum(vTexCoord + vec2(-uTexelSize.x,  uTexelSize.y));
            float lSE = estLum(vTexCoord + vec2( uTexelSize.x,  uTexelSize.y));

            float mnL = min(min(min(lN, lS), min(lW, lE)), lC);
            float mxL = max(max(max(lN, lS), max(lW, lE)), lC);
            float amp = sqrt(clamp(min(mnL, 1.0 - mxL) / max(mxL, 0.0001), 0.0, 1.0));
            float casWeight = -amp * mix(0.08, 0.22, uDetail) * uStrength;
            float casDelta = (((lN + lS + lW + lE) * casWeight + lC) / max(1.0 + 4.0 * casWeight, 0.25)) - lC;

            // Gentle directional polish along motion axis
            vec2 dp = uBlurDir * uTexelSize * max(1.0, uBlurRadius * 0.8);
            float dirAvg = (estLum(vTexCoord + dp) + estLum(vTexCoord - dp)) * 0.5;
            float dirBoostRaw = (lC - dirAvg) * uMotionWeight * (0.24 + uDetail * 0.26) * uStrength;

            // 2. Fine 3×3 bilateral decomposition
            float fineSigma = 0.14;
            float sumF = lC * 2.0;
            float wtF = 2.0;
            float wf0 = bilateralW(lN,  lC, fineSigma, 1.0); sumF += lN  * wf0; wtF += wf0;
            float wf1 = bilateralW(lS,  lC, fineSigma, 1.0); sumF += lS  * wf1; wtF += wf1;
            float wf2 = bilateralW(lW,  lC, fineSigma, 1.0); sumF += lW  * wf2; wtF += wf2;
            float wf3 = bilateralW(lE,  lC, fineSigma, 1.0); sumF += lE  * wf3; wtF += wf3;
            float wf4 = bilateralW(lNW, lC, fineSigma, 0.7); sumF += lNW * wf4; wtF += wf4;
            float wf5 = bilateralW(lNE, lC, fineSigma, 0.7); sumF += lNE * wf5; wtF += wf5;
            float wf6 = bilateralW(lSW, lC, fineSigma, 0.7); sumF += lSW * wf6; wtF += wf6;
            float wf7 = bilateralW(lSE, lC, fineSigma, 0.7); sumF += lSE * wf7; wtF += wf7;
            float fineBase = sumF / wtF;

            // 3. Medium 5×5 sparse ring bilateral clarity
            float medSigma = 0.19;
            float m0 = estLum(vTexCoord + vec2( 0.0, -2.0 * uTexelSize.y));
            float m1 = estLum(vTexCoord + vec2( 0.0,  2.0 * uTexelSize.y));
            float m2 = estLum(vTexCoord + vec2(-2.0 * uTexelSize.x,  0.0));
            float m3 = estLum(vTexCoord + vec2( 2.0 * uTexelSize.x,  0.0));
            float m4 = estLum(vTexCoord + vec2(-2.0 * uTexelSize.x, -2.0 * uTexelSize.y));
            float m5 = estLum(vTexCoord + vec2( 2.0 * uTexelSize.x, -2.0 * uTexelSize.y));
            float m6 = estLum(vTexCoord + vec2(-2.0 * uTexelSize.x,  2.0 * uTexelSize.y));
            float m7 = estLum(vTexCoord + vec2( 2.0 * uTexelSize.x,  2.0 * uTexelSize.y));

            float sumM = fineBase * 1.8;
            float wtM = 1.8;
            float wm0 = bilateralW(m0, lC, medSigma, 1.0); sumM += m0 * wm0; wtM += wm0;
            float wm1 = bilateralW(m1, lC, medSigma, 1.0); sumM += m1 * wm1; wtM += wm1;
            float wm2 = bilateralW(m2, lC, medSigma, 1.0); sumM += m2 * wm2; wtM += wm2;
            float wm3 = bilateralW(m3, lC, medSigma, 1.0); sumM += m3 * wm3; wtM += wm3;
            float wm4 = bilateralW(m4, lC, medSigma, 0.65); sumM += m4 * wm4; wtM += wm4;
            float wm5 = bilateralW(m5, lC, medSigma, 0.65); sumM += m5 * wm5; wtM += wm5;
            float wm6 = bilateralW(m6, lC, medSigma, 0.65); sumM += m6 * wm6; wtM += wm6;
            float wm7 = bilateralW(m7, lC, medSigma, 0.65); sumM += m7 * wm7; wtM += wm7;
            float medBase = sumM / wtM;

            // 4. Smooth YCbCr skin-tone protection
            float cb = -0.168736 * rgb.r - 0.331264 * rgb.g + 0.500000 * rgb.b + 0.5;
            float cr =  0.500000 * rgb.r - 0.418688 * rgb.g - 0.081312 * rgb.b + 0.5;
            float skinWeight = 0.0;
            if (rgb.r > rgb.g && rgb.g >= rgb.b && (rgb.r - rgb.b) > 0.039) {
                if (cb >= 0.298 && cb <= 0.502 && cr >= 0.514 && cr <= 0.690) {
                    float cbDist = abs(cb - 0.408) / 0.102;
                    float crDist = abs(cr - 0.592) / 0.090;
                    skinWeight = clamp(1.0 - length(vec2(cbDist, crDist)) * 0.72, 0.0, 1.0);
                }
            }

            float deblurDelta = (lC - origL) * (1.0 - skinWeight * 0.42);
            float lumaNoiseGate = clamp((origL - 0.03) / 0.14, 0.28, 1.0);
            float fineGain = (0.48 + uDetail * 0.85) * uStrength;
            float medGain = (0.24 + uDetail * 0.46) * uStrength;

            float casBoost = softClamp(
                softCore(casDelta, 0.006) * 1.12 * lumaNoiseGate * (1.0 - skinWeight * 0.55),
                0.065 + 0.030 * uStrength
            );
            float dirBoost = softClamp(
                softCore(dirBoostRaw, 0.007) * lumaNoiseGate * (1.0 - skinWeight * 0.52),
                0.055 + 0.028 * uStrength
            );
            float fineBoost = softClamp(
                softCore(lC - fineBase, 0.010) * fineGain * lumaNoiseGate * (1.0 - skinWeight * 0.62),
                0.070 + 0.038 * uStrength
            );
            float medBoost = softClamp(
                softCore(fineBase - medBase, 0.014) * medGain * lumaNoiseGate * (1.0 - skinWeight * 0.42),
                0.050 + 0.030 * uStrength
            );

            vec3 outRgb = clamp(rgb + vec3(deblurDelta + casBoost + dirBoost + fineBoost + medBoost), 0.0, 1.0);
            gl_FragColor = vec4(outRgb * origPx.a, origPx.a);
        }
    """
}
