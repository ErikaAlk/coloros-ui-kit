package click.erikaalk.coloroskit.bridge

import android.content.Context
import android.content.res.Configuration
import android.graphics.BlendMode
import android.graphics.BlendModeColorFilter
import android.graphics.Color
import android.graphics.Outline
import android.graphics.Rect
import android.graphics.RenderEffect
import android.graphics.Shader
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import android.util.Log
import android.view.View
import android.view.ViewOutlineProvider

/** 背景模糊：blur(radius) → 叠层 1 → 叠层 2。半径单位 px（COUI 不按密度换算）。 */
data class BlurSpec(val radiusPx: Float, val c1: Int, val m1: BlendMode, val c2: Int, val m2: BlendMode)

/** 边缘光 + 内阴影。strokeType：1 胶囊/矩形，2 圆。 */
data class StrokeSpec(val strokeType: Int, val edgeAlpha: Float, val edgeWidthPx: Float, val fadeIn: Float, val fadeOut: Float, val fadeScale: Float)

/** 焦散轮廓（轮廓外光晕）。 */
data class CausticSpec(val color: Int, val bottomPx: Int, val sdfPx: Float)

/** 外阴影（ShadowUtils 的光源几何）。 */
data class ShadowSpec(val elevationPx: Float, val alpha: Int, val lightYPx: Float, val lightZPx: Float, val lightRPx: Float)

/** 窗口级模糊（OplusBlurParam）：mode 2 OVERLAY / 3 COLORDODGE / 4 GLOW_OVERLAY。颜色为 ARGB。[dark] 供澎湃机型选配色。 */
data class WindowBlurSpec(val blurRadiusPx: Int, val blurType: Int, val mode: Int, val blend: Int, val mix: Int, val cornerWeight: Float, val dark: Boolean)

/** 一个视图的完整材质。null 的层不设置。 */
data class ViewMaterial(
    val blur: BlurSpec?,
    val stroke: StrokeSpec?,
    val cornerWeight: Float,
    val caustic: CausticSpec?,
    val shadow: ShadowSpec?,
    /** 固定圆角（px）。null 为胶囊：半径 = 短边 / 2。多行输入框这类会长高的控件要固定圆角，否则高度一变四角跟着变圆（2026-11-16 聊天输入栏）。 */
    val cornerRadiusPx: Float? = null,
    /** 小米 / 红米机型用的澎湃材质，代替上面的 ColorOS 各层；其他机型为 null。 */
    val hyper: HyperSpec? = null,
)

/**
 * 系统材质的统一入口，按机型选择（[MaterialVendor]）：OPPO / 一加 / 真我用 ColorOS 材质，小米 / 红米用澎湃玻璃（[HyperMaterial]）。
 * ColorOS 17 反射调用 oplus-framework 公开类，三方应用可用，2026-09-24 在 PJZ110 实测；
 * 调用顺序照 COUI BaseBottomFloatingMenuView.refreshThemeAppearance：外阴影 → 模糊 → 描边 → 平滑圆角 → 材质底。
 * 其他机型或开关关闭时 [apply] 返回 false，调用方画 token 里的降级外观。
 */
object SystemMaterial {
    private const val TAG = "CoSystemMaterial"
    private const val UTIL = "com.oplus.view.material.OplusMaterialUtil"
    private val F = java.lang.Float.TYPE
    private val I = Integer.TYPE

    private val hyperOs get() = MaterialVendor.current == MaterialVendor.HYPER_OS

