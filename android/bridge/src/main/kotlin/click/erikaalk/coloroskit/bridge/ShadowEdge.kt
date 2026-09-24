package click.erikaalk.coloroskit.bridge

import android.annotation.TargetApi
import android.graphics.RuntimeShader
import android.os.Build
import kotlin.math.max

/**
 * COUI 软件边缘光 + 内发光（COUIShadowEdgeDrawable 的算法，按 spec 02 §5.3 的描述重写）。
 * Flutter 的 shaders/shadow_edge.frag 是同一算法的 GLSL 版；这里的长度全部用物理 px（uDpr 传 1）。
 * 输出预乘白色，SRC_OVER 画在材质背景之上。
 */
object ShadowEdge {
    const val AGSL = """
uniform float2 uSize;
uniform float4 uRadius;
uniform float uWeight;
uniform float uDpr;
uniform float4 uBand;
uniform float2 uEdgeAlpha;
uniform float4 uEdgeFade;
uniform float uAngle;
uniform float2 uEdgeCurve;
uniform float2 uGlowAlpha;
uniform float uGlowWidth;
uniform float2 uGlowOffset;
uniform float2 uGlowScale;
uniform float2 uGlowCurve;

float cornerFor(float2 p) {
    float2 row = p.y >= 0.0 ? uRadius.xy : uRadius.wz;
    return p.x >= 0.0 ? row.y : row.x;
}

float sdLpBox(float2 p, float2 b, float r, float n) {
    float2 q = abs(p) - b + r;
    if (q.x > 0.0 && q.y > 0.0) {
        float m = max(q.x, q.y);
        float2 u = max(q / m, float2(1e-6));
        float e = max(n, 2.0);
        return m * pow(pow(u.x, e) + pow(u.y, e), 1.0 / e) - r;
    }
    return max(q.x, q.y) - r;
}

float sdEasedCapsule(float2 p, float2 b) {
    if (b.x < b.y) { p = p.yx; b = b.yx; }
    float r = b.y;
    float px1 = 1.0 / uDpr;
    float2 q = sqrt(p * p + px1 * px1);
    float s = q.x - max(b.x - r, 0.0);
    float k = r / 80.0;
    float soft = 0.5 * (s + sqrt(s * s + 26.6 * k * 26.6 * k));
    float w = (1.0 - smoothstep(0.0, max(70.0 * k, 1e-3), abs(s))) * smoothstep(r - max(60.0 * k, 1e-3), r, q.y);
    float x = mix(max(s, 0.0), soft, clamp(w, 0.0, 1.0));
    return length(float2(x, q.y)) - r;
}

float sdShape(float2 p, float2 b, float r, float wt) {
    if (wt >= 2.0) return sdLpBox(p, b, r, wt);
    float cap = sdEasedCapsule(p, b);
    if (wt <= 1.005) return cap;
    return mix(sdLpBox(p, b, r, 2.0), cap, 1.0 - smoothstep(1.0, 2.0, wt));
}

float falloff(float full, float zero, float x) {
    return 1.0 - smoothstep(full, max(zero, full + 1e-4), x);
}

float shapeCurve(float v, float2 c) {
    return c.y > 0.001 ? mix(v, pow(max(v, 0.0), c.x), c.y) : v;
}

float dither(float v, float2 devicePx) {
    float e = (fract(sin(dot(devicePx * 0.013, float2(12.9898, 78.233))) * 43758.5453) - 0.5) * 0.01;
    float lift = e >= 0.0 ? sqrt(max(v, 0.0)) - v : v - v * v;
    return clamp(v + 2.0 * e * lift, 0.0, 1.0);
}

half4 main(float2 frag) {
    float2 h = uSize * 0.5;
    float2 p = float2(frag.x - h.x, h.y - frag.y);
    float px1 = 1.0 / uDpr;
    float d = sdShape(p, h, cornerFor(p), uWeight);
    float cover = 1.0 - smoothstep(-px1, px1, d);
    if (cover < 0.001) return half4(0.0);

    float2 gp = p - uGlowOffset;
    float2 gb = h * uGlowScale;
    float gr = min(min(gb.x, gb.y), max(1.2 * uGlowWidth, cornerFor(gp)));
    float g = smoothstep(-max(uGlowWidth, 1e-4), 0.0, sdShape(gp, gb, gr, uWeight));
    float glow = dither(mix(uGlowAlpha.y, uGlowAlpha.x, shapeCurve(g, uGlowCurve)), frag * uDpr);

    float halfPerim = uSize.x + uSize.y;
    float perim = 2.0 * halfPerim;
    float s0 = fract(uAngle + 0.5 + h.x / (2.0 * halfPerim)) * perim;
    float2 hit = p * min(h.x / max(abs(p.x), 1e-4), h.y / max(abs(p.y), 1e-4));
    float l1 = (h.x - hit.x) + (h.y - hit.y);
    float s = (h.x * hit.y - h.y * hit.x >= 0.0) ? l1 : perim - l1;
    float dn = abs(s - s0);
    dn = min(dn, perim - dn);
    float nearA = uEdgeAlpha.x * falloff(uEdgeFade.x * halfPerim, uEdgeFade.y * halfPerim, dn)
        * shapeCurve(smoothstep(-uBand.y, -uBand.x, d), uEdgeCurve);
    float farA = uEdgeAlpha.y * falloff(uEdgeFade.z * halfPerim, uEdgeFade.w * halfPerim, halfPerim - dn)
        * shapeCurve(smoothstep(-uBand.w, -uBand.z, d), uEdgeCurve);
    float edge = clamp(nearA + farA, 0.0, 1.0);
    float a = (edge + glow * (1.0 - edge)) * cover;
    return half4(a);
}
"""

