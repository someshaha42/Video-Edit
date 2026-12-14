package com.example.engine

import android.opengl.GLES11Ext
import android.opengl.GLES32
import android.util.Log
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import java.nio.ShortBuffer

object GlShaderUtils {
    private const val TAG = "GlShaderUtils"

    fun createProgram(vertexSource: String, fragmentSource: String): Int {
        val vs = compileShader(GLES32.GL_VERTEX_SHADER, vertexSource)
        val fs = compileShader(GLES32.GL_FRAGMENT_SHADER, fragmentSource)
        if (vs == 0 || fs == 0) return 0
        val program = GLES32.glCreateProgram()
        GLES32.glAttachShader(program, vs)
        GLES32.glAttachShader(program, fs)
        GLES32.glLinkProgram(program)
        val status = IntArray(1)
        GLES32.glGetProgramiv(program, GLES32.GL_LINK_STATUS, status, 0)
        if (status[0] == 0) {
            Log.e(TAG, "Program link error: ${GLES32.glGetProgramInfoLog(program)}")
            GLES32.glDeleteProgram(program)
            return 0
        }
        GLES32.glDeleteShader(vs)
        GLES32.glDeleteShader(fs)
        return program
    }

    private fun compileShader(type: Int, source: String): Int {
        val shader = GLES32.glCreateShader(type)
        GLES32.glShaderSource(shader, source)
        GLES32.glCompileShader(shader)
        val status = IntArray(1)
        GLES32.glGetShaderiv(shader, GLES32.GL_COMPILE_STATUS, status, 0)
        if (status[0] == 0) {
            Log.e(TAG, "Shader compile error: ${GLES32.glGetShaderInfoLog(shader)}")
            GLES32.glDeleteShader(shader)
            return 0
        }
        return shader
    }

    fun allocateFloatBuffer(data: FloatArray): FloatBuffer =
        ByteBuffer.allocateDirect(data.size * 4)
            .order(ByteOrder.nativeOrder())
            .asFloatBuffer()
            .apply {
                put(data)
                position(0)
            }

    fun allocateShortBuffer(data: ShortArray): ShortBuffer =
        ByteBuffer.allocateDirect(data.size * 2)
            .order(ByteOrder.nativeOrder())
            .asShortBuffer()
            .apply {
                put(data)
                position(0)
            }
}

/**
 * Shared OpenGL ES 3.2 shaders with GPU-side MVP matrix transforms, subdivision corner-pin,
 * chroma key, 8-channel HSL, masks, mosaic, blend modes, SDF text, and spline rendering.
 */
object GlShaderSources {

    const val LAYER_VERTEX_SHADER = """#version 320 es
        layout(location = 0) in vec2 aNormPos; // [0..1] grid vertex
        uniform mat4 uMVPMatrix;
        uniform vec4 uCropRect; // left, top, right, bottom
        uniform vec2 uCornerTL;
        uniform vec2 uCornerTR;
        uniform vec2 uCornerBL;
        uniform vec2 uCornerBR;
        uniform float uFlipX;
        uniform float uFlipY;
        uniform float uAspect;

        out vec2 vTexCoord;
        out vec2 vLocalUv;

        void main() {
            // Bilinear corner-pin interpolation in normalized [-1..1] layer space
            vec2 top = mix(uCornerTL, uCornerTR, aNormPos.x);
            vec2 bot = mix(uCornerBL, uCornerBR, aNormPos.x);
            vec2 pinned = mix(top, bot, aNormPos.y);
            // Convert [0..1] -> [-1..1] quad space with layer aspect
            vec2 quadPos = vec2((pinned.x * 2.0 - 1.0) * uAspect, 1.0 - pinned.y * 2.0);
            gl_Position = uMVPMatrix * vec4(quadPos, 0.0, 1.0);

            vec2 uv = aNormPos;
            if (uFlipX > 0.5) uv.x = 1.0 - uv.x;
            if (uFlipY > 0.5) uv.y = 1.0 - uv.y;
            vLocalUv = uv;
            vTexCoord = vec2(
                mix(uCropRect.x, uCropRect.z, uv.x),
                mix(uCropRect.y, uCropRect.w, uv.y)
            );
        }
    """

