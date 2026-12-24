package click.erikaalk.coloroskit.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.selectableGroup
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import click.erikaalk.coloroskit.coThemeColor
import click.erikaalk.coloroskit.material.CoPressMask
import androidx.compose.ui.graphics.RectangleShape
import click.erikaalk.coloroskit.tokens.CoTokens

private val Q = CoTokens.Choice

/**
 * 单选圆（coui_btn_radio，spec 04 §1.1）：24dp；选中为主题色实心圆 + 白心，未选中为 1.3dp 描边圆（label3，禁用 label4）。
 * [onClick] 为 null 时只画、不接点击（放在整行可选的行里）。
 */
@Composable
fun CoRadio(selected: Boolean, onClick: (() -> Unit)?, modifier: Modifier = Modifier, enabled: Boolean = true) {
    val c = CoTokens.Color
    val on by animateFloatAsState(if (selected) 1f else 0f, Q.radioSpring.spec(), label = "radio")
    val primary = (if (enabled) coThemeColor.primary else coThemeColor.primaryDisabled).current
    val dot = coThemeColor.onPrimary.current
    val off = if (enabled) c.label3.current else c.label4.current
    val action = if (onClick != null) Modifier.selectable(selected, remember { MutableInteractionSource() }, null, enabled, Role.RadioButton, onClick) else Modifier
    Canvas(modifier.size(Q.radioSize).then(action)) {
        val center = Offset(size.width / 2, size.height / 2)
        if (on < 1f) drawCircle(off.copy(alpha = off.alpha * (1f - on)), Q.radioOffRadius.toPx(), center, style = Stroke(Q.radioStroke.toPx()))
        if (on > 0f) {
            drawCircle(primary.copy(alpha = primary.alpha * on), Q.radioOuter.toPx(), center)
            // 圆心从满圆收到 r6：选中时像实心圆"挖"出中心
            drawCircle(dot.copy(alpha = dot.alpha * on), Q.radioDot.toPx() + (Q.radioOuter - Q.radioDot).toPx() * (1f - on), center)
        }
    }
}

/**
 * 对话框里的单选 / 多选行（coui_select_dialog_singlechoice / multichoice）：标题 16sp medium + 可选摘要 14sp，行尾单选圆或复选框，
 * 左右 24dp、最小高 48dp；整行是一个可选节点，按压只叠蒙层。放在 [CoAlertDialog] 的 content 里用，或直接用 [CoChoiceDialog]。
 */
@Composable
fun CoChoiceItem(
    title: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    summary: String? = null,
    multiple: Boolean = false,
    enabled: Boolean = true,
) {
    val c = CoTokens.Color
    val interaction = remember { MutableInteractionSource() }
    val ring = coFocusIndication(RectangleShape)
    val action = if (multiple) Modifier.toggleable(selected, interaction, ring, enabled, Role.Checkbox) { onClick() }
    else Modifier.selectable(selected, interaction, ring, enabled, Role.RadioButton, onClick)
    Box(modifier.fillMaxWidth().heightIn(min = Q.itemMinHeight).then(action)) {
        CoPressMask(interaction, RectangleShape, CoTokens.List.pressMask, CoTokens.List.pressMaskMinProgress, Modifier.matchParentSize())
        Row(Modifier.fillMaxWidth().padding(horizontal = Q.paddingH), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f).padding(vertical = Q.paddingV)) {
                BasicText(title, maxLines = 2, overflow = TextOverflow.Ellipsis,
                    style = Q.title.toTextStyle().copy(color = if (enabled) c.label1.current else c.label3.current))
                summary?.let {
                    BasicText(it, Modifier.padding(top = Q.summaryTop), style = Q.summary.toTextStyle().copy(color = if (enabled) c.label2.current else c.label3.current))
                }
            }
            Spacer(Modifier.width(Q.textGap))
            Box(Modifier.padding(vertical = Q.paddingV).clearAndSetSemantics {}) {
                if (multiple) CoCheckBox(selected, onCheckedChange = null, enabled = enabled) else CoRadio(selected, null, enabled = enabled)
            }
        }
    }
}

/** 选项。[summary] 是第二行说明。 */
class CoChoice(val title: String, val summary: String? = null, val enabled: Boolean = true)

/**
 * 单选 / 多选对话框（COUIAlertDialogBuilder.setSingleChoiceItems / setMultiChoiceItems）。
 * 单选：[selected] 只有一个下标；点一项即回调 [onSelectionChange]，没有按钮时同时关闭（COUI 单选列表的默认行为）。
 * 多选：点一项切换勾选，用 [buttons] 放"确定"。列表超出时在对话框内滚动。
 */
@Composable
fun CoChoiceDialog(
    onDismissRequest: () -> Unit,
    choices: List<CoChoice>,
    selected: Set<Int>,
    onSelectionChange: (Set<Int>) -> Unit,
    title: String? = null,
    message: String? = null,
    multiple: Boolean = false,
    buttons: List<CoDialogButton> = emptyList(),
    placement: CoDialogPlacement = CoDialogPlacement.Bottom,
) {
    CoAlertDialog(onDismissRequest, title, message, buttons, placement) {
        // 没有按钮栏时列表直接到卡片底，留出按钮栏的底边距
        Column(Modifier.fillMaxWidth().heightIn(max = Q.listMaxHeight).verticalScroll(rememberScrollState()).semantics { selectableGroup() }
            .padding(bottom = if (buttons.isEmpty()) CoTokens.Dialog.buttonBarBottom else 0.dp)) {
            choices.forEachIndexed { i, ch ->
                CoChoiceItem(ch.title, i in selected, summary = ch.summary, multiple = multiple, enabled = ch.enabled, onClick = {
                    if (multiple) onSelectionChange(if (i in selected) selected - i else selected + i)
                    else {
                        onSelectionChange(setOf(i))
                        if (buttons.isEmpty()) onDismissRequest()
                    }
                })
            }
        }
    }
}
