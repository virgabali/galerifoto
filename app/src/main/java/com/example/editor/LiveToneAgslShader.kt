package com.example.editor

import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.os.Build
import androidx.annotation.RequiresApi
import kotlin.math.abs

/**
 * Hardware-accelerated Android 13+ (API 33+) AGSL RuntimeShader for real-time 60–120 FPS
 * live slider previews of Highlights, Shadows, Skin Tone, Sharpness, and Film Grain
 * — with ZERO CPU pixel processing while dragging sliders (matching Snapseed / Google Photos).
 *
 * The [RuntimeShader] instance is created ONCE via [createShader] and reused across frames;
 * slider updates only push float uniforms (no GLSL/AGSL shader recompilation!).
 */
object LiveToneAgslShader {

    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    fun createShader(): RuntimeShader? = runCatching {
        RuntimeShader(LIVE_TONE_AGSL_SOURCE)
    }.getOrNull()

    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    fun needsShader(state: PhotoEditState): Boolean {
        return abs(state.highlights) > 0.5f ||
            abs(state.shadows) > 0.5f ||
            abs(state.skinTone) > 0.5f ||
            state.sharpness > 1f ||
            state.noise > 1f
    }

    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    fun updateRenderEffect(
        shader: RuntimeShader,
        state: PhotoEditState,
        viewportWidth: Float,
        viewportHeight: Float,
    ): RenderEffect? {
        if (!needsShader(state) || viewportWidth < 4f || viewportHeight < 4f) return null
        return runCatching {
            shader.setFloatUniform("uResolution", viewportWidth, viewportHeight)
            shader.setFloatUniform("uShadows", state.shadows / 100f)
            shader.setFloatUniform("uHighlights", state.highlights / 100f)
            shader.setFloatUniform("uSkinTone", state.skinTone / 100f)
            shader.setFloatUniform("uSharpness", if (state.sharpness > 1f) (state.sharpness / 100f) * 0.9f else 0f)
            shader.setFloatUniform("uGrain", if (state.noise > 1f) (state.noise / 100f) * (34f / 255f) else 0f)
            RenderEffect.createRuntimeShaderEffect(shader, "uImage")
        }.getOrNull()
    }

    private const val LIVE_TONE_AGSL_SOURCE = """
        uniform shader uImage;
        uniform float2 uResolution;
        uniform float uShadows;
        uniform float uHighlights;
        uniform float uSkinTone;
        uniform float uSharpness;
        uniform float uGrain;

        half4 main(float2 coord) {
            half4 src = uImage.eval(coord);
            float a = max(src.a, 0.0001);
            float3 rgb = clamp(src.rgb / a, 0.0, 1.0);

            // 1. Optional 4-neighbor unsharp masking (exact parity with CPU applyToneAndSharpness)
            if (uSharpness > 0.005) {
                float2 mx = max(uResolution - 1.0, float2(1.0));
                float3 top = clamp(uImage.eval(clamp(coord + float2(0.0, -1.0), float2(0.0), mx)).rgb / a, 0.0, 1.0);
                float3 bot = clamp(uImage.eval(clamp(coord + float2(0.0,  1.0), float2(0.0), mx)).rgb / a, 0.0, 1.0);
                float3 lft = clamp(uImage.eval(clamp(coord + float2(-1.0, 0.0), float2(0.0), mx)).rgb / a, 0.0, 1.0);
                float3 rgt = clamp(uImage.eval(clamp(coord + float2( 1.0, 0.0), float2(0.0), mx)).rgb / a, 0.0, 1.0);
                float3 avg = (top + bot + lft + rgt) * 0.25;
                rgb = clamp(rgb + (rgb - avg) * uSharpness, 0.0, 1.0);
            }

            // 2. Shadows & Highlights per-channel curve (exact parity with CPU tone LUT)
            if (abs(uShadows) > 0.005 || abs(uHighlights) > 0.005) {
                float3 shW = pow(clamp(1.0 - rgb, 0.0, 1.0), float3(2.2));
                float3 hiW = pow(clamp(rgb, 0.0, 1.0), float3(2.2));
                rgb = clamp(rgb + uShadows * 0.38 * shW + uHighlights * 0.35 * hiW, 0.0, 1.0);
            }

            // 3. Skin Tone adjustment (matches CPU warm/cool skin mask)
            if (abs(uSkinTone) > 0.005) {
                float r = rgb.r;
                float g = rgb.g;
                float b = rgb.b;
                float diffRB = r - b;
                if (r > g && g >= b && diffRB > (12.0 / 255.0)) {
                    float rgRatio = (r - g) / max(diffRB, 0.001);
                    float hueW = clamp(1.0 - abs(rgRatio - 0.45) * 2.2, 0.0, 1.0);
                    float satW = clamp(diffRB / (90.0 / 255.0), 0.0, 1.0);
                    float w = hueW * satW;
                    if (w > 0.04) {
                        rgb.r = clamp(r + uSkinTone * (22.0 / 255.0) * w, 0.0, 1.0);
                        rgb.g = clamp(g + uSkinTone * (12.0 / 255.0) * w, 0.0, 1.0);
                        rgb.b = clamp(b - uSkinTone * (10.0 / 255.0) * w, 0.0, 1.0);
                    }
                }
            }

            // 4. Film Grain (fast deterministic GPU hash noise)
            if (uGrain > 0.001) {
                float h = fract(sin(dot(floor(coord), float2(12.9898, 78.233))) * 43758.5453);
                float delta = (h * 2.0 - 1.0) * uGrain;
                rgb = clamp(rgb + float3(delta), 0.0, 1.0);
            }

            return half4(half3(rgb * src.a), src.a);
        }
    """
}
