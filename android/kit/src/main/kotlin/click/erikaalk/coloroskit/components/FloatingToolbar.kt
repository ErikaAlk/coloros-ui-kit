package click.erikaalk.coloroskit.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import click.erikaalk.coloroskit.bridge.SystemMaterial
import click.erikaalk.coloroskit.material.CoCapsuleShape
import click.erikaalk.coloroskit.material.CoMaterialSurface
import click.erikaalk.coloroskit.material.SpotlightSpec
import click.erikaalk.coloroskit.material.coSpotlight
import click.erikaalk.coloroskit.motion.coTouchMotion
import click.erikaalk.coloroskit.tokens.CoTokens

private val F = CoTokens.FloatingToolbar

/** 浮动工具栏的一项：给 [icon] 是图标项（44×40dp，[label] 作读屏描述），不给就是文字项（16sp medium，宽 52–200dp）。 */
class CoToolbarAction(
    val label: String,
    val onClick: () -> Unit,
    val enabled: Boolean = true,
    val icon: (@Composable (tint: Color) -> Unit)? = null,
)

enum class CoToolbarArrangement { Spread, Packed }

/**
 * 浮动工具栏（COUIBottomFloatingToolbar，spec 03 §3）：非导航的底部操作栏，比如阅读器的上一章 / 目录 / 下一章、相机的模式切换。
 * [groups] 每组是一颗材质胶囊（最多 3 组，每组最多 7 项），胶囊高 44dp，项间距 4dp；组之间至少 16dp，[arrangement] 为 Spread 时两端对齐。
 * 胶囊材质、跟手、光斑与悬浮底栏相同；整栏从底下缩放出现 (0.4, 0.5)、消失 (0, 0.25)，要一直放在组合里用 [visible] 切换。
 * 导航用 [CoFloatingNavigationBar]，多选操作用 [CoFloatingEditToolbar]。
 */
@Composable
fun CoFloatingToolbar(
    groups: List<List<CoToolbarAction>>,
    modifier: Modifier = Modifier,
    visible: Boolean = true,
    arrangement: CoToolbarArrangement = CoToolbarArrangement.Spread,
) {
    val shown by animateFloatAsState(if (visible) 1f else 0f, (if (visible) F.show else F.hide).spec(), label = "toolbar")
    if (!visible && shown <= 0.001f) return
    val c = CoTokens.Color
    Row(
        modifier.fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .heightIn(min = F.minHeight)
            .padding(horizontal = F.marginH),
        horizontalArrangement = if (arrangement == CoToolbarArrangement.Spread && groups.size > 1) Arrangement.SpaceBetween
        else Arrangement.spacedBy(F.groupGap, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        groups.take(3).forEach { group ->
            val items = group.take(7)
            val anyEnabled = items.any { it.enabled }
            CoMaterialSurface(
                material = { ctx, dark -> SystemMaterial.Presets.floatingBar(ctx, dark) },
                fallbackColor = c.bar.current,
                shape = CoCapsuleShape,
                fallbackElevation = CoTokens.Shadow.FallbackLevel2.elevation,
                fallbackShadowColor = CoTokens.Shadow.FallbackLevel2.color,
                modifier = Modifier.height(F.height)
                    .graphicsLayer { scaleX = shown; scaleY = shown; alpha = shown.coerceIn(0f, 1f) }
                    .coTouchMotion(enabled = anyEnabled && visible)
                    .coSpotlight(SpotlightSpec.OpaqueMedium2, CoCapsuleShape, enabled = anyEnabled && visible),
            ) {
                Row(
                    Modifier.align(Alignment.Center).padding(horizontal = (F.height - F.itemHeight) / 2),
                    horizontalArrangement = Arrangement.spacedBy(F.itemGap),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    items.forEach { ToolbarItem(it, visible) }
                }
            }
        }
    }
}

@Composable
private fun ToolbarItem(a: CoToolbarAction, active: Boolean) {
    val c = CoTokens.Color
    val tint = if (a.enabled) c.label1.current else c.label3.current
    val click = Modifier.clickable(remember { MutableInteractionSource() }, indication = null, enabled = a.enabled && active, role = Role.Button, onClick = a.onClick)
    if (a.icon != null) {
        Box(Modifier.widthIn(min = F.itemMinWidth).height(F.itemHeight).then(click).semantics { contentDescription = a.label }, contentAlignment = Alignment.Center) {
            Box(Modifier.size(F.iconSize)) { a.icon.invoke(tint) }
        }
    } else {
        Box(Modifier.widthIn(min = F.textMinWidth, max = F.textMaxWidth).height(F.itemHeight).then(click), contentAlignment = Alignment.Center) {
            BasicText(a.label, Modifier.padding(horizontal = F.textPaddingH), maxLines = 1, overflow = TextOverflow.Ellipsis,
                style = F.text.toTextStyle().copy(color = tint))
        }
    }
}
