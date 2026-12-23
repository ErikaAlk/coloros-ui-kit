package click.erikaalk.coloroskit.bridge

import android.content.Context
import android.graphics.Color
import android.graphics.Outline
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.provider.Settings
import android.util.Log
import android.view.View
import android.view.ViewOutlineProvider
import click.erikaalk.coloroskit.bridge.BridgeTokens.Material.Hyper as T
import java.lang.reflect.Method

/** 经典材质：模糊后依次叠混色层。[layers] 为（颜色，系统混色编号）。 */
data class HyperClassicSpec(val radiusPx: Int, val layers: List<Pair<Int, Int>>)

/** 外阴影（View.setMiShadow）。 */
data class HyperShadowSpec(val color: Int, val offsetYPx: Float, val radiusPx: Float, val dispersion: Float)

/**
 * 一个控件的澎湃材质。[glass] 是 View.setMiGlass 的 42 项参数，其中的像素值以 token 的 refDensity 为准，应用时换算；
 * 系统没有玻璃或用户选了经典材质时用 [classic]。
 */
class HyperSpec(val glass: FloatArray, val classic: HyperClassicSpec, val shadow: HyperShadowSpec? = null) {
    init {
        require(glass.size == GLASS_SIZE) { "setMiGlass 只接受 $GLASS_SIZE 项，收到 ${glass.size}" }
    }

    companion object {
        const val GLASS_SIZE = 42
    }
}

/**
 * 反射调用澎湃系统加在 View 上的材质接口（未公开，spec 14）：HyperOS 4 用玻璃，没有玻璃接口或用户选了经典材质时用模糊加混色。
 * 只在小米 / 红米机型上由 [SystemMaterial] 调用。系统开关关闭时接口照样返回成功却不渲染，所以开关要由 [enabled] 先判断。
 */
internal object HyperMaterial {
    private const val TAG = "CoHyperMaterial"

    // 42 项里用到的下标（spec 14 §3）
    private const val TINT_R = 11
    private const val TINT_G = 12
    private const val TINT_B = 13
    private const val TINT_AMOUNT = 14
    private const val ALPHA = 18
    private const val EDGE = 19
    private const val THICKNESS = 21
    private const val REFLECT_OFFSET = 22
    private const val UNSHADE = 36

    private const val ENHANCE_MASK = 12288
    private const val ENHANCE_GLASS = 8192
    private const val ENHANCE_CLASSIC = 4096
    private const val BLUR_TYPE_GRADIENT = 2

    private const val BLUR_ENABLE = "background_blur_enable"
    private const val MATERIAL_STYLE = "material_style"
    private const val STYLE_OFF = -1
    private const val STYLE_CLASSIC = 0

    private val I = Integer.TYPE
    private val F = java.lang.Float.TYPE
    private val Z = java.lang.Boolean.TYPE

    // ---------- 接口 ----------

    private val backgroundMode by lazy { find("setMiBackgroundBlurMode", I) }
    private val viewMode by lazy { find("setMiViewBlurMode", I) }
    private val blurRadius by lazy { find("setMiBackgroundBlurRadius", I) }
    private val clearBlend by lazy { find("clearMiBackgroundBlendColor") }
    private val addBlend by lazy { find("addMiBackgroundBlendColor", I, I) }
    private val materialType by lazy { find("setMiViewMaterialType", I) }
    private val glassSize by lazy { find("setMiGlassSdfMaxSize", F, F) }
    private val glassBlur by lazy { find("setMiGlassBlurRadius", I, I) }
    private val glassParams by lazy { find("setMiGlass", FloatArray::class.java) }
    private val enhance by lazy { find("setMiBackgroundBlurEnhanceFlag", I, I) }
    private val blurType by lazy { find("setMiBackgroundBlurType", I) }
    private val gradient by lazy { find("setBackgroundGradientBlurParams", FloatArray::class.java, I) }
    private val shadow by lazy { find("setMiShadow", I, F, F, F, F) }
    private val passWindow by lazy { find("setPassWindowBlurEnabled", Z) }
    private val passWindowState by lazy { find("getPassWindowBlurEnabled") }
    private val passWindowAllowed by lazy { find("isPassWindowBlurWhitelisted", String::class.java) }

    /** 有模糊与混色接口，经典材质可用。 */
    val classicSupported: Boolean by lazy { listOf(backgroundMode, viewMode, blurRadius, clearBlend, addBlend).all { it != null } }

    /** 有玻璃接口（HyperOS 4）。 */
    val glassSupported: Boolean by lazy { classicSupported && listOf(materialType, glassSize, glassBlur, glassParams).all { it != null } }

