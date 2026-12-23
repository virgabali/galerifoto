package com.example.util

import android.app.ActivityManager
import android.content.Context
import android.media.MediaCodecList
import android.opengl.EGL14
import android.opengl.EGLConfig
import android.opengl.EGLContext
import android.opengl.EGLDisplay
import android.opengl.EGLSurface
import android.opengl.GLES20
import android.os.Build
import com.example.editor.SuperPixelGpuProcessor
import kotlin.math.roundToInt

enum class CapabilityStatus {
    ACTIVE,
    LIMITED,
    UNSUPPORTED,
}

data class FeatureCapability(
    val id: String,
    val titleEn: String,
    val titleId: String,
    val status: CapabilityStatus,
    val badge: String,
    val detailEn: String,
    val detailId: String,
)

data class DeviceCapabilityReport(
    val deviceSummary: String,
    val androidSummary: String,
    val ramSummary: String,
    val gpuSummary: String,
    val maxTextureSize: Int,
    val features: List<FeatureCapability>,
)

object DeviceCapabilities {

    @Volatile
    private var cachedReport: DeviceCapabilityReport? = null

    fun inspect(context: Context, forceRefresh: Boolean = false): DeviceCapabilityReport {
        if (!forceRefresh) {
            cachedReport?.let { return it }
        }
        val appCtx = context.applicationContext
        val sdk = Build.VERSION.SDK_INT
        val am = appCtx.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        am?.getMemoryInfo(memInfo)
        val totalRamGb = (memInfo.totalMem / (1024.0 * 1024.0 * 1024.0))
        val heapMb = am?.largeMemoryClass ?: 128

        val glInfo = queryGpuInfo()
        val maxTex = glInfo.maxTextureSize
        val gpuRenderer = glInfo.renderer

        val spGpu = SuperPixelGpuProcessor.inspectGpuStatus(forceRefresh)
        val hwCodecs = inspectHardwareVideoCodecs()

        val features = buildList {
            // 1. Hardware Acceleration (Editor HWUI & GPU Textures)
            val hwStatus = when {
                maxTex >= 4096 -> CapabilityStatus.ACTIVE
                maxTex > 0 -> CapabilityStatus.LIMITED
                else -> CapabilityStatus.LIMITED
            }
            val hwBadge = if (maxTex > 0) "GPU ${maxTex}px" else "HWUI Active"
            add(
                FeatureCapability(
                    id = "hw_accel",
                    titleEn = "Editor Hardware Acceleration",
                    titleId = "Akselerasi Hardware Editor",
                    status = hwStatus,
                    badge = hwBadge,
                    detailEn = if (maxTex >= 4096) {
                        "Hardware rendering enabled ($gpuRenderer, max texture ${maxTex}×${maxTex}px)."
                    } else if (maxTex > 0) {
                        "GPU texture limit is ${maxTex}×${maxTex}px; large photos automatically process in 512×512 tiles."
                    } else {
                        "HWUI hardware acceleration is enabled. GPU texture query is unavailable on this driver."
                    },
                    detailId = if (maxTex >= 4096) {
                        "Rendering hardware aktif ($gpuRenderer, batas tekstur ${maxTex}×${maxTex}px)."
                    } else if (maxTex > 0) {
                        "Batas tekstur GPU ${maxTex}×${maxTex}px; foto besar otomatis diproses per-tile 512×512."
                    } else {
                        "Akselerasi HWUI aktif. Info batas tekstur GPU tidak tersedia di driver ini."
                    },
                )
            )

            // 2. Super Pixel Photo Unblur GPU Shader (1:1 Native Resolution, RL Deconvolution + CAS)
            when {
                spGpu.agslAvailable && spGpu.glesAvailable -> add(
                    FeatureCapability(
                        id = "super_pixel_ai",
                        titleEn = "Super Pixel (Photo Unblur • GPU)",
                        titleId = "Super Pixel (Photo Unblur • GPU)",
                        status = CapabilityStatus.ACTIVE,
                        badge = "AGSL + GLES",
                        detailEn = "Offline 1:1 Photo Unblur (${spGpu.renderer}): auto-detects shake/defocus blur. Live preview uses dual-pass AGSL (60–120 FPS); export runs 3-pass Richardson-Lucy GPU deconvolution (${spGpu.tileSize}px tiles).",
                        detailId = "Photo Unblur 1:1 offline (${spGpu.renderer}): deteksi otomatis blur goyang/fokus. Pratinjau live pakai AGSL 2-pass (60–120 FPS); ekspor jalankan dekonvolusi Richardson-Lucy 3-pass di GPU (${spGpu.tileSize}px/tile).",
                    )
                )
                spGpu.glesAvailable -> add(
                    FeatureCapability(
                        id = "super_pixel_ai",
                        titleEn = "Super Pixel (Photo Unblur • GPU)",
                        titleId = "Super Pixel (Photo Unblur • GPU)",
                        status = CapabilityStatus.ACTIVE,
                        badge = "GLES 2.0 GPU",
                        detailEn = "Offline 1:1 Photo Unblur (${spGpu.renderer}): API $sdk uses 3-pass OpenGL ES 2.0 Richardson-Lucy GPU deconvolution (${spGpu.tileSize}px tiles) without upscaling.",
                        detailId = "Photo Unblur 1:1 offline (${spGpu.renderer}): API $sdk memakai dekonvolusi Richardson-Lucy 3-pass di GPU OpenGL ES 2.0 (${spGpu.tileSize}px/tile) tanpa mengubah resolusi.",
                    )
                )
                else -> add(
                    FeatureCapability(
                        id = "super_pixel_ai",
                        titleEn = "Super Pixel (Photo Unblur • GPU)",
                        titleId = "Super Pixel (Photo Unblur • GPU)",
                        status = CapabilityStatus.LIMITED,
                        badge = "Tiled Fallback",
                        detailEn = "OpenGL ES 2.0 EGL context unavailable on this driver. Automatically using offline CPU tiled 1:1 deconvolution + CAS fallback.",
                        detailId = "Konteks OpenGL ES 2.0 EGL tidak tersedia di driver ini. Otomatis memakai fallback CPU tiled dekonvolusi 1:1 offline.",
                    )
                )
            }

            // 3. Ultra HDR AGSL Live GPU Preview (Android 13+ / API 33+)
            val agslOk = sdk >= Build.VERSION_CODES.TIRAMISU
            add(
                FeatureCapability(
                    id = "ultra_hdr_agsl",
                    titleEn = "Ultra HDR Live GPU Shader",
                    titleId = "Ultra HDR Shader GPU Live",
                    status = if (agslOk) CapabilityStatus.ACTIVE else CapabilityStatus.LIMITED,
                    badge = if (agslOk) "AGSL GPU" else "CPU Tiled",
                    detailEn = if (agslOk) {
                        "Android ${Build.VERSION.RELEASE} supports real-time AGSL RuntimeShader preview at 60–120 FPS."
                    } else {
                        "Requires Android 13 (API 33+) for AGSL GPU shaders. Current Android ${Build.VERSION.RELEASE} (API $sdk) uses tiled CPU preview."
                    },
                    detailId = if (agslOk) {
                        "Android ${Build.VERSION.RELEASE} mendukung pratinjau real-time AGSL RuntimeShader 60–120 FPS."
                    } else {
                        "Butuh Android 13 (API 33+) untuk shader GPU AGSL. Perangkat Anda (Android ${Build.VERSION.RELEASE}, API $sdk) memakai fallback CPU tiled."
                    },
                )
            )

            // 4. Ultra HDR Native Gain Map Export (Android 14+ / API 34+)
            val gainmapOk = sdk >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE
            add(
                FeatureCapability(
                    id = "ultra_hdr_gainmap",
                    titleEn = "Ultra HDR Gain Map Export",
                    titleId = "Ekspor Gain Map Ultra HDR",
                    status = if (gainmapOk) CapabilityStatus.ACTIVE else CapabilityStatus.UNSUPPORTED,
                    badge = if (gainmapOk) "ISO GainMap" else "SDR Only",
                    detailEn = if (gainmapOk) {
                        "Android ${Build.VERSION.RELEASE} embeds native HDR Gain Maps in JPEG exports for OLED peak brightness."
                    } else {
                        "Requires Android 14 (API 34+). On Android ${Build.VERSION.RELEASE} (API $sdk), Ultra HDR still enhances tone/color but saves as standard SDR JPEG."
                    },
                    detailId = if (gainmapOk) {
                        "Android ${Build.VERSION.RELEASE} menyematkan Gain Map HDR asli ke file JPEG agar area terang tampil maksimal di layar OLED."
                    } else {
                        "Butuh Android 14 (API 34+). Di Android ${Build.VERSION.RELEASE} (API $sdk), tone/warna tetap ditingkatkan tetapi disimpan sebagai JPEG SDR biasa."
                    },
                )
            )

            // 5. Full Original Resolution Export (RAM check)
            val fullResOk = totalRamGb >= 3.6 && heapMb >= 256
            add(
                FeatureCapability(
                    id = "full_res_export",
                    titleEn = "Original Resolution Export",
                    titleId = "Ekspor Resolusi Asli Penuh",
                    status = if (fullResOk) CapabilityStatus.ACTIVE else CapabilityStatus.LIMITED,
                    badge = "${"%.1f".format(totalRamGb)} GB RAM",
                    detailEn = if (fullResOk) {
                        "Sufficient memory (${heapMb} MB heap) to export edits at 100% original resolution into the source folder."
                    } else {
                        "Limited memory (${"%.1f".format(totalRamGb)} GB RAM, ${heapMb} MB heap). Extreme 50–108 MP files may auto-step down to 6144px to prevent crash."
                    },
                    detailId = if (fullResOk) {
                        "Memori cukup (${heapMb} MB heap) untuk mengekspor foto pada resolusi asli 100% ke folder yang sama dengan file asli."
                    } else {
                        "Memori terbatas (${"%.1f".format(totalRamGb)} GB RAM, ${heapMb} MB heap). Foto ekstrem 50–108 MP otomatis diturunkan ke 6144px jika memori penuh."
                    },
                )
            )

            // 6. Hardware Video Codecs (MKV / MP4 / HEVC / VP9 / AV1)
            val codecSummary = if (hwCodecs.isEmpty()) "Software" else hwCodecs.joinToString(", ")
            add(
                FeatureCapability(
                    id = "video_hw_codecs",
                    titleEn = "Video Hardware Decoders",
                    titleId = "Dekoder Hardware Video",
                    status = if (hwCodecs.isNotEmpty()) CapabilityStatus.ACTIVE else CapabilityStatus.LIMITED,
                    badge = if (hwCodecs.isNotEmpty()) "${hwCodecs.size} HW Codecs" else "SW Decode",
                    detailEn = if (hwCodecs.isNotEmpty()) {
                        "Hardware accelerated: $codecSummary. Other formats in MKV containers use software decoding."
                    } else {
                        "No dedicated hardware video decoder reported; playback relies on software decoding."
                    },
                    detailId = if (hwCodecs.isNotEmpty()) {
                        "Akselerasi hardware aktif: $codecSummary. Format lain di MKV akan memakai dekode software."
                    } else {
                        "Dekoder hardware tidak terdeteksi; pemutaran video bergantung pada dekode software."
                    },
                )
            )
        }

        val abi = Build.SUPPORTED_ABIS.firstOrNull().orEmpty()
        return DeviceCapabilityReport(
            deviceSummary = "${Build.MANUFACTURER.replaceFirstChar { it.uppercase() }} ${Build.MODEL}" +
                if (abi.isNotBlank()) " • $abi" else "",
            androidSummary = "Android ${Build.VERSION.RELEASE} (API $sdk)",
            ramSummary = "${"%.1f".format(totalRamGb)} GB RAM (${heapMb} MB heap)",
            gpuSummary = if (maxTex > 0) "$gpuRenderer (${maxTex}px)" else gpuRenderer,
            maxTextureSize = maxTex,
            features = features,
        ).also { cachedReport = it }
    }

