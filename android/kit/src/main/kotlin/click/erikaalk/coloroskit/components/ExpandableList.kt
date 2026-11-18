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
    Column(modifier) {
        CoListItem(title, if (expanded) CoCardPosition.Head else CoCardPosition.Full,
            Modifier.semantics { stateDescription = coExpandState(expanded) }, summary = summary, enabled = enabled,
            trailing = CoTrailing.Custom { CoExpandArrow(expanded) }, onClick = { onExpandedChange(!expanded) })
        val animation = CoTokens.ExpandableList
        AnimatedVisibility(expanded, enter = expandVertically(animation.ease.tween(animation.duration), Alignment.Top),
            exit = shrinkVertically(animation.ease.tween(animation.duration), Alignment.Top)) {
            Column(content = content)
        }
    }
}