    // ---------- 开关 ----------

    val settingUris get() = listOf(Settings.Secure.getUriFor(BLUR_ENABLE), Settings.Secure.getUriFor(MATERIAL_STYLE))

    /** 用户没有关掉高级材质。系统没有写过开关时按开启处理；读取被拒绝时无法确认会不会渲染，按关闭处理，免得控件变成透明。 */
    fun enabled(ctx: Context): Boolean = classicSupported && property("persist.sys.background_blur_supported") != "false" && try {
        secure(ctx, BLUR_ENABLE) != 0 && secure(ctx, MATERIAL_STYLE) != STYLE_OFF
    } catch (denied: SecurityException) {
        Log.w(TAG, "系统不允许读取材质开关", denied)
        false
    }

    /** 用玻璃还是经典材质。只在 [enabled] 为 true 时有意义。 */
    fun glassEnabled(ctx: Context): Boolean = glassSupported && property("persist.sys.bionic_material_supported") != "false" &&
        secure(ctx, MATERIAL_STYLE) != STYLE_CLASSIC

    /** 系统是否允许本应用模糊其他窗口的内容（按包名的名单）。系统没有查询接口时先放行，由 [windowBlur] 回读实际状态决定。 */
    fun windowAllowed(ctx: Context): Boolean = windowAllowedFor.getOrPut(ctx.packageName) {
        passWindow != null && passWindowState != null && (passWindowAllowed == null || invoke(View(ctx), passWindowAllowed, ctx.packageName) == true)
    }

    private val windowAllowedFor = java.util.concurrent.ConcurrentHashMap<String, Boolean>()

    private fun secure(ctx: Context, key: String): Int? = try {
        Settings.Secure.getInt(ctx.contentResolver, key)
    } catch (_: Settings.SettingNotFoundException) {
        null
    }

    private val propertyGet by lazy {
        try {
            Class.forName("android.os.SystemProperties").getMethod("get", String::class.java)
        } catch (missing: ReflectiveOperationException) {
            Log.w(TAG, "没有 SystemProperties.get", missing)
            null
        }
    }
    private val properties = java.util.concurrent.ConcurrentHashMap<String, String>()

    /** 机型能力属性，运行中不变，只读一次。读不到时为空字符串。 */
    private fun property(key: String): String = properties.getOrPut(key) {
        try {
            propertyGet?.invoke(null, key) as? String ?: ""
        } catch (denied: ReflectiveOperationException) {
            Log.w(TAG, "读不到系统属性 $key", denied)
            ""
        }
    }

    // ---------- 参数 ----------

    object Specs {
        private fun density(ctx: Context) = ctx.resources.displayMetrics.density

        private fun shadow(ctx: Context, offsetY: Float, radius: Float, fraction: Float): HyperShadowSpec {
            val k = density(ctx) / T.refDensity
            val alpha = (Color.alpha(T.Shadow.color) * fraction).toInt()
            return HyperShadowSpec((T.Shadow.color and 0xFFFFFF) or (alpha shl 24), offsetY * k, radius * k, T.Shadow.dispersion)
        }

        fun barShadow(ctx: Context) = shadow(ctx, T.Shadow.barOffsetY, T.Shadow.barRadius, 1f)

        fun buttonShadow(ctx: Context, fraction: Float) = shadow(ctx, T.Shadow.buttonOffsetY, T.Shadow.buttonRadius, fraction)

        private fun classicBar(ctx: Context, dark: Boolean, fraction: Float = 1f) = T.ClassicBar.let {
            HyperClassicSpec((it.radius * density(ctx)).toInt(), listOf(
                fade(it.c1.of(dark), fraction) to it.m1.of(dark), fade(it.c2.of(dark), fraction) to it.m2.of(dark), fade(it.c3.of(dark), fraction) to it.m3.of(dark),
            ))
        }

        private fun fade(color: Int, fraction: Float) = (color and 0xFFFFFF) or ((Color.alpha(color) * fraction).toInt() shl 24)

        /** 悬浮栏、圆钮、次按钮。 */
        fun regular(ctx: Context, dark: Boolean, shadow: HyperShadowSpec? = null) = HyperSpec(T.glassRegular.of(dark), classicBar(ctx, dark), shadow)

        /** 透明按钮：更通透的一档。 */
        fun thin(ctx: Context, dark: Boolean) = HyperSpec(T.glassThin.of(dark), classicBar(ctx, dark, 0.5f))