    /** 着色器样式常量（token material.shadowEdge 的一组 edge + glow）。 */
    class Style internal constructor(
        val refW: Float, val refH: Float, val nearSolid: Float, val nearFade: Float, val farSolid: Float, val farFade: Float,
        val alphaNear: Float, val alphaFar: Float, val nearFull: Float, val nearTail: Float, val farFull: Float, val farTail: Float,
        val gRefW: Float, val gRefH: Float, val gAlpha: Float, val gOffsetY: Float, val gScaleX: Float, val gScaleY: Float,
        val gFadeIn: Float, val gCurveMix: Float,
    )


    /** 对话框：EDGE_2 + SHADOW_0。 */
    val DIALOG = BridgeTokens.Material.ShadowEdge.Edge2.let { e -> BridgeTokens.Material.ShadowEdge.Glow0.let { g ->
        Style(e.refW, e.refH, e.nearSolid, e.nearFade, e.farSolid, e.farFade, e.alphaNear, e.alphaFar, e.nearFull, e.nearTail, e.farFull, e.farTail,
            g.refW, g.refH, g.alpha, g.offsetY, g.scaleX, g.scaleY, g.fadeIn, g.curveMix)
    } }

    /** 面板、弹出列表：EDGE_2 + SHADOW_2。 */
    val WINDOW = BridgeTokens.Material.ShadowEdge.Edge2.let { e -> BridgeTokens.Material.ShadowEdge.Glow2.let { g ->
        Style(e.refW, e.refH, e.nearSolid, e.nearFade, e.farSolid, e.farFade, e.alphaNear, e.alphaFar, e.nearFull, e.nearTail, e.farFull, e.farTail,
            g.refW, g.refH, g.alpha, g.offsetY, g.scaleX, g.scaleY, g.fadeIn, g.curveMix)
    } }

    /** 胶囊：EDGE_0 + SHADOW_0（weight 1）。 */
    val CAPSULE = BridgeTokens.Material.ShadowEdge.Edge0.let { e -> BridgeTokens.Material.ShadowEdge.Glow0.let { g ->
        Style(e.refW, e.refH, e.nearSolid, e.nearFade, e.farSolid, e.farFade, e.alphaNear, e.alphaFar, e.nearFull, e.nearTail, e.farFull, e.farTail,
            g.refW, g.refH, g.alpha, g.offsetY, g.scaleX, g.scaleY, g.fadeIn, g.curveMix)
    } }

    /** 圆：EDGE_1 + SHADOW_1（weight 2）。 */
    val CIRCLE = BridgeTokens.Material.ShadowEdge.Edge1.let { e -> BridgeTokens.Material.ShadowEdge.Glow1.let { g ->
        Style(e.refW, e.refH, e.nearSolid, e.nearFade, e.farSolid, e.farFade, e.alphaNear, e.alphaFar, e.nearFull, e.nearTail, e.farFull, e.farTail,
            g.refW, g.refH, g.alpha, g.offsetY, g.scaleX, g.scaleY, g.fadeIn, g.curveMix)
    } }

    /** 一组描边参数（edgeAlpha, edgeWidth dp, shadowFadeIn, shadowFadeScale），取自 token softStroke / windowEdge。 */
    class Stroke(val alpha: Float, val widthDp: Float, val fadeIn: Float, val fadeScale: Float) {
        companion object {
            fun of(alpha: BThemed<Float>, width: BThemed<Float>, fadeIn: BThemed<Float>, fadeScale: BThemed<Float>, dark: Boolean) =
                Stroke(alpha.of(dark), width.of(dark), fadeIn.of(dark), fadeScale.of(dark))
        }
    }

