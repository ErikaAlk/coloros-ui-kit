package click.erikaalk.coloroskit.bridge

import android.animation.ArgbEvaluator
import android.content.Context

/** COUIChipTab 两态的模糊与描边插值，使用已有系统材质接口。 */
fun chipTabMaterial(context: Context, dark: Boolean, fraction: Float): ViewMaterial {
    require(fraction.isFinite())
    val t = BridgeTokens.Material.ChipTab
    val a = fraction.coerceIn(0f, 1f)
    fun color(start: BThemed<Int>, end: BThemed<Int>) = ArgbEvaluator().evaluate(a, start.of(dark), end.of(dark)) as Int
    val s = BridgeTokens.Material.ChipTab.Stroke
    return ViewMaterial(
        blur = BlurSpec(t.radius, color(t.c1, t.selectedC1), t.m1.of(dark), color(t.c2, t.selectedC2), t.m2.of(dark)),
        stroke = StrokeSpec(1, s.edgeAlpha.of(dark) * a, s.edgeWidth.of(dark) * context.resources.displayMetrics.density * a,
            s.fadeIn.of(dark) * a, s.fadeOut.of(dark) * a, s.fadeScale.of(dark) * a),
        cornerWeight = BridgeTokens.Radius.weightCapsule, caustic = null, shadow = null,
    )
}