    private fun buildLayerFragmentShader(isExternalOes: Boolean): String {
        val header = if (isExternalOes) {
            """#version 320 es
            #extension GL_OES_EGL_image_external_essl3 : require
            precision highp float;
            uniform samplerExternalOES uExternalTex;
            """
        } else {
            """#version 320 es
            precision highp float;
            uniform sampler2D uTexture;
            """
        }
        val sampleCall = if (isExternalOes) "texture(uExternalTex, uv)" else "texture(uTexture, uv)"

        return """$header
            uniform sampler2D uOverlayTex;
            uniform sampler2D uEraserMaskTex;
            uniform sampler2D uBackdropTex;
            uniform vec2 uResolution;

            in vec2 vTexCoord;
            in vec2 vLocalUv;

            // Green screen
            uniform int uGsEnabled;
            uniform vec3 uGsKeyColor;
            uniform float uGsTolerance;
            uniform float uGsFeather;
            uniform float uGsChoke;
            uniform float uGsDeSpill;
            uniform float uGsColorMatch;
            uniform int uGsPreviewMode; // 0=final, 1=alpha matte, 2=split

            // Adjustments + 8-channel HSL
            uniform float uOpacity;
            uniform float uExposure;
            uniform float uSaturation;
            uniform float uShadow;
            uniform float uSharpen;
            uniform float uHue;
            uniform vec3 uHslAdjust[8];

            // Mask
            uniform int uMaskType; // 0=none,1=linear,2=mirror,3=radial,4=rect
            uniform vec4 uMaskRect; // cx, cy, w, h
            uniform float uMaskRotRad;
            uniform float uMaskFeather;
            uniform float uMaskCorner;
            uniform int uMaskInvert;

            // Mosaic
            uniform int uMosaicEnabled;
            uniform int uMosaicStyle; // 0=blur,1=glass,2=mosaic,3=hex,4=tri
            uniform int uMosaicShape; // 0=sq,1=circle,2=pill,3=tear
            uniform vec4 uMosaicRect; // cx, cy, w, h
            uniform float uMosaicRotRad;
            uniform float uMosaicIntensity;
            uniform float uMosaicOpacity;

            // Texture overlay masked inside layer
            uniform int uTexOverlayEnabled;
            uniform vec4 uTexOverlayTransform; // zoom, moveX, moveY, rotRad
            uniform float uTexOverlayOpacity;

            // Eraser & Blend
            uniform int uEraserEnabled;
            uniform int uBlendMode; // 0..10
            uniform int uBlendInvert;

            out vec4 fragColor;

            vec3 rgb2hsl(vec3 c) {
                float maxC = max(max(c.r, c.g), c.b);
                float minC = min(min(c.r, c.g), c.b);
                float l = (maxC + minC) * 0.5;
                float s = 0.0;
                float h = 0.0;
                if (maxC != minC) {
                    float d = maxC - minC;
                    s = l > 0.5 ? d / (2.0 - maxC - minC) : d / (maxC + minC);
                    if (maxC == c.r) h = (c.g - c.b) / d + (c.g < c.b ? 6.0 : 0.0);
                    else if (maxC == c.g) h = (c.b - c.r) / d + 2.0;
                    else h = (c.r - c.g) / d + 4.0;
                    h /= 6.0;
                }
                return vec3(h, s, l);
            }

            float hue2rgb(float p, float q, float t) {
                if (t < 0.0) t += 1.0;
                if (t > 1.0) t -= 1.0;
                if (t < 1.0 / 6.0) return p + (q - p) * 6.0 * t;
                if (t < 0.5) return q;
                if (t < 2.0 / 3.0) return p + (q - p) * (2.0 / 3.0 - t) * 6.0;
                return p;
            }

            vec3 hsl2rgb(vec3 hsl) {
                if (hsl.y <= 0.0001) return vec3(hsl.z);
                float q = hsl.z < 0.5 ? hsl.z * (1.0 + hsl.y) : hsl.z + hsl.y - hsl.z * hsl.y;
                float p = 2.0 * hsl.z - q;
                return vec3(
                    hue2rgb(p, q, hsl.x + 1.0 / 3.0),
                    hue2rgb(p, q, hsl.x),
                    hue2rgb(p, q, hsl.x - 1.0 / 3.0)
                );
            }

            vec4 sampleBase(vec2 uv) {
                return $sampleCall;
            }

            vec3 applyBlend(vec3 base, vec3 src, int mode) {
                if (mode == 1) return max(base, src); // LIGHTEN
                if (mode == 2) return 1.0 - (1.0 - base) * (1.0 - src); // SCREEN
                if (mode == 3) return min(vec3(1.0), base / max(vec3(0.004), 1.0 - src)); // DODGE
                if (mode == 4) return min(base, src); // DARKEN
                if (mode == 5) return base * src; // MULTIPLY
                if (mode == 6) { // OVERLAY
                    return mix(2.0 * base * src, 1.0 - 2.0 * (1.0 - base) * (1.0 - src), step(0.5, base));
                }
                if (mode == 7) { // HARD
                    return mix(2.0 * base * src, 1.0 - 2.0 * (1.0 - base) * (1.0 - src), step(0.5, src));
                }
                if (mode == 8) { // ISOLATE
                    float lum = dot(src, vec3(0.299, 0.587, 0.114));
                    return mix(vec3(lum), src, smoothstep(0.35, 0.75, lum));
                }
                if (mode == 9) { // CONTRAST
                    return clamp((src - 0.5) * 1.45 + 0.5, 0.0, 1.0);
                }
                if (mode == 10) { // DIVIDE
                    return clamp(base / max(vec3(0.02), src), 0.0, 1.0);
                }
                return src;
            }

            float computeMaskAlpha(vec2 uv) {
                if (uMaskType == 0) return 1.0;
                vec2 d = uv - uMaskRect.xy;
                float c = cos(-uMaskRotRad);
                float s = sin(-uMaskRotRad);
                vec2 p = vec2(d.x * c - d.y * s, d.x * s + d.y * c);
                float f = max(0.005, uMaskFeather * 0.35);
                float a = 1.0;
                if (uMaskType == 1) { // Linear
                    a = smoothstep(-f, f, -p.y);
                } else if (uMaskType == 2) { // Mirror
                    float halfH = max(0.02, uMaskRect.w * 0.5);
                    a = 1.0 - smoothstep(halfH - f, halfH + f, abs(p.y));
                } else if (uMaskType == 3) { // Radial
                    vec2 rad = max(vec2(0.02), uMaskRect.zw * 0.5);
                    float dist = length(p / rad);
                    a = 1.0 - smoothstep(1.0 - f, 1.0 + f, dist);
                } else if (uMaskType == 4) { // Rectangle with rounded corners
                    vec2 halfSize = max(vec2(0.02), uMaskRect.zw * 0.5);
                    float cr = min(uMaskCorner, min(halfSize.x, halfSize.y));
                    vec2 q = abs(p) - halfSize + cr;
                    float dist = length(max(q, 0.0)) + min(max(q.x, q.y), 0.0) - cr;
                    a = 1.0 - smoothstep(-f * 0.5, f * 0.5, dist);
                }
                return uMaskInvert == 1 ? (1.0 - a) : a;
            }

            void main() {
                vec2 uv = clamp(vTexCoord, 0.0, 1.0);
                vec4 col = sampleBase(uv);

                // Sharpen via 4-neighbor high-pass
                if (uSharpen > 0.01) {
                    vec2 texel = 1.0 / max(uResolution, vec2(64.0));
                    vec3 n = sampleBase(uv + vec2(0.0, texel.y)).rgb;
                    vec3 s = sampleBase(uv - vec2(0.0, texel.y)).rgb;
                    vec3 e = sampleBase(uv + vec2(texel.x, 0.0)).rgb;
                    vec3 w = sampleBase(uv - vec2(texel.x, 0.0)).rgb;
                    vec3 lap = col.rgb * 4.0 - (n + s + e + w);
                    col.rgb = clamp(col.rgb + lap * (uSharpen * 0.012), 0.0, 1.0);
                }

                // Mosaic / Blur / Glass / Hexagon / Triangle region
                if (uMosaicEnabled == 1) {
                    vec2 md = vLocalUv - uMosaicRect.xy;
                    float mc = cos(-uMosaicRotRad);
                    float ms = sin(-uMosaicRotRad);
                    vec2 mp = vec2(md.x * mc - md.y * ms, md.x * ms + md.y * mc);
                    vec2 mHalf = max(vec2(0.02), uMosaicRect.zw * 0.5);
                    bool inside = false;
                    if (uMosaicShape == 0) {
                        inside = abs(mp.x) <= mHalf.x && abs(mp.y) <= mHalf.y;
                    } else if (uMosaicShape == 1) {
                        inside = length(mp / mHalf) <= 1.0;
                    } else {
                        vec2 q = abs(mp) - mHalf + min(mHalf.x, mHalf.y) * 0.5;
                        inside = length(max(q, 0.0)) <= min(mHalf.x, mHalf.y) * 0.5;
                    }
                    if (inside) {
                        float cellCount = mix(90.0, 14.0, clamp(uMosaicIntensity, 0.0, 1.0));
                        vec2 mUv = uv;
                        if (uMosaicStyle == 0) { // Blur
                            vec2 off = vec2(uMosaicIntensity * 0.012);
                            vec4 b = (sampleBase(uv + off) + sampleBase(uv - off) +
                                      sampleBase(uv + vec2(off.x, -off.y)) + sampleBase(uv + vec2(-off.x, off.y))) * 0.25;
                            col = mix(col, b, uMosaicOpacity);
                        } else if (uMosaicStyle == 1) { // Glass refraction
                            vec2 wave = vec2(sin(uv.y * cellCount * 1.4), cos(uv.x * cellCount * 1.4)) * 0.015 * uMosaicIntensity;
                            col = mix(col, sampleBase(clamp(uv + wave, 0.0, 1.0)), uMosaicOpacity);
                        } else if (uMosaicStyle == 2) { // Square Mosaic
                            mUv = floor(uv * cellCount) / cellCount + 0.5 / cellCount;
                            col = mix(col, sampleBase(mUv), uMosaicOpacity);
                        } else if (uMosaicStyle == 3) { // Hexagon
                            vec2 p = uv * cellCount;
                            vec2 r = vec2(1.0, 1.73205);
                            vec2 h = r * 0.5;
                            vec2 a = mod(p, r) - h;
                            vec2 b = mod(p - h, r) - h;
                            vec2 gv = dot(a, a) < dot(b, b) ? a : b;
                            mUv = clamp((p - gv) / cellCount, 0.0, 1.0);
                            col = mix(col, sampleBase(mUv), uMosaicOpacity);
                        } else { // Triangle
                            vec2 p = uv * cellCount;
                            vec2 base = floor(p);
                            vec2 f = fract(p);
                            vec2 center = (f.x + f.y < 1.0) ? base + vec2(0.33, 0.33) : base + vec2(0.67, 0.67);
                            mUv = clamp(center / cellCount, 0.0, 1.0);
                            col = mix(col, sampleBase(mUv), uMosaicOpacity);
                        }
                    }
                }

                // Texture masked inside layer
                if (uTexOverlayEnabled == 1) {
                    vec2 td = vLocalUv - 0.5 - vec2(uTexOverlayTransform.y, -uTexOverlayTransform.z) * 0.5;
                    float tc = cos(-uTexOverlayTransform.w);
                    float ts = sin(-uTexOverlayTransform.w);
                    vec2 tuv = vec2(td.x * tc - td.y * ts, td.x * ts + td.y * tc) / max(0.05, uTexOverlayTransform.x) + 0.5;
                    if (tuv.x >= 0.0 && tuv.x <= 1.0 && tuv.y >= 0.0 && tuv.y <= 1.0) {
                        vec4 tCol = texture(uOverlayTex, tuv);
                        col.rgb = mix(col.rgb, tCol.rgb, tCol.a * uTexOverlayOpacity);
                    }
                }

                // Exposure & Shadow
                col.rgb *= exp2(uExposure * 0.02);
                if (abs(uShadow) > 0.01) {
                    float lum = dot(col.rgb, vec3(0.299, 0.587, 0.114));
                    float shadowMask = (1.0 - lum) * (1.0 - lum);
                    col.rgb = clamp(col.rgb + shadowMask * (uShadow * 0.006), 0.0, 1.0);
                }

                // Global Saturation + Hue + 8-Channel HSL
                vec3 hsl = rgb2hsl(clamp(col.rgb, 0.0, 1.0));
                hsl.x = fract(hsl.x + uHue / 360.0);
                hsl.y = clamp(hsl.y * (1.0 + uSaturation * 0.01), 0.0, 1.0);

                // 8-channel selective HSL (bands around 0, 30, 60, 120, 180, 240, 275, 320 deg)
                float deg = hsl.x * 360.0;
                float centers[8] = float[8](0.0, 30.0, 60.0, 120.0, 180.0, 240.0, 275.0, 320.0);
                for (int i = 0; i < 8; i++) {
                    float diff = abs(mod(deg - centers[i] + 540.0, 360.0) - 180.0);
                    float w = smoothstep(42.0, 0.0, diff);
                    if (w > 0.001) {
                        hsl.x = fract(hsl.x + (uHslAdjust[i].x / 360.0) * w);
                        hsl.y = clamp(hsl.y + (uHslAdjust[i].y * 0.01) * w, 0.0, 1.0);
                        hsl.z = clamp(hsl.z + (uHslAdjust[i].z * 0.005) * w, 0.0, 1.0);
                    }
                }
                col.rgb = hsl2rgb(hsl);

                // Green Screen Chroma Key + Feather + Choke + De-spill + Color Match
                if (uGsEnabled == 1) {
                    vec3 key = uGsKeyColor;
                    float dist = distance(col.rgb, key);
                    float edgeLow = max(0.01, uGsTolerance * 0.75 + uGsChoke * 0.12);
                    float edgeHigh = edgeLow + max(0.02, uGsFeather * 0.45);
                    float matte = smoothstep(edgeLow, edgeHigh, dist);

                    // De-spill green reflection
                    float greenExcess = max(0.0, col.g - max(col.r, col.b));
                    col.g -= greenExcess * uGsDeSpill;

                    // Color temperature / match
                    float tempShift = (uGsColorMatch - 0.5) * 0.25;
                    col.r = clamp(col.r + tempShift, 0.0, 1.0);
                    col.b = clamp(col.b - tempShift, 0.0, 1.0);

                    if (uGsPreviewMode == 1) {
                        col = vec4(vec3(matte), 1.0);
                    } else if (uGsPreviewMode == 2) {
                        if (vLocalUv.x > 0.5) {
                            col = vec4(vec3(matte), 1.0);
                        } else {
                            col.a *= matte;
                        }
                    } else {
                        col.a *= matte;
                    }
                }

                // Mask & Eraser
                float maskA = computeMaskAlpha(vLocalUv);
                col.a *= maskA;
                if (uEraserEnabled == 1) {
                    float erA = texture(uEraserMaskTex, vLocalUv).a;
                    col.a *= erA;
                }
                if (uBlendInvert == 1) {
                    col.a = 1.0 - col.a;
                }

                // Blend against backdrop FBO if non-Normal
                if (uBlendMode > 0) {
                    vec2 screenUv = gl_FragCoord.xy / max(uResolution, vec2(1.0));
                    vec3 bg = texture(uBackdropTex, screenUv).rgb;
                    col.rgb = applyBlend(bg, col.rgb, uBlendMode);
                }

                col.a *= uOpacity;
                fragColor = vec4(col.rgb * col.a, col.a);
            }
        """
    }

