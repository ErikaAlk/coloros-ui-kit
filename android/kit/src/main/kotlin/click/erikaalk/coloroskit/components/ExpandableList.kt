package click.erikaalk.coloroskit.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import click.erikaalk.coloroskit.tokens.CoTokens
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription

/** 受控展开分组，标题与展开箭头复用 COUI 列表和 COUIRotateView；子项由调用方提供。 */
@Composable
fun CoExpandableListGroup(
    title: String,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    summary: String? = null,
    enabled: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
) {
    // 标题行在子项完全收起之后才变回独立卡片（Full）：收起途中仍是 Head，和下面正在收起的行连成一张卡
    val visible = androidx.compose.runtime.remember { androidx.compose.animation.core.MutableTransitionState(expanded) }
    visible.targetState = expanded
    val joined = expanded || visible.currentState || !visible.isIdle
    Column(modifier) {
        CoListItem(title, if (joined) CoCardPosition.Head else CoCardPosition.Full,
            Modifier.semantics { stateDescription = coExpandState(expanded) }, summary = summary, enabled = enabled,
            trailing = CoTrailing.Custom { CoExpandArrow(expanded) }, onClick = { onExpandedChange(!expanded) })
        val animation = CoTokens.ExpandableList
        AnimatedVisibility(visible, enter = expandVertically(animation.ease.tween(animation.duration), Alignment.Top),
            exit = shrinkVertically(animation.ease.tween(animation.duration), Alignment.Top)) {
            Column(content = content)
        }
    }
}
