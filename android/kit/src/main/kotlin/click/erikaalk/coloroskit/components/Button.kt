package click.erikaalk.coloroskit.components

import click.erikaalk.coloroskit.coThemeColor
import click.erikaalk.coloroskit.tokens.LocalCoDark
import click.erikaalk.coloroskit.material.coShadowEdge
import click.erikaalk.coloroskit.material.LocalCoDrawableMaterial
import click.erikaalk.coloroskit.bridge.ShadowEdge
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import click.erikaalk.coloroskit.material.CoCapsuleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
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

enum class CoButtonType { Primary, Secondary, Transparent }
enum class CoButtonSize { Large, Small }

/**
 * ColorOS 17 按钮（COUIButton，spec 05）。胶囊形；材质开启时底色由系统材质提供，关闭时画实色 + 按压遮罩。
 * 跟手动画三单元全开（与 COUIButton 一致）。触控高度照 COUI：大 44dp、小 28dp。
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
) {
    val c = CoTokens.Color
    val primary = coThemeColor.primary.current
    val bg = when (type) {
        CoButtonType.Primary -> if (enabled) primary else primary.copy(alpha = B.disabledAlpha / 255f)
        CoButtonType.Secondary -> if (enabled) B.secondaryBg.current else B.secondaryDisabledBg.current
        CoButtonType.Transparent -> B.transparentBg
    }
    val fg = textColor?.takeIf { enabled } ?: when (type) {
        CoButtonType.Primary -> if (enabled) c.onPrimary.current else B.onPrimaryDisabled.current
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
        .clickable(interaction, indication = null, enabled = enabled, onClick = onClick)
        .semantics { role = Role.Button }
    val content: @Composable BoxScope.() -> Unit = {
        // 材质开启时 COUI 关闭按压遮罩（spec 05）；关闭时遮罩弹簧 (0,0.3)，松手前至少涨到 70%
        if (!materialOn) CoPressMask(interaction, shape, B.pressMask, B.pressMaskMinProgress, Modifier.matchParentSize())
        BasicText(
            text,
            modifier = Modifier.align(Alignment.Center).padding(
                horizontal = if (large) B.largePaddingH else B.smallPaddingH,
                vertical = if (large) B.largePaddingV else B.smallPaddingV,
            ),
            maxLines = if (large) 1 else 2,
            overflow = TextOverflow.Ellipsis,
            style = capped(if (large) B.largeText else B.smallText).copy(color = fg, textAlign = TextAlign.Center),
        )
    }

    if (LocalCoDrawableMaterial.current) {
        // 软件材质模式（对话框等窗口内）：不开视图模糊，画半透明底色，文字之上画软件边缘光（COUIButton.mIsDrawMaterialEffect）
        val blurOn = MaterialState.viewMaterialSupported && materialOn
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

/** 字号跟随系统缩放，但封顶 1.35 倍（COUIChangeTextUtil G4）。 */
@Composable
private fun capped(t: CoTypeStyle): TextStyle {
    val fs = LocalDensity.current.fontScale
    val k = min(1f, B.fontScaleMax / fs)
    fun TextUnit.k() = this * k
    return TextStyle(fontSize = t.size.k(), lineHeight = t.lineHeight.k(), fontWeight = FontWeight(t.weight), lineHeightStyle = CoFullLineHeight)
}