    val LAYER_FRAGMENT_2D = buildLayerFragmentShader(isExternalOes = false)
    val LAYER_FRAGMENT_OES = buildLayerFragmentShader(isExternalOes = true)

    const val SPLINE_VERTEX_SHADER = """#version 320 es
        layout(location = 0) in vec2 aPosition;
        layout(location = 1) in float aEdgeDist; // -1..1 across strip width
        layout(location = 2) in float aProgress; // 0..1 along stroke
        uniform mat4 uMVPMatrix;
        out float vEdgeDist;
        out float vProgress;
        void main() {
            gl_Position = uMVPMatrix * vec4(aPosition, 0.0, 1.0);
            vEdgeDist = aEdgeDist;
            vProgress = aProgress;
        }
    """

    const val SPLINE_FRAGMENT_SHADER = """#version 320 es
        precision highp float;
        in float vEdgeDist;
        in float vProgress;
        uniform vec4 uColor;
        uniform float uHardness;
        uniform int uStyle; // 0=solid,1=taper,2=dashed,3=arrow,4=neon,5=highlight,6=calligraphy,7=eraser
        out vec4 fragColor;
        void main() {
            float d = abs(vEdgeDist);
            float soft = mix(0.65, 0.05, clamp(uHardness, 0.0, 1.0));
            float alpha = 1.0 - smoothstep(1.0 - soft, 1.0, d);
            if (uStyle == 2) {
                float dash = step(0.45, fract(vProgress * 18.0));
                alpha *= dash;
            }
            vec3 rgb = uColor.rgb;
            if (uStyle == 4) { // Neon core
                float core = 1.0 - smoothstep(0.0, 0.42, d);
                rgb = mix(uColor.rgb, vec3(1.0), core * 0.85);
            }
            float outA = alpha * uColor.a;
            if (outA < 0.004) discard;
            fragColor = vec4(rgb * outA, outA);
        }
    """