        /** 未选中到选中：从通透档过渡到标准档。 */
        fun chipTab(ctx: Context, dark: Boolean, fraction: Float): HyperSpec {
            val from = T.glassThin.of(dark)
            val to = T.glassRegular.of(dark)
            return HyperSpec(FloatArray(HyperSpec.GLASS_SIZE) { from[it] + (to[it] - from[it]) * fraction }, classicBar(ctx, dark, 0.5f + 0.5f * fraction))
        }

        /**
         * 主题色控件：标准玻璃的着色换成 [primary]，着色强度为 [tintAlpha]。unShade 把成色再拉向主题色，
         * 背后是深色内容时按钮不会发黑，白字保持清楚。深浅模式都用浅色档的光学参数：深色档的色彩幂次和高饱和度会让主题色偏色。[alpha] 是整块玻璃的不透明度，禁用时降低。
         */
        fun accent(ctx: Context, primary: Int, tintAlpha: Int, alpha: Float): HyperSpec {
            val glass = T.glassRegular.of(false).copyOf()
            glass[TINT_R] = Color.red(primary) / 255f
            glass[TINT_G] = Color.green(primary) / 255f
            glass[TINT_B] = Color.blue(primary) / 255f
            glass[TINT_AMOUNT] = tintAlpha / 255f
            glass[UNSHADE] = T.accentUnshade
            glass[ALPHA] = alpha
            val classic = T.ClassicAccent.let {
                HyperClassicSpec((it.radius * density(ctx)).toInt(), listOf(fade(it.c1, alpha) to it.m1, ((primary and 0xFFFFFF) or ((tintAlpha * alpha).toInt() shl 24)) to it.m2))
            }
            return HyperSpec(glass, classic)
        }
    }

    // ---------- 应用 ----------

    /** View 上挂的是哪一类材质。换类时先完整清除，避免上一类的透明度、阴影和轮廓留下来。 */
    private enum class Kind { SURFACE, GRADIENT, WINDOW }

    /** 已下发的内容，用来判断要不要重新下发。尺寸变化后由调用方重新应用。 */
    private class State(val kind: Kind) {
        var width = 0
        var height = 0
        var glass: FloatArray? = null
        var classic: HyperClassicSpec? = null
        var shadow: HyperShadowSpec? = null
        var gradient: FloatArray? = null
        var gradientFailed = false
        var pending: Runnable? = null
        var pendingGradient: FloatArray? = null
    }

    private fun cancelPending(view: View, state: State) {
        state.pending?.let(view::removeCallbacks)
        state.pending = null
        state.pendingGradient = null
    }

    private val STATE_TAG = "co_hyper_material".hashCode()

    private fun stateOf(view: View) = view.getTag(STATE_TAG) as State?

    private fun stateOf(view: View, kind: Kind): State {
        stateOf(view)?.let { if (it.kind == kind) return it else clear(view) }
        return State(kind).also { view.setTag(STATE_TAG, it) }
    }

    private fun ready(view: View) = view.isAttachedToWindow && view.isHardwareAccelerated && view.width > 0 && view.height > 0

    /**
     * 给 [view] 挂上材质。返回 false 时没有材质留在 View 上，调用方画降级外观；
     * view 还没有 attach 或没有尺寸时也返回 false，调用方在尺寸确定、尺寸变化后要再调用一次。
     */
    fun apply(view: View, spec: HyperSpec, cornerRadiusPx: Float?): Boolean {
        if (!ready(view)) return false
        val state = stateOf(view, Kind.SURFACE)
        if (applySurface(view, state, spec, cornerRadiusPx)) return true
        clear(view)
        return false
    }

    private fun applySurface(view: View, state: State, spec: HyperSpec, cornerRadiusPx: Float?): Boolean {
        val w = view.width
        val h = view.height
        val short = minOf(w, h).toFloat()
        val corner = cornerRadiusPx?.coerceAtMost(short / 2f) ?: (short / 2f)
        view.background = ColorDrawable(Color.TRANSPARENT)
        clipTo(view) { it.setRoundRect(0, 0, view.width, view.height, corner) }

        val current = state.glass
        if (glassEnabled(view.context)) {
            val params = glassFor(view.resources.displayMetrics.density, spec.glass, short, corner)
            val ok = if (current == null) {
                resetBlur(view)
                startGlass(view, params, w, h)
            } else {
                // 已经是玻璃：只更新变了的部分，尺寸动画和选中过渡期间不整套重设
                (state.width == w && state.height == h || call(view, glassSize, w.toFloat(), h.toFloat())) &&
                    (params.contentEquals(current) || call(view, glassParams, params))
            }
            if (!ok) return false
            state.glass = params
            state.classic = null
        } else if (state.classic != spec.classic) {
            resetBlur(view)
            if (!startClassic(view, spec.classic)) return false
            state.glass = null
            state.classic = spec.classic
        }
        if (spec.shadow != state.shadow) setShadow(view, spec.shadow)
        state.shadow = spec.shadow
        state.width = w
        state.height = h
        view.invalidate()
        return true
    }

