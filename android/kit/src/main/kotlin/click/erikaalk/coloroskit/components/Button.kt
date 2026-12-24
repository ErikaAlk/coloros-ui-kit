package click.erikaalk.coloroskit.components

import click.erikaalk.coloroskit.coThemeColor
import click.erikaalk.coloroskit.tokens.LocalCoDark
import click.erikaalk.coloroskit.material.coShadowEdge
import click.erikaalk.coloroskit.material.LocalCoDrawableMaterial
import click.erikaalk.coloroskit.material.LocalCoWindowBlurred
import click.erikaalk.coloroskit.bridge.ShadowEdge
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import click.erikaalk.coloroskit.material.CoCapsuleShape
import click.erikaalk.coloroskit.material.CoCircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import click.erikaalk.coloroskit.bridge.MaterialState
import click.erikaalk.coloroskit.bridge.SystemMaterial
import click.erikaalk.coloroskit.material.CoMaterialSurface
import click.erikaalk.coloroskit.material.CoPressMask
import click.erikaalk.coloroskit.material.SpotlightSpec
import click.erikaalk.coloroskit.material.coSpotlight
import click.erikaalk.coloroskit.motion.coTouchMotion
import click.erikaalk.coloroskit.tokens.CoFullLineHeight
import click.erikaalk.coloroskit.tokens.CoTokens
import click.erikaalk.coloroskit.tokens.CoTypeStyle
import kotlin.math.min

private val B = CoTokens.Button
private val CL = CoTokens.LoadingButton

enum class CoButtonType { Primary, Secondary, Transparent }
enum class CoButtonSize { Large, Small }

/**
 * ColorOS 17 按钮（COUIButton，spec 05）。胶囊形；材质开启时底色由系统材质提供，关闭时画实色 + 按压遮罩。
 * 跟手动画三单元全开（与 COUIButton 一致）。触控高度照 COUI：大 44dp、小 28dp。
 * [loading] 为 true 时是加载按钮（COUILoadingButton）：大按钮显示"文字 + 逐点明暗的省略号"，小按钮只显示 3 个点；加载中不接点击，
 * 读屏状态为"正在加载"（COUI 加载时清空文字、不给替代描述，这里补上）。
 */
@Composable
fun CoButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    type: CoButtonType = CoButtonType.Primary,
    size: CoButtonSize = CoButtonSize.Large,
    enabled: Boolean = true,
    textColor: Color? = null,
    loading: Boolean = false,
) {
    val c = CoTokens.Color
    val primary = coThemeColor.primary.current
    val bg = when (type) {
        CoButtonType.Primary -> if (enabled) primary else primary.copy(alpha = B.disabledAlpha / 255f)
        CoButtonType.Secondary -> if (enabled) B.secondaryBg.current else B.secondaryDisabledBg.current
        CoButtonType.Transparent -> B.transparentBg
    }
    val fg = textColor?.takeIf { enabled } ?: when (type) {
        CoButtonType.Primary -> if (enabled) coThemeColor.onPrimary.current else B.onPrimaryDisabled.current
        CoButtonType.Secondary -> if (enabled) c.label1.current else B.secondaryTextDisabled.current
        CoButtonType.Transparent -> if (enabled) Color.White else B.transparentTextDisabled
    }
    val spot = when (type) {
        CoButtonType.Primary -> SpotlightSpec.OpaqueMedium1
        CoButtonType.Secondary -> SpotlightSpec.OpaqueMedium2
        CoButtonType.Transparent -> SpotlightSpec.TransparentMedium1
    }
    val large = size == CoButtonSize.Large
    val shape = CoCapsuleShape
    val interaction = remember { MutableInteractionSource() }
    val ctx = LocalContext.current
    val materialOn = MaterialState.blurEnabled(ctx)
    val touch = modifier
        .heightIn(min = if (large) B.largeHeight else B.smallHeight)
        .widthIn(min = if (large) B.largeMinWidth else B.smallMinWidth)
        .coTouchMotion(enabled = enabled)
        .coSpotlight(spot, shape, enabled = enabled)
        .clickable(interaction, indication = coFocusIndication(shape), enabled = enabled && !loading, onClick = onClick)
        .semantics { role = Role.Button; if (loading) stateDescription = "正在加载" }
    val content: @Composable BoxScope.() -> Unit = {
        // 材质开启时 COUI 关闭按压遮罩（spec 05）；关闭时遮罩弹簧 (0,0.3)，松手前至少涨到 70%
        if (!materialOn) CoPressMask(interaction, shape, B.pressMask, B.pressMaskMinProgress, Modifier.matchParentSize())
        val pad = Modifier.align(Alignment.Center).padding(
            horizontal = if (large) B.largePaddingH else B.smallPaddingH,
            vertical = if (large) B.largePaddingV else B.smallPaddingV,
        )
        val style = capped(if (large) B.largeText else B.smallText).copy(color = fg, textAlign = TextAlign.Center)
        if (!loading) BasicText(text, modifier = pad, maxLines = if (large) 1 else 2, overflow = TextOverflow.Ellipsis, style = style)
        else {
            val t = rememberInfiniteTransition(label = "loading")
            val ms by t.animateFloat(0f, CL.cycle.toFloat(), infiniteRepeatable(tween(CL.cycle, easing = LinearEasing)), label = "dots")
            if (large) {
                // 文字 + 三个逐点明暗的句点，与文字同基线
                val dots = buildAnnotatedString {
                    append(text)
                    for (i in 0 until 3) withStyle(SpanStyle(color = fg.copy(alpha = fg.alpha * loadingDotAlpha(ms - i * CL.stagger)))) { append('.') }
                }
                BasicText(dots, modifier = pad, maxLines = 1, overflow = TextOverflow.Ellipsis, style = style)
            } else {
                Canvas(pad.size(CL.dotRadius * 6 + CL.dotGap * 2, CL.dotRadius * 2)) {
                    val r = CL.dotRadius.toPx()
                    for (i in 0 until 3) {
                        drawCircle(fg.copy(alpha = fg.alpha * loadingDotAlpha(ms - i * CL.stagger)), r, Offset(r + i * (2 * r + CL.dotGap.toPx()), r))
                    }
                }
            }
        }
    }

    if (LocalCoDrawableMaterial.current) {
        // 软件材质模式（对话框等窗口内）：不开视图模糊，画半透明底色，文字之上画软件边缘光（COUIButton.mIsDrawMaterialEffect）
        val windowBlurred = LocalCoWindowBlurred.current // 单独读取：材质重新开启时靠它触发重组
        val blurOn = MaterialState.viewMaterialSupported && materialOn && windowBlurred
        val fill = if (!blurOn || !enabled) bg else when (type) {
            CoButtonType.Primary -> primary
            CoButtonType.Secondary -> B.drawableSecondaryBg.current
            CoButtonType.Transparent -> B.drawableTransparentBg.current
        }
        Box(
            touch.clip(shape).background(fill)
                .coShadowEdge(ShadowEdge.CAPSULE, ShadowEdge.buttonStroke(type.ordinal, enabled, LocalCoDark.current), weight = 1f,
                    enabled = blurOn && MaterialState.strokeEnabled(ctx), above = true),
            content = content,
        )
        return
    }

    CoMaterialSurface(
        material = { ctx, dark ->
            when (type) {
                CoButtonType.Primary -> SystemMaterial.Presets.primaryButton(ctx, dark, primary.toArgb(), enabled)
                CoButtonType.Secondary -> SystemMaterial.Presets.secondaryButton(ctx, dark, enabled)
                CoButtonType.Transparent -> SystemMaterial.Presets.transparentButton(ctx, dark, enabled)
            }
        },
        fallbackColor = bg,
        shape = shape,
        modifier = touch,
        content = content,
    )
}

