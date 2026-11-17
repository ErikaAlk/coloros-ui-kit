package click.erikaalk.coloroskit.components

import android.graphics.drawable.ColorDrawable
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import click.erikaalk.coloroskit.coThemeColor
import click.erikaalk.coloroskit.bridge.MaterialState
import click.erikaalk.coloroskit.bridge.ShadowEdge
import click.erikaalk.coloroskit.bridge.SmoothPath
import click.erikaalk.coloroskit.bridge.SystemMaterial
import click.erikaalk.coloroskit.material.CoSmoothShape
import click.erikaalk.coloroskit.material.LocalCoDrawableMaterial
import click.erikaalk.coloroskit.material.coShadowEdge
import click.erikaalk.coloroskit.tokens.CoFullLineHeight
import click.erikaalk.coloroskit.tokens.CoTokens
import click.erikaalk.coloroskit.tokens.LocalCoDark
import kotlinx.coroutines.launch

private val D = CoTokens.Dialog

enum class CoDialogPlacement { Bottom, Center }
enum class CoDialogButtonRole { Normal, Recommended, Danger }

class CoDialogButton(
    val text: String,
    val role: CoDialogButtonRole = CoDialogButtonRole.Normal,
    val enabled: Boolean = true,
    val dismissOnClick: Boolean = true,
    val loading: Boolean = false,
    val onClick: () -> Unit,
) {
    constructor(text: String, role: CoDialogButtonRole, onClick: () -> Unit) : this(text, role, true, true, false, onClick)
    constructor(text: String, role: CoDialogButtonRole, enabled: Boolean, dismissOnClick: Boolean, onClick: () -> Unit) : this(text, role, enabled, dismissOnClick, false, onClick)
}

/**
 * ColorOS 17 对话框（COUIAlertDialogBuilder，spec 04 §1）。默认底部浮卡（COUI 的构造默认 BottomWarning），可选居中。
 * 卡片背景用窗口级模糊（模糊窗口背后的内容）；不可用时画 surface 实色。点按钮会先播退场动画再回调。
 */
