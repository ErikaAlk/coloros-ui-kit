package click.erikaalk.coloroskit.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import click.erikaalk.coloroskit.tokens.CoTokens

private val W = CoTokens.Layout

/** 窗口分级（spec 13 §1）：按窗口或容器宽度判断，不按设备名。 */
enum class CoWindowClass { Compact, Medium, Expanded, Wide }

fun coWindowClass(width: Dp): CoWindowClass = when {
    width >= W.wide -> CoWindowClass.Wide
    width >= W.expanded -> CoWindowClass.Expanded
    width >= W.medium -> CoWindowClass.Medium
    else -> CoWindowClass.Compact
}

/** 页边距：16 / 24 / 40dp。 */
fun coPageMargin(width: Dp): Dp = when (coWindowClass(width)) {
    CoWindowClass.Compact -> W.marginCompact
    CoWindowClass.Medium -> W.marginMedium
    else -> W.marginExpanded
}

/** 栅格列数：4 / 8 / 12。 */
fun coColumns(width: Dp): Int = when (coWindowClass(width)) {
    CoWindowClass.Compact -> W.columnsCompact
    CoWindowClass.Medium -> W.columnsMedium
    else -> W.columnsExpanded
}

/** 按钮宽度（spec 13 §2）：紧凑窗口返回 null（按钮填满所在行），中等 245dp，展开及以上 320dp。 */
fun coButtonWidth(width: Dp): Dp? = when (coWindowClass(width)) {
    CoWindowClass.Compact -> null
    CoWindowClass.Medium -> W.buttonMedium
    else -> W.buttonExpanded
}

/** 属性区能否常驻：宽屏，且扣掉属性区后主内容不少于 480dp。 */
fun coShowsInspector(width: Dp): Boolean = coWindowClass(width) == CoWindowClass.Wide && width - W.inspector >= W.mainMin

/** 内容列：居中，最宽 [max]（设置与详情 720dp、长文 640dp、表格与看板 1440dp）。 */
@Composable
fun CoContentColumn(modifier: Modifier = Modifier, max: Dp = W.contentMax, content: @Composable BoxScope.() -> Unit) {
    Box(modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
        Box(Modifier.widthIn(max = max).fillMaxWidth(), content = content)
    }
}
