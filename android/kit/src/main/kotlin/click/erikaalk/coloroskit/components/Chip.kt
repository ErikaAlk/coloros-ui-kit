package click.erikaalk.coloroskit.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.snap
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import click.erikaalk.coloroskit.coThemeColor
import click.erikaalk.coloroskit.material.CoCapsuleShape
import click.erikaalk.coloroskit.motion.coTouchMotion
import click.erikaalk.coloroskit.tokens.CoTokens

private val C = CoTokens.Chip

/**
 * ColorOS 17 Chip（COUIChip，spec 05 §4）。胶囊；[large] 为可选 / Choice 样式（32dp、14sp），否则默认样式（28dp、12sp）。
 * 选中切换：底色与文字色做弹簧 (0, 0.3)，禁用时瞬切。没有振动。
 */
@Composable
fun CoChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    large: Boolean = true,
    leading: (@Composable (tint: Color) -> Unit)? = null,
) {
    val c = CoTokens.Color
    val bgTarget = when {
        selected && enabled -> coThemeColor.primary.current
        selected -> coThemeColor.primaryDisabled.current
        enabled -> C.bg.current
        else -> C.disabledBg.current
    }
    val fgTarget = when {
        selected && enabled -> coThemeColor.onPrimary.current
        selected -> C.disabledSelectedText.current
        enabled -> C.text.current
        else -> C.disabledText.current
    }
    val spec = if (enabled) C.colorSpring.spec<Color>() else snap()
    val bg by animateColorAsState(bgTarget, spec, label = "chipBg")
    val fg by animateColorAsState(fgTarget, spec, label = "chipFg")
    Box(
        modifier
            .heightIn(min = if (large) C.heightLarge else C.height)
            .widthIn(min = C.minWidth, max = C.maxWidth)
            .coTouchMotion(enabled = enabled)
            .clip(CoCapsuleShape)
            .background(bg)
            .clickable(remember { MutableInteractionSource() }, indication = coFocusIndication(CoCapsuleShape), enabled = enabled, onClick = onClick)
            .semantics { role = Role.Button; this.selected = selected }
            .padding(horizontal = C.paddingH),
        contentAlignment = Alignment.Center,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            // 前置图标〔推：COUIChip 未见图标用法，按行内小标记 16dp、与文字隔 4dp 排〕
            leading?.let {
                Box(Modifier.size(C.iconSize)) { it(fg) }
                Spacer(Modifier.width(C.iconGap))
            }
            BasicText(text, maxLines = 1, overflow = TextOverflow.Ellipsis, style = TextStyle(fontSize = if (large) C.textSizeLarge else C.textSize, color = fg))
        }
    }
}