@Composable
fun CoAlertDialog(
    onDismissRequest: () -> Unit,
    title: String? = null,
    message: String? = null,
    buttons: List<CoDialogButton> = emptyList(),
    placement: CoDialogPlacement = CoDialogPlacement.Bottom,
    dismissEnabled: Boolean = true,
    content: (@Composable () -> Unit)? = null,
) {
    val dark = LocalCoDark.current
    val progress = remember { Animatable(0f) }  // 0 = 未出现，1 = 完全出现
    val scope = rememberCoroutineScope()
    var closing by remember { mutableStateOf(false) }
    val enterEase = CubicBezierEasing(0.3f, 0f, 0.1f, 1f)
    val exitEase = CubicBezierEasing(0.3f, 0f, 1f, 1f)
    fun close(then: () -> Unit) {
        if (closing) return
        closing = true
        scope.launch {
            val ms = if (placement == CoDialogPlacement.Center) D.exitDurationCenter else D.exitDurationBottom
            progress.animateTo(0f, tween(ms, easing = exitEase))
            then()
        }
    }
    LaunchedEffect(Unit) { progress.animateTo(1f, tween(D.enterDuration, easing = enterEase)) }

    Dialog(
        onDismissRequest = { if (dismissEnabled) close(onDismissRequest) },
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false,
            dismissOnBackPress = dismissEnabled, dismissOnClickOutside = dismissEnabled),
    ) {
        val window = (LocalView.current.parent as? DialogWindowProvider)?.window
        val focus = LocalFocusManager.current
        SideEffect {
            window?.run {
                setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
                setBackgroundDrawable(ColorDrawable(0))
                addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
                // 遮罩走窗口 dim（与 COUI 一致，窗口级模糊会把它算进背后内容）；出现和消失由系统 Dimmer 自带淡变。
                // 不按进度逐帧设：每次都是一次跨进程窗口更新
                setDimAmount(if (closing) 0f else D.dim.of(dark))
                setWindowAnimations(0)
                coverSystemBars()
                coImeResize()
            }
        }
        val smooth = SmoothPath.available
        val radius = if (smooth) D.cornerRadius else D.cornerRadiusNoSmooth
        val shape = CoSmoothShape(radius, D.cornerWeight)
        Box(
            Modifier.fillMaxSize()
                .clickable(remember { MutableInteractionSource() }, indication = null) { if (dismissEnabled) close(onDismissRequest) }
                // 键盘弹起时整张卡随键盘上移（逐帧跟随系统键盘动画），收起时回到导航条上方
                .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime))
                .padding(horizontal = D.insetH, vertical = D.insetBottom),
            contentAlignment = if (placement == CoDialogPlacement.Center) Alignment.Center else Alignment.BottomCenter,
        ) {
            var blurred by remember { mutableStateOf(false) }
            val density = LocalDensity.current
            Box(
                Modifier.widthIn(max = D.maxWidth).fillMaxWidth()
                    .graphicsLayer {
                        val p = progress.value
                        if (placement == CoDialogPlacement.Center) {
                            val s = D.enterScale + (1f - D.enterScale) * p
                            scaleX = s; scaleY = s; alpha = p
                        } else {
                            translationY = (1f - p) * (size.height + D.insetBottom.toPx())
                        }
                    }
                    .clickable(remember { MutableInteractionSource() }, indication = null) { focus.clearFocus() }
                    .semantics(mergeDescendants = true) { paneTitle = title ?: "对话框" }, // 卡片是独立的语义节点，不并进外层遮罩的 clickable
            ) {
                AndroidView(
                    factory = { ctx -> View(ctx) },
                    modifier = Modifier.matchParentSize(),
                    update = { v ->
                        v.post {
                            blurred = SystemMaterial.windowBlur(v, with(density) { radius.toPx() }, SystemMaterial.Presets.dialogWindow(dark))
                        }
                    },
                )
                if (!blurred) Box(Modifier.matchParentSize().background(CoTokens.Color.surface.current, shape))
                // 开模糊时 COUI 在内容下方画软件边缘光（EDGE_2 + SHADOW_0，weight 3）
                val stroke = MaterialState.strokeEnabled(LocalContext.current)
                // 窗口内的按钮等控件走软件材质模式（半透明底 + 软件边缘光），与 COUI 对话框一致
                CompositionLocalProvider(LocalCoDrawableMaterial provides true) {
                Column(Modifier.fillMaxWidth().coShadowEdge(ShadowEdge.DIALOG, ShadowEdge.dialogStroke(dark), D.cornerWeight, radius, enabled = blurred && stroke)) {
                    title?.let {
                        BasicText(
                            it,
                            Modifier.fillMaxWidth().padding(start = D.paddingH, end = D.paddingH, top = D.titleTop, bottom = D.titleBottom),
                            style = TextStyle(fontSize = D.titleSize, lineHeight = D.titleLineHeight, lineHeightStyle = CoFullLineHeight, fontWeight = FontWeight(D.titleWeight),
                                color = CoTokens.Color.label1.current, textAlign = TextAlign.Center),
                        )
                    }
                    message?.let {
                        BasicText(
                            it,
                            Modifier.fillMaxWidth().padding(start = D.paddingH, end = D.paddingH, top = if (title == null) D.titleTop else 0.dp, bottom = D.messageBottom),
                            style = TextStyle(fontSize = D.messageSize, lineHeight = D.messageLineHeight, lineHeightStyle = CoFullLineHeight,
                                color = CoTokens.Color.label2.current, textAlign = TextAlign.Center),
                        )
                    }
                    content?.let { body -> Box(Modifier.weight(1f, fill = false)) { body() } }
                    if (buttons.isNotEmpty()) ButtonBar(buttons) { b ->
                        if (!closing && b.enabled && !b.loading) {
                            if (b.dismissOnClick) close { b.onClick(); onDismissRequest() }
                            else b.onClick()
                        }
                    }
                }
                }
            }
        }
    }
}

/** 恰好 2 个按钮时并排，任一文字放不下就竖排；1 或 3 个按钮竖排（COUIButtonBarLayout）。 */
@Composable
private fun ButtonBar(buttons: List<CoDialogButton>, onClick: (CoDialogButton) -> Unit) {
    val items = @Composable {
        buttons.forEach { b ->
            val color = when (b.role) {
                CoDialogButtonRole.Danger -> D.buttonTextDanger.current
                CoDialogButtonRole.Normal -> coThemeColor.primaryText.current // = buttonTextColor（蓝主题下的值）
                CoDialogButtonRole.Recommended -> null
            }
            CoButton(
                b.text, { onClick(b) }, Modifier.fillMaxWidth(),
                type = if (b.role == CoDialogButtonRole.Recommended) CoButtonType.Primary else CoButtonType.Secondary,
                enabled = b.enabled,
                textColor = color,
                loading = b.loading,
            )
        }
    }
    Layout(items, Modifier.padding(start = D.buttonBarH, end = D.buttonBarH, top = D.buttonBarTop, bottom = D.buttonBarBottom)) { measurables, c ->
        val gap = D.buttonGap.roundToPx()
        val half = (c.maxWidth - gap) / 2
        val sideBySide = measurables.size == 2 && measurables.all { it.maxIntrinsicWidth(Constraints.Infinity) <= half }
        if (sideBySide) {
            val ps = measurables.map { it.measure(Constraints.fixedWidth(half)) }
            val h = ps.maxOf { it.height }
            layout(c.maxWidth, h) { ps[0].place(0, 0); ps[1].place(half + gap, 0) }
        } else {
            val ps = measurables.map { it.measure(Constraints(minWidth = c.maxWidth, maxWidth = c.maxWidth)) }
            val h = ps.sumOf { it.height } + gap * (ps.size - 1)
            layout(c.maxWidth, h) { var y = 0; ps.forEach { it.place(0, y); y += it.height + gap } }
        }
    }
}