    private data class GpuInfo(val renderer: String, val maxTextureSize: Int)

    private fun queryGpuInfo(): GpuInfo {
        return runCatching {
            val display: EGLDisplay = EGL14.eglGetDisplay(EGL14.EGL_DEFAULT_DISPLAY)
            if (display == EGL14.EGL_NO_DISPLAY) return GpuInfo("GPU", 0)
            val version = IntArray(2)
            if (!EGL14.eglInitialize(display, version, 0, version, 1)) {
                return GpuInfo("GPU", 0)
            }
            val attribList = intArrayOf(
                EGL14.EGL_RENDERABLE_TYPE, EGL14.EGL_OPENGL_ES2_BIT,
                EGL14.EGL_SURFACE_TYPE, EGL14.EGL_PBUFFER_BIT,
                EGL14.EGL_RED_SIZE, 8,
                EGL14.EGL_GREEN_SIZE, 8,
                EGL14.EGL_BLUE_SIZE, 8,
                EGL14.EGL_NONE,
            )
            val configs = arrayOfNulls<EGLConfig>(1)
            val numConfigs = IntArray(1)
            if (!EGL14.eglChooseConfig(display, attribList, 0, configs, 0, 1, numConfigs, 0) || numConfigs[0] == 0) {
                EGL14.eglTerminate(display)
                return GpuInfo("GPU", 0)
            }
            val config = configs[0]!!
            val ctxAttribs = intArrayOf(EGL14.EGL_CONTEXT_CLIENT_VERSION, 2, EGL14.EGL_NONE)
            val eglContext: EGLContext = EGL14.eglCreateContext(display, config, EGL14.EGL_NO_CONTEXT, ctxAttribs, 0)
            val surfAttribs = intArrayOf(EGL14.EGL_WIDTH, 1, EGL14.EGL_HEIGHT, 1, EGL14.EGL_NONE)
            val eglSurface: EGLSurface = EGL14.eglCreatePbufferSurface(display, config, surfAttribs, 0)
            EGL14.eglMakeCurrent(display, eglSurface, eglSurface, eglContext)

            val maxSizeBuf = IntArray(1)
            GLES20.glGetIntegerv(GLES20.GL_MAX_TEXTURE_SIZE, maxSizeBuf, 0)
            val renderer = GLES20.glGetString(GLES20.GL_RENDERER)?.trim().takeUnless { it.isNullOrEmpty() } ?: "GPU"

            EGL14.eglMakeCurrent(display, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_CONTEXT)
            EGL14.eglDestroySurface(display, eglSurface)
            EGL14.eglDestroyContext(display, eglContext)
            EGL14.eglTerminate(display)

            GpuInfo(renderer = renderer, maxTextureSize = maxSizeBuf[0])
        }.getOrDefault(GpuInfo("GPU", 0))
    }

    private fun inspectHardwareVideoCodecs(): List<String> {
        return runCatching {
            val found = linkedSetOf<String>()
            val targets = listOf(
                "video/avc" to "H.264",
                "video/hevc" to "HEVC",
                "video/x-vnd.on2.vp9" to "VP9",
                "video/av01" to "AV1",
            )
            val list = MediaCodecList(MediaCodecList.REGULAR_CODECS).codecInfos
            for (info in list) {
                if (info.isEncoder) continue
                val isHw = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    info.isHardwareAccelerated
                } else {
                    val n = info.name.lowercase()
                    !n.startsWith("omx.google.") && !n.startsWith("c2.android.") && !n.contains(".sw.")
                }
                if (!isHw) continue
                for ((mime, label) in targets) {
                    if (info.supportedTypes.any { it.equals(mime, ignoreCase = true) }) {
                        found.add(label)
                    }
                }
            }
            found.toList()
        }.getOrDefault(emptyList())
    }
}