    const val TEXT_SDF_VERTEX_SHADER = """#version 320 es
        layout(location = 0) in vec2 aPosition;
        layout(location = 1) in vec2 aTexCoord;
        layout(location = 2) in float aIsColorEmoji;
        uniform mat4 uMVPMatrix;
        out vec2 vTexCoord;
        out float vIsColorEmoji;
        void main() {
            gl_Position = uMVPMatrix * vec4(aPosition, 0.0, 1.0);
            vTexCoord = aTexCoord;
            vIsColorEmoji = aIsColorEmoji;
        }
    """

    const val TEXT_SDF_FRAGMENT_SHADER = """#version 320 es
        precision highp float;
        in vec2 vTexCoord;
        in float vIsColorEmoji;
        uniform sampler2D uSdfAtlas;
        uniform sampler2D uEmojiAtlas;
        uniform vec4 uTextColor;
        uniform int uOutlineEnabled;
        uniform vec4 uOutlineColor;
        uniform float uOutlineWidth;
        uniform int uGlowEnabled;
        uniform vec4 uGlowColor;
        uniform float uGlowSpread;
        out vec4 fragColor;
        void main() {
            if (vIsColorEmoji > 0.5) {
                vec4 em = texture(uEmojiAtlas, vTexCoord);
                if (em.a < 0.01) discard;
                fragColor = vec4(em.rgb * em.a * uTextColor.a, em.a * uTextColor.a);
                return;
            }
            float dist = texture(uSdfAtlas, vTexCoord).a;
            float smoothing = max(fwidth(dist), 0.015);
            float fillAlpha = smoothstep(0.5 - smoothing, 0.5 + smoothing, dist);

            vec4 outCol = vec4(uTextColor.rgb, uTextColor.a * fillAlpha);
            if (uOutlineEnabled == 1) {
                float outlineEdge = clamp(0.5 - uOutlineWidth * 0.025, 0.12, 0.48);
                float outlineA = smoothstep(outlineEdge - smoothing, outlineEdge + smoothing, dist);
                vec3 mixedRgb = mix(uOutlineColor.rgb, uTextColor.rgb, fillAlpha);
                float mixedA = max(fillAlpha * uTextColor.a, outlineA * uOutlineColor.a);
                outCol = vec4(mixedRgb, mixedA);
            }
            if (uGlowEnabled == 1) {
                float glowA = smoothstep(0.5 - clamp(uGlowSpread * 0.018, 0.08, 0.45), 0.5, dist);
                float extraGlow = glowA * (1.0 - outCol.a) * uGlowColor.a;
                outCol.rgb = mix(outCol.rgb, uGlowColor.rgb, extraGlow / max(0.001, outCol.a + extraGlow));
                outCol.a = max(outCol.a, extraGlow);
            }
            if (outCol.a < 0.005) discard;
            fragColor = vec4(outCol.rgb * outCol.a, outCol.a);
        }
    """

