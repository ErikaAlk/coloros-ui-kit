package click.erikaalk.coloroskit.components

import click.erikaalk.coloroskit.coClearFocusOnTap
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.union
import android.graphics.drawable.ColorDrawable
import android.view.View
import android.view.ViewGroup
import android.view.Window
import android.view.WindowManager
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import click.erikaalk.coloroskit.bridge.MaterialState
import click.erikaalk.coloroskit.bridge.ShadowEdge
import click.erikaalk.coloroskit.bridge.SmoothPath
import click.erikaalk.coloroskit.bridge.SystemMaterial
import click.erikaalk.coloroskit.material.CoSmoothShape
import click.erikaalk.coloroskit.material.CoWindowBlurBackground
import click.erikaalk.coloroskit.material.LocalCoDrawableMaterial
import click.erikaalk.coloroskit.material.coShadowEdge
import click.erikaalk.coloroskit.tokens.CoSpring
import click.erikaalk.coloroskit.tokens.CoTokens
import click.erikaalk.coloroskit.tokens.LocalCoDark
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.launch
import kotlin.math.max
import kotlin.math.roundToInt

private val P = CoTokens.Panel

/**
 * 面板里的内容要关掉面板时调它：先播退场（弹簧下滑、遮罩淡出）再回调 onDismissRequest。
 * 面板顶栏的“取消”、提交成功之后都走它；直接把面板从组合里拿掉会瞬间消失、没有退场。
 */
val LocalCoBottomSheetClose = staticCompositionLocalOf<() -> Unit> { {} }

/** 面板顶栏的“取消”调它：有未保存改动（dirty）时第一次只提示，再点一次才关闭；没有改动时直接关闭。 */
val LocalCoBottomSheetCancel = staticCompositionLocalOf<() -> Unit> { {} }

private enum class SheetExit(val hint: String) {
    Drag("再次下拉关闭"),
    Back("再按一次返回键关闭"),
    Outside("再点一次空白处关闭"),
    Cancel("再点一次“取消”关闭"),
}

/**
 * ColorOS 17 面板（COUIBottomSheetDialog，spec 04 §2）。全宽贴底、只圆上两角，直接满高展开（按内容高度，顶部至少留 40dp）。
 * 默认实色 surface（相册里只有 1 处面板开模糊）；[blur] 为 true 时用窗口级模糊 + 软件边缘光，里面的按钮走软件材质模式。
 * 面板里装卡片分组（CoCard、CoCardGroup）时传 [grouped]：底色换成 couiColorSurfaceWithCard（token surfaceGrouped，亮 #F0F1F2），
 * 否则亮色下白卡片放在白面板上看不出分组（spec 01 §1、spec 04 §2）。
 * 拖动手柄或面板下滑关闭：向下速度 > 500px/s，或顶边低于展开位置与屏幕底部的中点；否则弹回。
 * [dirty] 表示有未保存改动：下拉、返回、点遮罩或点“取消”第一次只提示，同一种方式再做一次才关闭，换一种方式时重新提示。
 * 内容自己能滚动时与面板拖动衔接：内容滚到顶后继续下拉，面板跟手下移，松手按同一套阈值关闭或弹回；甩动惯性不会带动面板。
 */
