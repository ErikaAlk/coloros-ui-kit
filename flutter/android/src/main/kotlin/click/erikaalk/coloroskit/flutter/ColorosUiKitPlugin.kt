package click.erikaalk.coloroskit.flutter

import android.app.Activity
import android.content.Context
import android.graphics.BlendMode
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RuntimeShader
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.view.Choreographer
import android.view.HapticFeedbackConstants
import android.view.View
import android.widget.FrameLayout
import click.erikaalk.coloroskit.bridge.BridgeTokens
import click.erikaalk.coloroskit.bridge.MaterialState
import click.erikaalk.coloroskit.bridge.MaterialVendor
import click.erikaalk.coloroskit.bridge.SmoothPath
import click.erikaalk.coloroskit.bridge.SpotlightShader
import click.erikaalk.coloroskit.bridge.SystemMaterial
import kotlin.math.PI
import kotlin.math.abs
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
        stopObserving = MaterialState.observe(context) {
            channel.invokeMethod("materialStateChanged", state())
            // 澎湃在玻璃和经典材质之间切换时上面的状态不变，已有视图要在这里重新应用
            if (MaterialVendor.current == MaterialVendor.HYPER_OS) materialViews.values.forEach { it.applyMaterial.run() }
        }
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
        "chipTabCaustic" to click.erikaalk.coloroskit.bridge.chipTabCausticEnabled(context),
    )

    override fun onMethodCall(call: MethodCall, result: MethodChannel.Result) {
        when (call.method) {
            "materialState" -> result.success(state())
            "chipTabFraction" -> {
                val values = call.arguments as List<*>
                materialViews[(values[0] as Number).toInt()]?.updateChipTabFraction((values[1] as Number).toFloat(), (values[2] as Number).toInt())
                result.success(null)
            }
            "spot" -> {
                val a = call.arguments as List<*>
                materialViews[(a[0] as Number).toInt()]?.spotlight?.pointer((a[1] as Number).toInt(), (a[2] as Number).toFloat(), (a[3] as Number).toFloat())
                result.success(null)
            }
            "haptic" -> {
                val v = activity?.window?.decorView
                // COUI 用 OPLUS 私有常量（302 等）；非 ColorOS 上返回 false。只有 302（单次切换）退回 CLOCK_TICK，
                // 滑块逐格的 305 / 306 不退回，免得拖动时连振
                val type = call.arguments as? Int ?: 302
                val ok = v?.performHapticFeedback(type) ?: false
                if (!ok && type == 302) v?.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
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

/** 活着的材质平台视图，按平台视图 id 索引（只在主线程读写），用于把光斑触点路由过去。 */
private val materialViews = HashMap<Int, MaterialPlatformView>()

private class MaterialViewFactory : PlatformViewFactory(StandardMessageCodec.INSTANCE) {
    override fun create(context: Context, viewId: Int, args: Any?): PlatformView {
        val p = args as? Map<*, *> ?: emptyMap<String, Any>()
        return MaterialPlatformView(context, viewId, p["preset"] as? String ?: "floatingBar", p["dark"] as? Boolean ?: false,
            (p["primary"] as? Number)?.toInt() ?: 0xFF0080FF.toInt(), p["enabled"] as? Boolean ?: true, (p["outset"] as? Number)?.toFloat() ?: 0f,
            p["spot"] as? Map<*, *>, (p["cornerRadius"] as? Number)?.toFloat(), (p["fraction"] as? Number)?.toFloat() ?: 1f, (p["fallbackColor"] as Number).toInt(),
            p["shadow"] as? Boolean ?: true)
    }
}

// 平台视图比材质大出 outset（dp）：Flutter 按平台视图矩形裁剪，材质的外阴影要画在这圈余量里，否则会被齐边切成黑框。
private class MaterialPlatformView(
    private val context: Context, private val id: Int, private val preset: String, private val dark: Boolean, primary: Int, enabled: Boolean, outsetDp: Float, spot: Map<*, *>?,
    cornerRadiusDp: Float?, initialFraction: Float, private var fallbackColor: Int, shadow: Boolean,
) : PlatformView {
    private var chipTabFraction = initialFraction
    private var disposed = false
    fun updateChipTabFraction(fraction: Float, fallbackColor: Int) {
        require(fraction.isFinite())
        chipTabFraction = fraction.coerceIn(0f, 1f)
        this.fallbackColor = fallbackColor
        if (preset == "chipTab" && !SystemMaterial.apply(view, click.erikaalk.coloroskit.bridge.chipTabMaterial(context, dark, chipTabFraction))) {
            SystemMaterial.clear(view)
            view.background = GradientDrawable().apply { setColor(fallbackColor); cornerRadius = Float.MAX_VALUE }
        }
    }
    private val view = MaterialView(context)
    val spotlight = if (spot != null && Build.VERSION.SDK_INT >= 33)
        Spotlight(view, spot, if (preset == "accessory" || preset == "topBarCircle") BridgeTokens.Radius.weightCircle else BridgeTokens.Radius.weightCapsule) else null
    private val root = FrameLayout(context).apply {
        val o = (outsetDp * resources.displayMetrics.density).toInt()
        addView(view, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT).apply { setMargins(o, o, o, o) })
    }

    /** 按预设应用材质，不可用时画降级底色。 */
    val applyMaterial = Runnable {
        if (disposed) return@Runnable // 释放前投递的任务可能仍在窗口队列里
        val m = when (preset) {
            "chipTab" -> click.erikaalk.coloroskit.bridge.chipTabMaterial(context, dark, chipTabFraction)
            "accessory" -> SystemMaterial.Presets.accessory(context, dark)
            "primaryButton" -> SystemMaterial.Presets.primaryButton(context, dark, primary, enabled)
            "secondaryButton" -> SystemMaterial.Presets.secondaryButton(context, dark, enabled)
            "transparentButton" -> SystemMaterial.Presets.transparentButton(context, dark, enabled)
            "topBarCircle" -> SystemMaterial.Presets.topBarButton(context, dark, circle = true, shadow = shadow)
            "topBarCapsule" -> SystemMaterial.Presets.topBarButton(context, dark, circle = false, shadow = shadow)
            "fab" -> SystemMaterial.Presets.fab(context, dark, primary, enabled)
            "fabLabel" -> SystemMaterial.Presets.fab(context, dark, primary, enabled, label = true)
            else -> SystemMaterial.Presets.floatingBar(context, dark)
        }
        // 固定圆角时用正圆弧（权重 2.0），与 Flutter 的 RoundedRectangleBorder 一致；胶囊的强平滑会让多行输入框看起来仍像胶囊
        val radius = cornerRadiusDp?.times(context.resources.displayMetrics.density)
        if (!SystemMaterial.apply(view, if (radius == null) m else m.copy(cornerRadiusPx = radius, cornerWeight = BridgeTokens.Radius.weightCircle))) {
            SystemMaterial.clear(view)
            view.background = GradientDrawable().apply {
                setColor(fallbackColor)
                cornerRadius = radius ?: Float.MAX_VALUE
            }
        }
    }

    private val resized = View.OnLayoutChangeListener { v, l, t, r, b, ol, ot, or, ob ->
        if (r - l != or - ol || b - t != ob - ot) v.post(applyMaterial)
    }

    init {
        materialViews[id] = this
        view.spotlight = spotlight
        view.post(applyMaterial)
        // 澎湃的玻璃边界按像素给，尺寸变化后要重新应用
        if (MaterialVendor.current == MaterialVendor.HYPER_OS) view.addOnLayoutChangeListener(resized)
    }

    override fun getView(): View = root
    override fun dispose() {
        materialViews.remove(id)
        spotlight?.stop()
        view.removeOnLayoutChangeListener(resized)
        disposed = true
        SystemMaterial.clear(view)
    }
}

/**
 * 挂材质的 View，光斑画在它自己的内容里（材质是背景效果，内容在其上，和 COUI 一样同处一个渲染节点）。
 * 光斑放在兄弟 View 或 Flutter 图层里都不行：前者非 SRC_OVER 的混合整个丢失，后者只剩一层白。
 * 也不能给父容器开硬件层：材质在离屏层里采样不到背后内容，会退化成实色。
 */
private class MaterialView(context: Context) : View(context) {
    var spotlight: Spotlight? = null

    override fun onDraw(canvas: Canvas) {
        spotlight?.draw(canvas, width, height)
    }
}

/** COUI 弹簧（bounce, response），逐帧积分；改目标不重启、保留速度。 */
private class SpringValue(var value: Float) {
    private var target = value
    private var v = 0f
    private var bounce = 0f
    private var response = 0.3f

    fun to(t: Float, spring: FloatArray, fromRest: Boolean = false) {
        target = t; bounce = spring[0]; response = spring[1]
        if (fromRest) v = 0f
    }

    fun snap(x: Float) { value = x; target = x; v = 0f }

    fun step(dt: Float): Boolean {
        if (value == target && v == 0f) return false
        val w = (2 * PI / (if (response == 0f) 1f else response)).toFloat()
        val z = 1 - bounce
        var t = dt
        while (t > 0f) {
            val h = minOf(t, 1 / 480f)
            v += (-w * w * (value - target) - 2 * z * w * v) * h
            value += v * h
            t -= h
        }
        if (abs(value - target) < 1e-3f && abs(v) < 1e-2f) { value = target; v = 0f }
        return true
    }
}

/**
 * 原生光斑（COUISpotLightEffect），由 [host] 在 onDraw 里调用 [draw]。
 * 参数由 Dart 按 token 传入（px），弹簧在这里逐帧跑，Dart 只转发触点。
 */
private class Spotlight(private val host: View, spec: Map<*, *>, private val cornerWeight: Float) {
    private fun num(spec: Map<*, *>, k: String) = (spec[k] as Number).toFloat()
    private fun spring(spec: Map<*, *>, k: String) = (spec[k] as List<*>).map { (it as Number).toFloat() }.toFloatArray()

    private val intensity = num(spec, "intensity")
    private val radiusStart = num(spec, "radiusStart")
    private val radiusEnd = num(spec, "radiusEnd")
    private val lightHeight = num(spec, "lightHeight")
    private val ambient = num(spec, "ambient")
    private val diffuse = num(spec, "diffuse")
    private val glowSpring = spring(spec, "glow")
    private val extinguishSpring = spring(spec, "extinguish")
    private val followSpring = spring(spec, "follow")

    private val shader = RuntimeShader(SpotlightShader.AGSL)
    private val paint = Paint().apply {
        shader = this@Spotlight.shader
        blendMode = when (val blend = spec["blend"] as String) {
            "overlay" -> BlendMode.OVERLAY
            "plus" -> BlendMode.PLUS
            "srcOver" -> BlendMode.SRC_OVER
            else -> error("不支持的光斑混合模式：$blend")
        }
    }
    private val glow = SpringValue(0f)
    private val fade = SpringValue(0f)
    private val x = SpringValue(0f)
    private val y = SpringValue(0f)
    private var releasing = false
    private var clip: Path? = null
    private var clipW = 0
    private var clipH = 0
    private var lastNanos = 0L
    private var running = false
    private val frame = Choreographer.FrameCallback { tick(it) }

    /** [type]：0 按下、1 移动、2 抬起、3 清除；坐标为相对材质左上角的 dp。 */
    fun pointer(type: Int, xDp: Float, yDp: Float) {
        val d = host.resources.displayMetrics.density
        when (type) {
            3 -> {
                stop()
                glow.snap(0f)
                fade.snap(0f)
                host.invalidate()
                return
            }
            0 -> { releasing = false; x.snap(xDp * d); y.snap(yDp * d); glow.snap(0f); glow.to(1f, glowSpring) }
            1 -> { x.to(xDp * d, followSpring); y.to(yDp * d, followSpring) }
            else -> { releasing = true; fade.snap(glow.value); fade.to(0f, extinguishSpring, fromRest = true) }
        }
        if (!running) {
            running = true
            lastNanos = 0L
            Choreographer.getInstance().postFrameCallback(frame)
        }
    }

    fun stop() {
        Choreographer.getInstance().removeFrameCallback(frame)
        running = false
    }

    private fun tick(now: Long) {
        val dt = if (lastNanos == 0L) 0f else (now - lastNanos) / 1e9f
        lastNanos = now
        var moving = false
        for (s in arrayOf(glow, fade, x, y)) if (s.step(dt)) moving = true
        host.invalidate()
        if (moving) Choreographer.getInstance().postFrameCallback(frame) else running = false
    }

    fun draw(canvas: Canvas, w: Int, h: Int) {
        val (i, r) = if (releasing) intensity * fade.value to radiusEnd + (1 - fade.value) * 2 * radiusEnd
        else intensity * glow.value to radiusStart + (radiusEnd - radiusStart) * glow.value
        if (i <= 0.001f || w == 0 || h == 0) return
        if (clip == null || w != clipW || h != clipH) {
            val cr = minOf(w, h) / 2f
            clip = SmoothPath.roundRect(w.toFloat(), h.toFloat(), cr, cornerWeight)
                ?: Path().apply { addRoundRect(0f, 0f, w.toFloat(), h.toFloat(), cr, cr, Path.Direction.CW) }
            clipW = w; clipH = h
        }
        shader.setFloatUniform("uLight", x.value, y.value)
        shader.setFloatUniform("uHeight", lightHeight)
        shader.setFloatUniform("uRadius", r)
        shader.setFloatUniform("uIntensity", i)
        shader.setFloatUniform("uAmbient", ambient)
        shader.setFloatUniform("uDiffuse", diffuse)
        canvas.save()
        canvas.clipPath(clip!!)
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), paint)
        canvas.restore()
    }
}