/**
 * 圆形主按钮：主题色圆底加一个图标，直径与大按钮等高（44dp），排在输入内容右侧，整块界面只放一个。外观同悬浮按钮，不带阴影。
 * [onLongClick] 是同一个动作的快捷变体，要给出 [onLongClickLabel]，读屏会念出来。
 */
@Composable
fun CoCircleButton(
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onLongClickLabel: String? = null,
    onLongClick: (() -> Unit)? = null,
    icon: @Composable (tint: Color) -> Unit,
) {
    val primary = coThemeColor.primary.current
    val interaction = remember { MutableInteractionSource() }
    CoMaterialSurface(
        material = { ctx, dark -> SystemMaterial.Presets.fab(ctx, dark, primary.toArgb(), enabled, false) },
        fallbackColor = if (enabled) primary else primary.copy(alpha = B.disabledAlpha / 255f),
        shape = CoCircleShape,
        modifier = modifier
            .size(B.largeHeight)
            .coTouchMotion(enabled = enabled)
            .combinedClickable(interaction, indication = coFocusIndication(CoCircleShape), enabled = enabled, onLongClickLabel = onLongClickLabel, onLongClick = onLongClick, onClick = onClick)
            .semantics { role = Role.Button; this.contentDescription = contentDescription },
    ) {
        if (!MaterialState.blurEnabled(LocalContext.current)) CoPressMask(interaction, CoCircleShape, B.pressMask, B.pressMaskMinProgress, Modifier.matchParentSize())
        Box(Modifier.align(Alignment.Center)) { icon(if (enabled) coThemeColor.onPrimary.current else B.onPrimaryDisabled.current) }
    }
}

/**
 * 加载按钮每个点在周期内 [ms] 时刻的不透明度（COUILoadingButton）：0.2→0.5（133ms）→1（67ms），467ms 起 1→0.5（67ms）→0.2（133ms），线性。
 * [ms] 可以是负数（后面的点错开 333 / 666ms），按周期取模。
 */
internal fun loadingDotAlpha(ms: Float): Float {
    val t = ms.mod(CL.cycle.toFloat())
    val r1 = CL.rise1.toFloat(); val r2 = CL.rise2.toFloat(); val f = CL.fallStart.toFloat()
    val lo = CL.alphaLow; val mid = CL.alphaMid
    return when {
        t < r1 -> lo + (mid - lo) * t / r1
        t < r1 + r2 -> mid + (1f - mid) * (t - r1) / r2
        t < f -> 1f
        t < f + r2 -> 1f - (1f - mid) * (t - f) / r2
        t < f + r2 + r1 -> mid - (mid - lo) * (t - f - r2) / r1
        else -> lo
    }
}

/** 字号跟随系统缩放，但封顶 1.35 倍（COUIChangeTextUtil G4）。 */
@Composable
private fun capped(t: CoTypeStyle): TextStyle {
    val fs = LocalDensity.current.fontScale
    val k = min(1f, B.fontScaleMax / fs)
    fun TextUnit.k() = this * k
    return TextStyle(fontSize = t.size.k(), lineHeight = t.lineHeight.k(), fontWeight = FontWeight(t.weight), lineHeightStyle = CoFullLineHeight)
}