    /** 像素值按密度换算；小控件的边缘和厚度限制在圆角与短边以内，否则两侧的折射区会叠在一起。 */
    internal fun glassFor(density: Float, base: FloatArray, shortSide: Float, corner: Float): FloatArray {
        val k = density / T.refDensity
        return base.copyOf().also {
            it[EDGE] = minOf(base[EDGE] * k, shortSide * T.edgeMaxRatio, corner)
            it[THICKNESS] = minOf(base[THICKNESS] * k, shortSide * T.thicknessMaxRatio, corner)
            it[REFLECT_OFFSET] = base[REFLECT_OFFSET] * k
        }
    }

    private fun startGlass(view: View, params: FloatArray, w: Int, h: Int): Boolean {
        val k = view.resources.displayMetrics.density / T.refDensity
        return call(view, backgroundMode, 1) && call(view, viewMode, 1) && call(view, clearBlend) && call(view, materialType, 1) &&
            call(view, glassSize, w.toFloat(), h.toFloat()) && call(view, glassBlur, (T.blurSmall * k).toInt(), (T.blurBig * k).toInt()) &&
            call(view, glassParams, params) && optional(view, enhance, ENHANCE_GLASS, ENHANCE_MASK)
    }

    private fun startClassic(view: View, spec: HyperClassicSpec): Boolean =
        call(view, backgroundMode, 1) && call(view, viewMode, 1) && optional(view, materialType, 0) &&
            call(view, blurRadius, spec.radiusPx) && call(view, clearBlend) && spec.layers.all { (color, mode) -> call(view, addBlend, color, mode) } &&
            optional(view, enhance, ENHANCE_CLASSIC, ENHANCE_MASK)

    /**
     * 顶栏渐变模糊加页面底色渐变。系统设置的做法：模糊只配置一次，滚动时只改 View 的透明度。
     * 频繁改渐变参数在部分 Adreno 机型上会让渲染线程崩溃（spec 14 §5），所以 [fraction] 不参与模糊半径，
     * 高度连续变化时等停稳再更新，配置失败后不再随滚动重试。
     * [colors] 按不透明度 1 给出。返回 false 时调用方画实色背景；延后的更新失败时用 [onFailed] 通知。
     */
    fun gradientBlur(view: View, orientation: GradientDrawable.Orientation, colors: IntArray, positions: FloatArray, fraction: Float, fromBottom: Boolean, onFailed: () -> Unit): Boolean {
        val state = stateOf(view, Kind.GRADIENT)
        val old = view.background as? GradientDrawable
        if (old == null || old.orientation != orientation || !old.colors.contentEquals(colors)) {
            view.background = GradientDrawable(orientation, intArrayOf(0, 0)).apply { setColors(colors, positions) }
        }
        view.forceHasOverlappingRendering(false) // 淡出时不进离屏层，离屏层采不到背后的内容
        view.alpha = fraction
        if (fraction == 0f || state.gradientFailed || !ready(view) || gradient == null || blurType == null) {
            cancelPending(view, state)
            return false
        }

        val params = gradientParams(view, fromBottom)
        val current = state.gradient
        if (current == null) return startGradient(view, state, params)
        if (params.contentEquals(current)) {
            cancelPending(view, state)
        } else if (!params.contentEquals(state.pendingGradient)) {
            // 目标没变时保留原来的计时，滚动不会让更新一直延后
            cancelPending(view, state)
            val update = Runnable {
                cancelPending(view, state)
                // 等待期间 View 可能已移除或换了材质
                if (stateOf(view) === state && ready(view) && !startGradient(view, state, params)) onFailed()
            }
            state.pending = update
            state.pendingGradient = params
            view.postDelayed(update, T.TopBarBlur.settleDelay.toLong())
        }
        return true
    }

    /** 起点 x、y、半径，终点 x、y、半径。 */
    private fun gradientParams(view: View, fromBottom: Boolean): FloatArray {
        val b = T.TopBarBlur
        val density = view.resources.displayMetrics.density
        val h = view.height.toFloat()
        val r = minOf(b.radius * density, h * b.heightRatio, b.radiusMax * density / T.refDensity)
        return if (fromBottom) floatArrayOf(0f, 0f, 0f, 0f, h, r) else floatArrayOf(0f, 0f, r, 0f, h, 0f)
    }