@Composable
fun CoBottomSheet(onDismissRequest: () -> Unit, blur: Boolean = false, grouped: Boolean = false, dirty: Boolean = false, content: @Composable ColumnScope.() -> Unit) {
    val dark = LocalCoDark.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val offset = remember { Animatable(100_000f) } // 面板下移量 px；0 为展开，测量前放在屏幕外
    var sheetH by remember { mutableFloatStateOf(0f) }
    var parentH by remember { mutableFloatStateOf(1f) }
    var closing by remember { mutableStateOf(false) }
    var inner by remember { mutableStateOf<FocusManager?>(null) } // 面板窗口自己的焦点，和外面页面的分开
    var sheetWindow by remember { mutableStateOf<Window?>(null) }
    val dismissV = P.dismissVelocity // px/s
    val dragMax = with(density) { P.dragMax.toPx() }

    // 进出场弹簧的 response 按面板高度占比插值（bounce 0）
    fun spec(enter: Boolean) = (sheetH / parentH).coerceIn(0f, 1f).let { r ->
        val (lo, hi) = if (enter) P.enterResponseMin to P.enterResponseMax else P.exitResponseMin to P.exitResponseMax
        CoSpring(0f, lo + (hi - lo) * r).spec<Float>(0.5f)
    }
    val dismissed by rememberUpdatedState(onDismissRequest)
    fun close() {
        if (closing) return
        closing = true
        inner?.clearFocus() // 键盘和面板一起收起
        sheetWindow?.addFlags(WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE) // 下面的窗口立即拿回焦点，它的键盘随退场一起弹出
        scope.launch { offset.animateTo(sheetH, spec(enter = false)); dismissed() }
    }

    val unsaved by rememberUpdatedState(dirty)
    var armed by remember { mutableStateOf<SheetExit?>(null) }
    LaunchedEffect(dirty) { if (!dirty) armed = null }
    fun request(from: SheetExit): Boolean {
        if (unsaved && armed != from) {
            armed = from
            return false
        }
        close()
        return true
    }

    fun drag(d: Float) {
        // 越过顶部后位移乘 0.2，最多 28dp
        val next = if (offset.value + d < 0f) max(-dragMax, offset.value + d * P.dragDamping) else offset.value + d
        // 立即生效：同一帧来几个触摸事件时，后一个要接着前一个的位置算
        scope.launch(start = CoroutineStart.UNDISPATCHED) { offset.snapTo(next) }
    }
    fun release(v: Float) {
        val leaving = v > dismissV || offset.value > sheetH / 2f
        if (!leaving || !request(SheetExit.Drag)) scope.launch { offset.animateTo(0f, P.settle.spec(0.5f)) }
    }
    val scrollLink = remember {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                // 面板已经被拉下来：往回推时先把面板推回原位，再滚内容
                if (closing || source != NestedScrollSource.UserInput || available.y >= 0f || offset.value <= 0f) return Offset.Zero
                val used = max(available.y, -offset.value)
                drag(used)
                return Offset(0f, used)
            }

            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                if (closing || source != NestedScrollSource.UserInput || available.y <= 0f) return Offset.Zero
                drag(available.y)
                return Offset(0f, available.y)
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (closing || offset.value <= 0f) return Velocity.Zero
                release(available.y)
                return available
            }
        }
    }

    Dialog(onDismissRequest = { request(SheetExit.Back) }, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        val window = (LocalView.current.parent as? DialogWindowProvider)?.window
        val focusManager = LocalFocusManager.current
        SideEffect {
            inner = focusManager
            sheetWindow = window
            window?.run {
                setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
                setBackgroundDrawable(ColorDrawable(0))
                clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND) // 遮罩是独立的 scrim，alpha 跟进出场进度走
                setWindowAnimations(0)
                coverSystemBars()
                coImeResize()
            }
        }
        // 入场等对话框窗口真正显示到屏幕上再开始：Dialog 窗口从创建到显示要几帧，动画时钟却已经在走，
        // 之前一显示出来面板就快到位、遮罩一下子全暗（2026-11-17 真机录屏：遮罩亮度一帧内从 16 跳到 8.5）
        val dialogView = LocalView.current
        var windowShown by remember { mutableStateOf(false) }
        androidx.compose.runtime.DisposableEffect(dialogView) {
            val vto = dialogView.viewTreeObserver
            // 窗口拿到焦点 = 已经显示在屏幕上（画完第一帧后 WMS 还要一段时间才把它显示出来，只等画完不够）；
            // 拿不到焦点的情况（比如不可聚焦的窗口）画完第一帧 200ms 后也开始
            if (dialogView.hasWindowFocus()) windowShown = true
            val focus = android.view.ViewTreeObserver.OnWindowFocusChangeListener { if (it) windowShown = true }
            val draw = android.view.ViewTreeObserver.OnDrawListener { if (!windowShown) dialogView.postDelayed({ windowShown = true }, 200) }
            vto.addOnWindowFocusChangeListener(focus)
            vto.addOnDrawListener(draw)
            onDispose { if (vto.isAlive) { vto.removeOnWindowFocusChangeListener(focus); vto.removeOnDrawListener(draw) } }
        }
        androidx.compose.runtime.LaunchedEffect(windowShown, sheetH > 0f) {
            if (windowShown && sheetH > 0f && !closing) {
                // 再等两帧，让内容排完、高度稳定
                androidx.compose.runtime.withFrameNanos { }
                androidx.compose.runtime.withFrameNanos { }
                offset.snapTo(sheetH)
                offset.animateTo(0f, spec(enter = true))
            }
        }
        val scrim = CoTokens.Color.scrim.current
        val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
        Box(Modifier.fillMaxSize().onSizeChanged { parentH = it.height.toFloat() }) {
            Box(
                Modifier.fillMaxSize()
                    .drawBehind {
                        val p = if (sheetH > 0f) (1f - offset.value / sheetH).coerceIn(0f, 1f) else 0f
                        drawRect(scrim.copy(alpha = scrim.alpha * p))
                    }
                    .clickable(remember { MutableInteractionSource() }, indication = null) { request(SheetExit.Outside) },
            )
            val smooth = SmoothPath.available
            val radius = if (smooth) P.cornerRadius else P.cornerRadiusNoSmooth
            val shape = CoSmoothShape(radius, P.cornerWeight, bottom = false)
            var blurred by remember { mutableStateOf(false) }
            val stroke = MaterialState.strokeEnabled(LocalContext.current)
            Box(
                Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                    .heightIn(max = with(density) { (parentH.toDp() - statusTop - P.topMin) }.coerceAtLeast(P.handleAreaHeight))
                    .onSizeChanged {
                        sheetH = it.height.toFloat()
                        // 入场开始前一直停在屏幕外（初值 100000），入场时才 snap 到面板高度：第一次测量可能只有手柄
                        // （内容晚一帧才排出来，72px → 1332px），按第一次的高度 snap 会让面板从 72px 处“入场”，
                        // 看起来就是一下子弹出、遮罩一下子全暗（2026-11-17 真机日志）
                    }
                    .offset { IntOffset(0, offset.value.roundToInt()) }
                    .draggable(
                        rememberDraggableState(::drag),
                        Orientation.Vertical,
                        enabled = !closing,
                        onDragStopped = { v -> release(v) },
                    )
                    .clip(shape)
                    .coClearFocusOnTap(consume = true) // 点面板空白处：输入框失焦收键盘，并吃掉点击
                    .semantics(mergeDescendants = true) {}, // 面板是独立的语义节点，不并进外层遮罩的 clickable
            ) {
                if (blur) {
                    val r = with(density) { radius.toPx() }
                    CoWindowBlurBackground(SystemMaterial.Presets.panelWindow(dark), r, floatArrayOf(r, r, 0f, 0f)) { blurred = it }
                }
                if (!blurred) Box(Modifier.matchParentSize().background((if (grouped) CoTokens.Color.surfaceGrouped else CoTokens.Color.surface).current))
                CompositionLocalProvider(LocalCoDrawableMaterial provides blurred, LocalCoBottomSheetClose provides { close() }, LocalCoBottomSheetCancel provides { request(SheetExit.Cancel) }) {
                    Column(
                        Modifier.fillMaxWidth()
                            .nestedScroll(scrollLink)
                            // COUIPanelPercentFrameLayout 在全部内容之上画边缘光（EDGE_2 + SHADOW_2）
                            .coShadowEdge(ShadowEdge.WINDOW, ShadowEdge.panelStroke(dark), P.cornerWeight, radius, enabled = blurred && stroke, above = true, topCornersOnly = true)
                            // 键盘弹起时面板内容整体上移，输入框不被盖住
                            .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime)),
                    ) {
                        Box(Modifier.fillMaxWidth().height(P.handleAreaHeight)) {
                            Box(
                                Modifier.align(Alignment.TopCenter).padding(top = P.handleTop).size(P.handleWidth, P.handleHeight)
                                    .background(CoTokens.Color.controlTrack.current, CircleShape),
                            )
                        }
                        armed?.let {
                            BasicText(
                                it.hint, Modifier.fillMaxWidth().padding(bottom = CoTokens.List.categoryMarginV).semantics { liveRegion = LiveRegionMode.Polite },
                                style = CoTokens.Type.bodyXS.toTextStyle().copy(color = CoTokens.Color.label2.current, textAlign = TextAlign.Center),
                            )
                        }
                        // 没开 grouped 的面板不放卡片（DESIGN §8.1）；开了 grouped 才是 COUI 的“卡片分组面板”
                        if (grouped) content() else CoNoCardZone("面板") { content() }
                    }
                }
            }
        }
    }
}
