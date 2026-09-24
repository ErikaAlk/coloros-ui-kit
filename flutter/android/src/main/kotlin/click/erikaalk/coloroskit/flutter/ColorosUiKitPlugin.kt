package click.erikaalk.coloroskit.flutter

import android.app.Activity
import android.content.Context
import android.view.HapticFeedbackConstants
import android.view.View
import android.widget.FrameLayout
import click.erikaalk.coloroskit.bridge.MaterialState
import click.erikaalk.coloroskit.bridge.SmoothPath
import click.erikaalk.coloroskit.bridge.SystemMaterial
import io.flutter.embedding.engine.plugins.FlutterPlugin
import io.flutter.embedding.engine.plugins.activity.ActivityAware
import io.flutter.embedding.engine.plugins.activity.ActivityPluginBinding
import io.flutter.plugin.common.MethodCall
import io.flutter.plugin.common.MethodChannel
import io.flutter.plugin.common.StandardMessageCodec
import io.flutter.plugin.platform.PlatformView
import io.flutter.plugin.platform.PlatformViewFactory

/**
 * Flutter 侧的系统材质入口：
 * - 平台视图 "coloros_ui_kit/material"：一个挂着系统材质的原生 View（参数 preset、dark），Dart 在它上面叠内容。
 * - 方法通道 "coloros_ui_kit"：查询材质开关，触发 OPLUS 振动。
 * 材质代码来自仓库 android/bridge（与 Compose 库同一份）。
 */
class ColorosUiKitPlugin : FlutterPlugin, ActivityAware, MethodChannel.MethodCallHandler {
    private lateinit var channel: MethodChannel
    private lateinit var context: Context
    private var activity: Activity? = null
    private var stopObserving: (() -> Unit)? = null

    override fun onAttachedToEngine(binding: FlutterPlugin.FlutterPluginBinding) {
        context = binding.applicationContext
        channel = MethodChannel(binding.binaryMessenger, "coloros_ui_kit")
        channel.setMethodCallHandler(this)
        binding.platformViewRegistry.registerViewFactory("coloros_ui_kit/material", MaterialViewFactory())
        stopObserving = MaterialState.observe(context) { channel.invokeMethod("materialStateChanged", state()) }
    }

    override fun onDetachedFromEngine(binding: FlutterPlugin.FlutterPluginBinding) {
        channel.setMethodCallHandler(null)
        stopObserving?.invoke()
    }

    private fun state(): Map<String, Any> = mapOf(
        "viewMaterial" to MaterialState.viewMaterialSupported,
        "blur" to MaterialState.blurEnabled(context),
        "stroke" to MaterialState.strokeEnabled(context),
        "windowBlur" to MaterialState.windowBlurEnabled(context),
        "smoothCorner" to SmoothPath.available,
    )

    override fun onMethodCall(call: MethodCall, result: MethodChannel.Result) {
        when (call.method) {
            "materialState" -> result.success(state())
            "haptic" -> {
                val v = activity?.window?.decorView
                // COUI 用 OPLUS 私有常量（302 等）；非 ColorOS 上返回 false，退回 CLOCK_TICK
                val ok = v?.performHapticFeedback(call.arguments as? Int ?: 302) ?: false
                if (!ok) v?.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                result.success(ok)
            }
            else -> result.notImplemented()
        }
    }

    override fun onAttachedToActivity(binding: ActivityPluginBinding) { activity = binding.activity }
    override fun onDetachedFromActivityForConfigChanges() { activity = null }
    override fun onReattachedToActivityForConfigChanges(binding: ActivityPluginBinding) { activity = binding.activity }
    override fun onDetachedFromActivity() { activity = null }
}

private class MaterialViewFactory : PlatformViewFactory(StandardMessageCodec.INSTANCE) {
    override fun create(context: Context, viewId: Int, args: Any?): PlatformView {
        val p = args as? Map<*, *> ?: emptyMap<String, Any>()
        return MaterialPlatformView(context, p["preset"] as? String ?: "floatingBar", p["dark"] as? Boolean ?: false,
            (p["primary"] as? Number)?.toInt() ?: 0xFF0080FF.toInt(), p["enabled"] as? Boolean ?: true, (p["outset"] as? Number)?.toFloat() ?: 0f)
    }
}

// 平台视图比材质大出 outset（dp）：Flutter 按平台视图矩形裁剪，材质的外阴影要画在这圈余量里，否则会被齐边切成黑框。
private class MaterialPlatformView(context: Context, preset: String, dark: Boolean, primary: Int, enabled: Boolean, outsetDp: Float) : PlatformView {
    private val view = View(context)
    private val root = FrameLayout(context).apply {
        val o = (outsetDp * resources.displayMetrics.density).toInt()
        addView(view, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT).apply { setMargins(o, o, o, o) })
    }

    init {
        view.post {
            val m = when (preset) {
                "accessory" -> SystemMaterial.Presets.accessory(context, dark)
                "primaryButton" -> SystemMaterial.Presets.primaryButton(context, dark, primary, enabled)
                "secondaryButton" -> SystemMaterial.Presets.secondaryButton(context, dark, enabled)
                "transparentButton" -> SystemMaterial.Presets.transparentButton(context, dark, enabled)
                else -> SystemMaterial.Presets.floatingBar(context, dark)
            }
            SystemMaterial.apply(view, m)
        }
    }

    override fun getView(): View = root
    override fun dispose() = SystemMaterial.clear(view)
}
