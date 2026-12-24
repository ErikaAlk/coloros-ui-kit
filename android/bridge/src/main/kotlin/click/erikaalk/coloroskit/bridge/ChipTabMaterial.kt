package click.erikaalk.coloroskit.bridge

import android.animation.ArgbEvaluator
import android.content.Context
import android.graphics.Color
import android.net.Uri
import android.util.Log
import java.util.WeakHashMap

private val featureStates = WeakHashMap<Context, Boolean>()
private val featureUri = Uri.parse("content://com.oplus.customize.coreapp.configmanager.configprovider.AppFeatureProvider/app_feature")

/** COUI 的纹理功能标记来自 AppFeatureProvider；读取被拒绝时保留普通选中阴影。 */
@Synchronized
fun chipTabCausticEnabled(context: Context): Boolean {
    if (!MaterialState.atLeast(40, 12) || !MaterialState.strokeEnabled(context)) return false
    val app = context.applicationContext
    return featureStates.getOrPut(app) {
        try {
            app.contentResolver.query(featureUri, arrayOf("parameters"), "featurename=?",
                arrayOf("com.oplus.appcompat.texture_effect.Enable"), null)?.use { cursor ->
                val column = cursor.getColumnIndexOrThrow("parameters")
                while (cursor.moveToNext()) {
                    val value = cursor.getString(column)?.split(';')?.firstOrNull { it.substringBefore(':') == "boolean" }
                    if (value != null) return@use value.substringAfter(':').equals("true", ignoreCase = true)
                }
                false
            } ?: false
        } catch (denied: SecurityException) {
            Log.w("CoChipTab", "无法读取系统纹理功能标记", denied)
            false
        }
    }
}

/** COUIChipTab 两态的模糊与描边插值，使用已有系统材质接口。小米 / 红米机型在两档玻璃之间过渡。 */
fun chipTabMaterial(context: Context, dark: Boolean, fraction: Float): ViewMaterial {
    require(fraction.isFinite())
    val t = BridgeTokens.Material.ChipTab
    val a = fraction.coerceIn(0f, 1f)
    fun color(start: BThemed<Int>, end: BThemed<Int>) = ArgbEvaluator().evaluate(a, start.of(dark), end.of(dark)) as Int
    val s = BridgeTokens.Material.ChipTab.Stroke
    val density = context.resources.displayMetrics.density
    val caustic = chipTabCausticEnabled(context)
    val shadow = if (caustic) BridgeTokens.Shadow.CausticUpper.let {
        ShadowSpec(it.elevation * density * a, it.alpha, it.lightY * density, it.lightZ * density, it.lightR * density)
    } else BridgeTokens.Material.ChipTab.Shadow.let {
        ShadowSpec(it.elevation * density * a, it.alpha, it.lightY * density, it.lightZ * density, it.lightR * density)
    }
    val causticColor = BridgeTokens.Caustic.color3.of(dark)
    return ViewMaterial(
        blur = BlurSpec(t.radius, color(t.c1, t.selectedC1), t.m1.of(dark), color(t.c2, t.selectedC2), t.m2.of(dark)),
        stroke = StrokeSpec(1, s.edgeAlpha.of(dark) * a, s.edgeWidth.of(dark) * context.resources.displayMetrics.density * a,
            s.fadeIn.of(dark) * a, s.fadeOut.of(dark) * a, s.fadeScale.of(dark) * a),
        cornerWeight = BridgeTokens.Radius.weightCapsule,
        caustic = CausticSpec(Color.argb(if (caustic) (Color.alpha(causticColor) * a).toInt() else 0,
            Color.red(causticColor), Color.green(causticColor), Color.blue(causticColor)),
            (BridgeTokens.Caustic.Level1.bottom * density).toInt(), BridgeTokens.Caustic.Level1.sdf * density),
        shadow = shadow,
        hyper = if (MaterialVendor.current == MaterialVendor.HYPER_OS) HyperMaterial.Specs.chipTab(context, dark, a) else null,
    )
}