    fun isDark(ctx: Context) = (ctx.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES

    // ---------- 预设（参数全部来自 tokens） ----------

    object Presets {
        private fun d(ctx: Context) = ctx.resources.displayMetrics.density

        private fun stroke(ctx: Context, dark: Boolean, type: Int, a: BThemed<Float>, w: BThemed<Float>, fi: BThemed<Float>, fo: BThemed<Float>, fs: BThemed<Float>) =
            StrokeSpec(type, a.of(dark), w.of(dark) * d(ctx), fi.of(dark), fo.of(dark), fs.of(dark))

        private fun blur(r: Float, c1: BThemed<Int>, m1: BThemed<BlendMode>, c2: BThemed<Int>, m2: BThemed<BlendMode>, dark: Boolean) =
            BlurSpec(r, c1.of(dark), m1.of(dark), c2.of(dark), m2.of(dark))

        private fun causticDown(ctx: Context) = BridgeTokens.Shadow.CausticDown.let {
            ShadowSpec(it.elevation * d(ctx), it.alpha, it.lightY * d(ctx), it.lightZ * d(ctx), it.lightR * d(ctx))
        }

        private fun causticUpper(ctx: Context) = BridgeTokens.Shadow.CausticUpper.let {
            ShadowSpec(it.elevation * d(ctx), it.alpha, it.lightY * d(ctx), it.lightZ * d(ctx), it.lightR * d(ctx))
        }

        /**
         * 顶栏按钮（ToolbarMaterialEffectDelegate，默认预设）：TOP_BAR（半径 0，只叠两层色）+ 圆 CIRCLE_1 / 胶囊 CAPSULE_1
         * + 焦散 level2（color_1）+ 外阴影等级 6。
         */
        /** [shadow] 为 false 时不挂焦散与外阴影。 */
        fun topBarButton(ctx: Context, dark: Boolean, circle: Boolean, shadow: Boolean = true) =
            if (shadow) topBarButton(ctx, dark, circle, 1f) else topBarButtonBase(ctx, dark, circle, null, null, null)

        /**
         * 焦散与外阴影按 [shadowFraction]（0–1）渐显，同 COUISearchBar.updateDropShadow：焦散色 alpha × f，外阴影 elevation × f（颜色不变，
         * ShadowUtils.setElevationToView）。f = 0 时仍下发零值，把之前挂上的阴影清掉。
         */
        fun topBarButton(ctx: Context, dark: Boolean, circle: Boolean, shadowFraction: Float): ViewMaterial {
            val f = shadowFraction.coerceIn(0f, 1f)
            val caustic = BridgeTokens.Caustic.let {
                val c = it.color1.of(dark)
                CausticSpec((((c ushr 24) * f).toInt() shl 24) or (c and 0xFFFFFF), (BridgeTokens.Caustic.Level2.bottom * d(ctx)).toInt(), BridgeTokens.Caustic.Level2.sdf * d(ctx))
            }
            val shadow = causticUpper(ctx).let { it.copy(elevationPx = it.elevationPx * f) }
            return topBarButtonBase(ctx, dark, circle, caustic, shadow, if (hyperOs && f > 0f) HyperMaterial.Specs.buttonShadow(ctx, f) else null)
        }

        private fun topBarButtonBase(ctx: Context, dark: Boolean, circle: Boolean, caustic: CausticSpec?, shadow: ShadowSpec?, hyperShadow: HyperShadowSpec?) = BridgeTokens.Material.TopBar.let { t ->
            ViewMaterial(
                blur = blur(t.radius, t.c1, t.m1, t.c2, t.m2, dark),
                stroke = if (circle) BridgeTokens.Material.Stroke.Circle1.let { stroke(ctx, dark, 2, it.edgeAlpha, it.edgeWidth, it.fadeIn, it.fadeOut, it.fadeScale) }
                else BridgeTokens.Material.Stroke.Capsule1.let { stroke(ctx, dark, 1, it.edgeAlpha, it.edgeWidth, it.fadeIn, it.fadeOut, it.fadeScale) },
                cornerWeight = if (circle) BridgeTokens.Radius.weightCircle else BridgeTokens.Radius.weightCapsule,
                caustic = caustic,
                shadow = shadow,
                hyper = if (hyperOs) HyperMaterial.Specs.regular(ctx, dark, hyperShadow) else null,
            )
        }

        /**
         * 顶栏滚动模糊背景（AppBarBlurHelper 普通模糊）：页面底色 × α 后 SRC_OVER + 50px 模糊，α 与模糊半径同乘 [fraction]。
         * 矩形，不设平滑圆角（cornerWeight 0）。
         */
        fun topBarBackground(dark: Boolean, pageColor: Int, fraction: Float): ViewMaterial {
            val a = (android.graphics.Color.alpha(pageColor) * BridgeTokens.Material.TopBarBlur.alpha.of(dark) * fraction).toInt().coerceIn(0, 255)
            return ViewMaterial(
                blur = BlurSpec(BridgeTokens.Material.TopBarBlur.radius * fraction, (pageColor and 0x00FFFFFF) or (a shl 24), BlendMode.SRC_OVER, 0, BlendMode.SRC_OVER),
                stroke = null, cornerWeight = 0f, caustic = null, shadow = null,
            )
        }

        /** 对话框窗口（COUIAlertDialogBuilder）。 */
        fun dialogWindow(dark: Boolean) = BridgeTokens.Material.DialogWindow.let {
            WindowBlurSpec(it.blurRadius.toInt(), it.blurType, it.mode.of(dark), it.blend.of(dark), it.mix.of(dark), it.cornerWeight, dark)
        }

        /** 弹出菜单窗口（COUIPopupListWindow，SDR 屏）。 */
        fun popupWindow(dark: Boolean) = BridgeTokens.Material.PopupWindow.let {
            WindowBlurSpec(it.blurRadius.toInt(), it.blurType, it.mode.of(dark), it.blend.of(dark), it.mix.of(dark), it.cornerWeight, dark)
        }

        /** 面板窗口（COUIBottomSheetDialog）。 */
        fun panelWindow(dark: Boolean) = BridgeTokens.Material.PanelWindow.let {
            WindowBlurSpec(it.blurRadius.toInt(), it.blurType, it.mode.of(dark), it.blend.of(dark), it.mix.of(dark), it.cornerWeight, dark)
        }

        /** 悬浮导航栏胶囊：BOTTOM_BAR 模糊 + CAPSULE_3 + 焦散 level4 + 焦散下阴影。 */
        fun floatingBar(ctx: Context, dark: Boolean = isDark(ctx)) = BridgeTokens.Material.BottomBar.let { b ->
            ViewMaterial(
                blur = blur(b.radius, b.c1, b.m1, b.c2, b.m2, dark),
                stroke = BridgeTokens.Material.Stroke.Capsule3.let { stroke(ctx, dark, 1, it.edgeAlpha, it.edgeWidth, it.fadeIn, it.fadeOut, it.fadeScale) },
                cornerWeight = BridgeTokens.Radius.weightCapsule,
                caustic = BridgeTokens.Caustic.let { CausticSpec(it.color2.of(dark), (BridgeTokens.Caustic.Level4.bottom * d(ctx)).toInt(), BridgeTokens.Caustic.Level4.sdf * d(ctx)) },
                shadow = causticDown(ctx),
                hyper = if (hyperOs) HyperMaterial.Specs.regular(ctx, dark, HyperMaterial.Specs.barShadow(ctx)) else null,
            )
        }

        /** 附属圆钮：同胶囊材质，圆形描边、权重 2、焦散 level5。 */
        fun accessory(ctx: Context, dark: Boolean = isDark(ctx)) = floatingBar(ctx, dark).copy(
            stroke = BridgeTokens.Material.Stroke.Capsule3.let { stroke(ctx, dark, 2, it.edgeAlpha, it.edgeWidth, it.fadeIn, it.fadeOut, it.fadeScale) },
            cornerWeight = BridgeTokens.Radius.weightCircle,
            caustic = BridgeTokens.Caustic.let { CausticSpec(it.color2.of(dark), (BridgeTokens.Caustic.Level5.bottom * d(ctx)).toInt(), BridgeTokens.Caustic.Level5.sdf * d(ctx)) },
        )

        /** 主按钮：主题色模糊（半径 10px，层 1 = 主色改 alpha 后 SRC_OVER）+ CONTENT_CAPSULE_1。 */
        fun primaryButton(ctx: Context, dark: Boolean, primary: Int, enabled: Boolean) = BridgeTokens.Material.PrimaryButton.let { p ->
            val a = if (enabled) p.alpha1.of(dark) else p.disabledAlpha1
            ViewMaterial(
                blur = BlurSpec(p.radius, (primary and 0x00FFFFFF) or (a shl 24), BlendMode.SRC_OVER, if (enabled) p.c2.of(dark) else p.disabledC2, p.m2.of(dark)),
                stroke = if (!enabled) null else BridgeTokens.Material.Stroke.ContentCapsule1.let { stroke(ctx, dark, 1, it.edgeAlpha, it.edgeWidth, it.fadeIn, it.fadeOut, it.fadeScale) },
                cornerWeight = BridgeTokens.Radius.weightCapsule, caustic = null, shadow = null,
                hyper = if (hyperOs) accent(ctx, dark, primary, enabled, p.alpha1, p.disabledAlpha1) else null,
            )
        }

        /** 禁用时整块玻璃的不透明度降到与 COUI 主题色层相同的比例。 */
        private fun accent(ctx: Context, dark: Boolean, primary: Int, enabled: Boolean, alpha1: BThemed<Int>, disabledAlpha1: Int) =
            HyperMaterial.Specs.accent(ctx, primary, alpha1.of(dark), if (enabled) 1f else disabledAlpha1 / 255f)

        /**
         * 悬浮按钮（COUIFloatingButton）：TYPE_FRAMEWORK_FAB 模糊 + CIRCLE_2，权重 2。
         * [label] 为子项标签：同一模糊，描边换 CONTENT_CAPSULE_1（COUIFloatingButtonLabel）。
         */
        fun fab(ctx: Context, dark: Boolean, primary: Int, enabled: Boolean, label: Boolean = false) = BridgeTokens.Material.Fab.let { p ->
            val a = if (enabled) p.alpha1.of(dark) else p.disabledAlpha1
            ViewMaterial(
                blur = BlurSpec(p.radius, (primary and 0x00FFFFFF) or (a shl 24), BlendMode.SRC_OVER, if (enabled) p.c2.of(dark) else p.disabledC2, p.m2.of(dark)),
                stroke = when {
                    !enabled -> null
                    label -> BridgeTokens.Material.Stroke.ContentCapsule1.let { stroke(ctx, dark, 1, it.edgeAlpha, it.edgeWidth, it.fadeIn, it.fadeOut, it.fadeScale) }
                    else -> BridgeTokens.Material.Stroke.Circle2.let { stroke(ctx, dark, 2, it.edgeAlpha, it.edgeWidth, it.fadeIn, it.fadeOut, it.fadeScale) }
                },
                cornerWeight = BridgeTokens.Radius.weightCircle, caustic = null, shadow = null,
                hyper = if (hyperOs) accent(ctx, dark, primary, enabled, p.alpha1, p.disabledAlpha1) else null,
            )
        }

        /** 次按钮：CONTENT_SECONDARY_BUTTON 模糊 + CONTENT_CAPSULE_2。 */
        fun secondaryButton(ctx: Context, dark: Boolean, enabled: Boolean) = BridgeTokens.Material.SecondaryButton.let { b ->
            ViewMaterial(
                blur = blur(b.radius, b.c1, b.m1, b.c2, b.m2, dark),
                stroke = if (!enabled) null else BridgeTokens.Material.Stroke.ContentCapsule2.let { stroke(ctx, dark, 1, it.edgeAlpha, it.edgeWidth, it.fadeIn, it.fadeOut, it.fadeScale) },
                cornerWeight = BridgeTokens.Radius.weightCapsule, caustic = null, shadow = null,
                hyper = if (hyperOs) HyperMaterial.Specs.regular(ctx, dark) else null,
            )
        }

        /** 透明按钮：CONTENT_TRANSPARENT_BUTTON 模糊 + CONTENT_CAPSULE_3。 */
        fun transparentButton(ctx: Context, dark: Boolean, enabled: Boolean) = BridgeTokens.Material.TransparentButton.let { b ->
            ViewMaterial(
                blur = blur(b.radius, b.c1, b.m1, b.c2, b.m2, dark),
                stroke = if (!enabled) null else BridgeTokens.Material.Stroke.ContentCapsule3.let { stroke(ctx, dark, 1, it.edgeAlpha, it.edgeWidth, it.fadeIn, it.fadeOut, it.fadeScale) },
                cornerWeight = BridgeTokens.Radius.weightCapsule, caustic = null, shadow = null,
                hyper = if (hyperOs) HyperMaterial.Specs.thin(ctx, dark) else null,
            )
        }
    }

    // ---------- 视图级 ----------

    /**
     * 给 [view] 挂上完整材质。视图需已 attach；尺寸变化时自动重设圆角与材质底。
     * 返回 false 表示系统材质不可用（调用方应画降级外观）。
     */
    fun apply(view: View, m: ViewMaterial): Boolean {
        if (!MaterialState.viewMaterialSupported || Build.VERSION.SDK_INT < 31) return false
        val ctx = view.context
        if (hyperOs) return m.hyper != null && MaterialState.blurEnabled(ctx) && HyperMaterial.apply(view, m.hyper, m.cornerRadiusPx)
        val blurOn = MaterialState.blurEnabled(ctx) && m.blur != null
        val strokeOn = MaterialState.strokeEnabled(ctx) && m.stroke != null

        m.shadow?.let { applyShadow(view, it, m.cornerRadiusPx) }
        if (strokeOn) m.caustic?.let { c ->
            call(UTIL, "setOutlineCausticShadowColor", View::class.java to view, I to c.color)
            call(UTIL, "setOutlineCausticShadowLayout", View::class.java to view, I to 0, I to 0, I to 0, I to c.bottomPx)
            val k = BridgeTokens.Caustic
            call(UTIL, "setOutlineCausticShadowParams", View::class.java to view, F to c.sdfPx, F to k.factor0, F to k.factor1, F to k.speed, F to k.lumThreshold, F to k.lumIntensity)
        } else if (m.caustic != null) {
            call(UTIL, "setOutlineCausticShadowColor", View::class.java to view, I to Color.TRANSPARENT)
        }

        if (blurOn) {
            call("com.oplus.view.OplusView", "setShadowClippingEnabled", View::class.java to view, java.lang.Boolean.TYPE to true)
            if (!setBackgroundEffect(view, blurEffect(m.blur!!))) return false
            view.background = ColorDrawable(Color.TRANSPARENT)
        } else {
            setBackgroundEffect(view, null)
        }

        if (strokeOn) m.stroke!!.let { s ->
            val edge = new("com.oplus.view.material.OplusMaterialEdgeParams", I to s.strokeType, F to s.edgeWidthPx, F to s.edgeAlpha, F to 0f)
            call(UTIL, "setEdgeParams", View::class.java to view, cls("com.oplus.view.material.OplusMaterialEdgeParams") to edge)
            val inner = new("com.oplus.view.material.OplusMaterialShadowParams", I to s.strokeType, F to s.fadeScale, F to s.fadeIn, F to s.fadeOut)
            call(UTIL, "setShadowParams", View::class.java to view, cls("com.oplus.view.material.OplusMaterialShadowParams") to inner)
        } else if (view.getTag(R_TAG) != null) {
            call(UTIL, "setEdgeParams", View::class.java to view, cls("com.oplus.view.material.OplusMaterialEdgeParams") to null)
            call(UTIL, "setShadowParams", View::class.java to view, cls("com.oplus.view.material.OplusMaterialShadowParams") to null)
        }

        val sizeDependent = { v: View ->
            if ((blurOn || strokeOn) && m.cornerWeight > 0f) {
                v.clipToOutline = false
                val r = minOf(v.width, v.height) / 2f
                val corner = new("com.oplus.view.material.OplusMaterialCornerParams", F to (m.cornerRadiusPx?.coerceAtMost(r) ?: r), F to m.cornerWeight)
                call(UTIL, "setCornerParams", View::class.java to v, cls("com.oplus.view.material.OplusMaterialCornerParams") to corner)
                val base = new("com.oplus.view.material.OplusMaterialBaseParams", I to 0, Rect::class.java to Rect(0, 0, v.width, v.height))
                call(UTIL, "setBaseParams", View::class.java to v, cls("com.oplus.view.material.OplusMaterialBaseParams") to base)
            }
        }
        sizeDependent(view)
        view.getTag(R_TAG)?.let { view.removeOnLayoutChangeListener(it as View.OnLayoutChangeListener) }
        val listener = View.OnLayoutChangeListener { v, l, t, r, b, ol, ot, or, ob ->
            if (r - l != or - ol || b - t != ob - ot) sizeDependent(v)
        }
        view.addOnLayoutChangeListener(listener)
        view.setTag(R_TAG, listener)
        return blurOn || strokeOn
    }

    /** 清掉 [apply] 设置的所有材质。 */
    fun clear(view: View) {
        if (!MaterialState.viewMaterialSupported) return
        if (hyperOs) return HyperMaterial.clear(view)
        setBackgroundEffect(view, null)
        listOf("setEdgeParams" to "OplusMaterialEdgeParams", "setShadowParams" to "OplusMaterialShadowParams",
            "setCornerParams" to "OplusMaterialCornerParams", "setBaseParams" to "OplusMaterialBaseParams").forEach { (m, c) ->
            call(UTIL, m, View::class.java to view, cls("com.oplus.view.material.$c") to null)
        }
        view.getTag(R_TAG)?.let { view.removeOnLayoutChangeListener(it as View.OnLayoutChangeListener) }
        view.setTag(R_TAG, null)
    }

    private fun blurEffect(b: BlurSpec): RenderEffect {
        val blur = if (b.radiusPx > 0f) RenderEffect.createBlurEffect(b.radiusPx, b.radiusPx, Shader.TileMode.MIRROR) else null
        val l1 = if (blur != null) RenderEffect.createColorFilterEffect(BlendModeColorFilter(b.c1, b.m1), blur)
        else RenderEffect.createColorFilterEffect(BlendModeColorFilter(b.c1, b.m1))
        return RenderEffect.createColorFilterEffect(BlendModeColorFilter(b.c2, b.m2), l1)
    }

    /**
     * 顶栏渐变模糊背景（AppBarBlurHelper.setUpGradientBlurBackground，系统应用的默认做法）：
     * 页面底色自下而上的渐变作背景 + OplusRenderEffect.createGradientBlurEffect 纵向渐变模糊，透明度与半径同乘 [fraction]。
     * [view] 应比顶栏向下多出 token 的 extraHeight，模糊和底色在这段里淡出，没有硬边。返回 false 表示渐变模糊不可用；
     * 澎湃在尺寸变化后会延后更新，那次更新失败时调用 [onFailed]。
     */
    fun gradientBlurBackground(view: View, pageColor: Int, dark: Boolean, fraction: Float, fromBottom: Boolean = false, onFailed: () -> Unit = {}): Boolean {
        val t = BridgeTokens.Material.TopBarBlur
        val hyper = hyperOs && MaterialState.blurEnabled(view.context)
        if (hyperOs && !hyper) HyperMaterial.clear(view)
        // 澎湃的底色渐变按最终状态画，随滚动淡入交给 View 的透明度
        val f = if (hyper) 1f else fraction.coerceIn(0f, 1f)
        fun c(a: Float) = (pageColor and 0x00FFFFFF) or ((Color.alpha(pageColor) * a * f).toInt().coerceIn(0, 255) shl 24)
        // fromBottom：底部输入栏的托底，颜色和模糊都从下往上淡出（起止半径对调，isVertical 只表示纵向）
        val orientation = if (fromBottom) android.graphics.drawable.GradientDrawable.Orientation.TOP_BOTTOM else android.graphics.drawable.GradientDrawable.Orientation.BOTTOM_TOP
        val colors = if (dark) intArrayOf(c(0f), c(t.gradientTopAlpha.of(true))) else intArrayOf(c(0f), c(t.gradientMidAlpha), c(t.gradientTopAlpha.of(false)))
        val positions = if (dark) floatArrayOf(0f, 1f) else floatArrayOf(0f, t.gradientMidPos, 1f)
        if (hyper) return HyperMaterial.gradientBlur(view, orientation, colors, positions, fraction.coerceIn(0f, 1f), fromBottom, onFailed)
        view.background = android.graphics.drawable.GradientDrawable(orientation, intArrayOf(0, 0)).apply { setColors(colors, positions) }
        if (!MaterialState.viewMaterialSupported || !MaterialState.blurEnabled(view.context) || f <= 0f) {
            setBackgroundEffect(view, null)
            return false
        }
        val (r0, r1) = if (fromBottom) t.gradientEnd * f to t.gradientStart * f else t.gradientStart * f to t.gradientEnd * f
        val effect = call("com.oplus.graphics.OplusRenderEffect", "createGradientBlurEffect",
            F to r0, F to r1, java.lang.Boolean.TYPE to true, F to t.gradientSpeed) as? RenderEffect ?: return false
        return setBackgroundEffect(view, effect)
    }

    private fun setBackgroundEffect(view: View, effect: RenderEffect?): Boolean =
        call("com.oplus.view.OplusViewBackgroundRenderEffect", "setBackgroundRenderEffect", RenderEffect::class.java to effect, View::class.java to view) != null

    private fun applyShadow(view: View, s: ShadowSpec, cornerRadiusPx: Float?) {
        // 每次都换：固定圆角与胶囊之间切换时外阴影轮廓要跟着变
        view.outlineProvider = object : ViewOutlineProvider() {
            override fun getOutline(v: View, outline: Outline) {
                val r = minOf(v.width, v.height) / 2f
                outline.setRoundRect(0, 0, v.width, v.height, cornerRadiusPx?.coerceAtMost(r) ?: r)
            }
        }
        val c = Color.argb(s.alpha, 0, 0, 0)
        if (Build.VERSION.SDK_INT >= 28) {
            view.outlineAmbientShadowColor = c
            view.outlineSpotShadowColor = c
        }
        view.elevation = s.elevationPx
        new("com.oplus.view.OplusView", View::class.java to view)?.let {
            callOn(it, "setOverrideLightSourceGeometry", F to -1f, F to s.lightYPx, F to s.lightZPx, F to s.lightRPx, F to 0f)
        }
    }

    // ---------- 窗口级（弹窗） ----------

    /**
     * 给独立窗口里的 [target] 挂窗口级模糊（COUIBackgroundBlurBuilder 那套），模糊的是窗口背后的内容。
     * target 要已 attach（否则 ViewRootImpl 为空）；窗口背景需透明。返回 false 表示不可用，调用方画实色。
     */
    fun windowBlur(target: View, cornerRadiusPx: Float, spec: WindowBlurSpec, corners: FloatArray? = null): Boolean {
        if (!MaterialState.windowBlurEnabled(target.context)) {
            if (hyperOs) HyperMaterial.clear(target)
            return false
        }
        if (hyperOs) return HyperMaterial.windowBlur(target, spec.dark, cornerRadiusPx, corners)
        fun floats(c: Int) = floatArrayOf(((c shr 16) and 255) / 255f, ((c shr 8) and 255) / 255f, (c and 255) / 255f, ((c ushr 24) and 255) / 255f)
        val vrm = new("com.oplus.view.ViewRootManager", View::class.java to target) ?: return false
        val drawable = callOn(vrm, "getBackgroundBlurDrawable") as? Drawable ?: return false
        target.background = drawable
        val param = new("com.oplus.graphics.OplusBlurParam") ?: return false
        callOn(param, "setBlurType", I to spec.blurType)
        callOn(param, "setMaterialParams", I to spec.mode, FloatArray::class.java to floats(spec.blend), FloatArray::class.java to floats(spec.mix))
        callOn(param, "setSmoothCornerWeight", F to spec.cornerWeight)
        if (MaterialState.atLeast(38, 41)) callOn(param, "setSmoothCornerType", I to 1)
        callOn(vrm, "setBlurParams", param.javaClass to param)
        callOn(vrm, "setBlurRadius", I to spec.blurRadiusPx)
        // corners：左上、右上、左下、右下（底部面板只圆上两角）
        if (corners != null) callOn(vrm, "setCornerRadius", F to corners[0], F to corners[1], F to corners[2], F to corners[3])
        else callOn(vrm, "setCornerRadius", F to cornerRadiusPx)
        target.invalidate()
        return true
    }

    // ---------- 反射 ----------

    private val R_TAG = "co_material_layout".hashCode()

    private fun cls(name: String): Class<*> = Class.forName(name)

    private fun new(name: String, vararg args: Pair<Class<*>, Any?>): Any? = try {
        cls(name).getConstructor(*args.map { it.first }.toTypedArray()).newInstance(*args.map { it.second }.toTypedArray())
    } catch (t: Throwable) {
        Log.w(TAG, "new $name failed: $t"); null
    }

    private fun call(owner: String, name: String, vararg args: Pair<Class<*>, Any?>): Any? = try {
        val method = cls(owner).getMethod(name, *args.map { it.first }.toTypedArray())
        val result = method.invoke(null, *args.map { it.second }.toTypedArray())
        if (method.returnType == Void.TYPE) Unit else result
    } catch (t: Throwable) {
        Log.w(TAG, "$name failed: ${t.cause ?: t}"); null
    }

    private fun callOn(obj: Any, name: String, vararg args: Pair<Class<*>, Any?>): Any? = try {
        obj.javaClass.getMethod(name, *args.map { it.first }.toTypedArray()).invoke(obj, *args.map { it.second }.toTypedArray())
    } catch (t: Throwable) {
        Log.w(TAG, "${obj.javaClass.simpleName}.$name failed: ${t.cause ?: t}"); null
    }
}