    const val BACKGROUND_VERTEX_SHADER = """#version 320 es
        layout(location = 0) in vec2 aPos;
        uniform mat4 uMVPMatrix;
        out vec2 vUv;
        void main() {
            gl_Position = uMVPMatrix * vec4(aPos, 0.0, 1.0);
            vUv = aPos * 0.5 + 0.5;
        }
    """

    const val BACKGROUND_FRAGMENT_SHADER = """#version 320 es
        precision highp float;
        in vec2 vUv;
        uniform int uBgType; // 0=none,1=color,2=gradient,3=pattern,4=texture,5=image
        uniform vec4 uColorA;
        uniform vec4 uColorB;
        uniform int uPatternIndex;
        uniform int uTextureIndex;
        uniform float uBlurLevel;
        uniform sampler2D uBgImageTex;
        out vec4 fragColor;

        float hash(vec2 p) {
            return fract(sin(dot(p, vec2(127.1, 311.7))) * 43758.5453123);
        }

        void main() {
            if (uBgType == 0) {
                // Checkerboard subtle studio transparent indicator
                vec2 cell = floor(vUv * 24.0);
                float ck = mod(cell.x + cell.y, 2.0);
                vec3 c = mix(vec3(0.11, 0.13, 0.17), vec3(0.16, 0.19, 0.24), ck);
                fragColor = vec4(c, 1.0);
                return;
            }
            if (uBgType == 1) {
                fragColor = uColorA;
                return;
            }
            if (uBgType == 2) {
                float t = clamp((vUv.x + vUv.y) * 0.5, 0.0, 1.0);
                fragColor = mix(uColorA, uColorB, t);
                return;
            }
            if (uBgType == 3) {
                vec2 p = vUv * 14.0;
                float pat = 0.0;
                if (uPatternIndex % 4 == 0) { // Dots
                    pat = 1.0 - smoothstep(0.22, 0.28, length(fract(p) - 0.5));
                } else if (uPatternIndex % 4 == 1) { // Chevrons
                    float v = abs(fract(p.x) - 0.5) * 2.0 + p.y;
                    pat = step(0.5, fract(v));
                } else if (uPatternIndex % 4 == 2) { // Grid
                    vec2 f = fract(p);
                    pat = step(0.9, f.x) + step(0.9, f.y);
                } else { // Diagonal stripes
                    pat = step(0.5, fract((p.x + p.y) * 0.7));
                }
                fragColor = mix(uColorA, uColorB, clamp(pat, 0.0, 1.0));
                return;
            }
            if (uBgType == 4) {
                float grain = hash(floor(vUv * 260.0)) * 0.14;
                float fibers = sin(vUv.x * 180.0) * sin(vUv.y * 180.0) * 0.05;
                vec3 base = mix(uColorA.rgb, uColorB.rgb, clamp(vUv.y + fibers, 0.0, 1.0));
                fragColor = vec4(clamp(base + grain - 0.07, 0.0, 1.0), 1.0);
                return;
            }
            // Image with optional multi-tap Gaussian blur
            vec2 uv = vec2(vUv.x, 1.0 - vUv.y);
            if (uBlurLevel <= 0.01) {
                fragColor = texture(uBgImageTex, uv);
            } else {
                float r = uBlurLevel * 0.025;
                vec4 sum = texture(uBgImageTex, uv) * 0.24;
                sum += texture(uBgImageTex, uv + vec2(r, 0.0)) * 0.12;
                sum += texture(uBgImageTex, uv - vec2(r, 0.0)) * 0.12;
                sum += texture(uBgImageTex, uv + vec2(0.0, r)) * 0.12;
                sum += texture(uBgImageTex, uv - vec2(0.0, r)) * 0.12;
                sum += texture(uBgImageTex, uv + vec2(r, r)) * 0.07;
                sum += texture(uBgImageTex, uv + vec2(-r, r)) * 0.07;
                sum += texture(uBgImageTex, uv + vec2(r, -r)) * 0.07;
                sum += texture(uBgImageTex, uv + vec2(-r, -r)) * 0.07;
                fragColor = sum;
            }
        }
    """
}