    /** 按钮在软件材质模式（窗口内）下的边缘光：主 CONTENT_4、次 CONTENT_5、透明 CONTENT_6（COUIButton.initShadowEdgeParamsWithoutBlur）。 */
    fun buttonStroke(type: Int, enabled: Boolean, dark: Boolean): Stroke =
        when (type) {
            0 -> if (enabled) BridgeTokens.Material.SoftStroke.Content4.let { Stroke.of(it.edgeAlpha, it.edgeWidth, it.fadeIn, it.fadeScale, dark) }
                 else BridgeTokens.Material.SoftStroke.Content4Disabled.let { Stroke.of(it.edgeAlpha, it.edgeWidth, it.fadeIn, it.fadeScale, dark) }
            1 -> if (enabled) BridgeTokens.Material.SoftStroke.Content5.let { Stroke.of(it.edgeAlpha, it.edgeWidth, it.fadeIn, it.fadeScale, dark) }
                 else BridgeTokens.Material.SoftStroke.Content5Disabled.let { Stroke.of(it.edgeAlpha, it.edgeWidth, it.fadeIn, it.fadeScale, dark) }
            else -> if (enabled) BridgeTokens.Material.SoftStroke.Content6.let { Stroke.of(it.edgeAlpha, it.edgeWidth, it.fadeIn, it.fadeScale, dark) }
                    else BridgeTokens.Material.SoftStroke.Content6Disabled.let { Stroke.of(it.edgeAlpha, it.edgeWidth, it.fadeIn, it.fadeScale, dark) }
        }

    fun dialogStroke(dark: Boolean) = BridgeTokens.Material.WindowEdge.Dialog.let { Stroke.of(it.edgeAlpha, it.edgeWidth, it.fadeIn, it.fadeScale, dark) }
    fun panelStroke(dark: Boolean) = BridgeTokens.Material.WindowEdge.Panel.let { Stroke.of(it.edgeAlpha, it.edgeWidth, it.fadeIn, it.fadeScale, dark) }
    fun popupStroke(dark: Boolean) = BridgeTokens.Material.WindowEdge.Popup.let { Stroke.of(it.edgeAlpha, it.edgeWidth, it.fadeIn, it.fadeScale, dark) }

    /**
     * 按尺寸算好 uniform 并写进 [shader]。长度单位 px；[radii] 依次为左上、右上、右下、左下。
     * 映射规则见 spec 02 §5.3（设计单位 0.34dp，高光带每段至少 2px）。
     */
    @TargetApi(33)
    fun apply(shader: RuntimeShader, w: Float, h: Float, density: Float, radii: FloatArray, weight: Float, style: Style, stroke: Stroke) {
        val e = style
        val unit = max(1f, density) * 0.34f
        val wu = max(1f, w) / unit
        val hu = max(1f, h) / unit
        fun fade(full: Float, tail: Float): FloatArray {
            val refPerim = 2 * (e.refW + e.refH)
            val perim = 2 * (wu + hu)
            val total = full + tail
            val len = total * refPerim
            if (len > e.refW) {
                val t = tail * refPerim
                val f = (len - e.refW + wu - t) / perim
                return floatArrayOf(f, f + t / perim)
            }
            if (total <= 0f) return floatArrayOf(full, full + tail)
            val k = (wu - (e.refW - len)) / perim
            return floatArrayOf(full * k / total, (full + tail) * k / total)
        }
        val ref = max(e.nearSolid + e.nearFade, e.farSolid + e.farFade)
        val k = if (stroke.widthDp > 0f) stroke.widthDp * density / ref else 1f
        val nearS = max(e.nearSolid * k, 2f)
        val farS = max(e.farSolid * k, 2f)
        val nf = fade(e.nearFull, e.nearTail)
        val ff = fade(e.farFull, e.farTail)
        shader.setFloatUniform("uSize", w, h)
        shader.setFloatUniform("uRadius", radii[0], radii[1], radii[2], radii[3])
        shader.setFloatUniform("uWeight", weight)
        shader.setFloatUniform("uDpr", 1f)
        shader.setFloatUniform("uBand", nearS, nearS + max(e.nearFade * k, 2f), farS, farS + max(e.farFade * k, 2f))
        shader.setFloatUniform("uEdgeAlpha", e.alphaNear * stroke.alpha, e.alphaFar * stroke.alpha)
        shader.setFloatUniform("uEdgeFade", nf[0], nf[1], ff[0], ff[1])
        shader.setFloatUniform("uAngle", 0f)
        shader.setFloatUniform("uEdgeCurve", 4f, 0.8f)
        shader.setFloatUniform("uGlowAlpha", e.gAlpha * stroke.fadeIn, 0f)
        shader.setFloatUniform("uGlowWidth", e.gFadeIn * stroke.fadeScale * unit)
        shader.setFloatUniform("uGlowOffset", 0f, e.gOffsetY * unit)
        shader.setFloatUniform("uGlowScale", (e.gScaleX - 1) * e.gRefW / wu + 1, (e.gScaleY - 1) * e.gRefH / hu + 1)
        shader.setFloatUniform("uGlowCurve", 4f, e.gCurveMix)
    }

    /** RuntimeShader 需要 Android 13。 */
    val supported: Boolean get() = Build.VERSION.SDK_INT >= 33
}