    private fun startGradient(view: View, state: State, params: FloatArray): Boolean {
        val ok = if (state.gradient != null) call(view, gradient, params, 1) else {
            resetBlur(view)
            call(view, backgroundMode, 1) && call(view, viewMode, 1) && call(view, clearBlend) && optional(view, materialType, 0) &&
                call(view, blurType, BLUR_TYPE_GRADIENT) && call(view, gradient, params, 1)
        }
        state.gradient = if (ok) params else null
        if (!ok) {
            state.gradientFailed = true
            resetBlur(view)
        }
        return ok
    }

    /** 独立窗口（对话框、菜单、面板）模糊背后的其他窗口。[corners] 为左上、右上、左下、右下。 */
    fun windowBlur(target: View, dark: Boolean, cornerRadiusPx: Float, corners: FloatArray?): Boolean {
        if (!ready(target)) return false
        val state = stateOf(target, Kind.WINDOW)
        val spec = T.ClassicWindow.let {
            HyperClassicSpec((it.radius * target.resources.displayMetrics.density).toInt(),
                listOf(it.c1.of(dark) to it.m1.of(dark), it.c2.of(dark) to it.m2.of(dark), it.c3.of(dark) to it.m3.of(dark)))
        }
        target.background = ColorDrawable(Color.TRANSPARENT)
        clipTo(target) {
            // 底部面板只圆上面两角：轮廓向下多出一个圆角，下面两角落在 View 之外
            val extra = if (corners != null && corners[2] == 0f && corners[3] == 0f) corners[0].toInt() else 0
            it.setRoundRect(0, 0, target.width, target.height + extra, corners?.get(0) ?: cornerRadiusPx)
        }
        if (state.classic == spec) return true
        resetBlur(target)
        // 设置方法的返回值分不清“被拒绝”和“已经是这个状态”，要回读
        invoke(target, passWindow, true)
        if (invoke(target, passWindowState) == true && startClassic(target, spec)) {
            state.classic = spec
            return true
        }
        clear(target)
        return false
    }

    /** 清掉挂在 [view] 上的全部澎湃材质。没有挂过时什么也不做。 */
    fun clear(view: View) {
        val state = stateOf(view) ?: return
        view.setTag(STATE_TAG, null)
        cancelPending(view, state)
        resetBlur(view)
        if (state.shadow != null) setShadow(view, null)
        view.alpha = 1f
        view.forceHasOverlappingRendering(true)
        view.clipToOutline = false
        view.outlineProvider = ViewOutlineProvider.BACKGROUND
        view.background = null
    }

    private fun resetBlur(view: View) {
        optional(view, materialType, 0)
        optional(view, glassBlur, 0, 0)
        optional(view, enhance, 0, ENHANCE_MASK)
        optional(view, blurType, 0)
        optional(view, clearBlend)
        optional(view, blurRadius, 0)
        optional(view, viewMode, 0)
        optional(view, backgroundMode, 0)
        optional(view, passWindow, false)
    }

    private fun setShadow(view: View, s: HyperShadowSpec?) {
        if (s != null) optional(view, shadow, s.color, 0f, s.offsetYPx, s.radiusPx, s.dispersion)
        else optional(view, shadow, 0, 0f, 0f, 0f, 1f)
    }

    private fun clipTo(view: View, shape: (Outline) -> Unit) {
        view.outlineProvider = object : ViewOutlineProvider() {
            override fun getOutline(v: View, outline: Outline) = shape(outline)
        }
        view.clipToOutline = true
    }

    // ---------- 反射 ----------

    private fun find(name: String, vararg types: Class<*>): Method? = try {
        View::class.java.getMethod(name, *types)
    } catch (_: NoSuchMethodException) {
        Log.i(TAG, "系统没有 View.$name")
        null
    }

    private val FAILED = Any()

    private fun invoke(view: View, method: Method?, vararg args: Any?): Any? = if (method == null) FAILED else try {
        method.invoke(view, *args)
    } catch (t: ReflectiveOperationException) {
        Log.w(TAG, "${method.name} 调用失败", t.cause ?: t)
        FAILED
    }

    /** 必需的一步：抛出异常或返回 false 都算失败。 */
    private fun call(view: View, method: Method?, vararg args: Any?): Boolean = invoke(view, method, *args).let { it !== FAILED && it != false }

    /** 可有可无的一步：系统没有这个接口时跳过。 */
    private fun optional(view: View, method: Method?, vararg args: Any?): Boolean {
        if (method != null) invoke(view, method, *args)
        return true
    }
}
