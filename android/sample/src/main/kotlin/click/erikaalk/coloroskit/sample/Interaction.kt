package click.erikaalk.coloroskit.sample

import click.erikaalk.coloroskit.components.coScrollBottomPadding

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.dp
import click.erikaalk.coloroskit.CoText
import click.erikaalk.coloroskit.components.CoBackIcon
import click.erikaalk.coloroskit.components.CoBarAction
import click.erikaalk.coloroskit.components.CoBottomSheet
import click.erikaalk.coloroskit.components.CoButton
import click.erikaalk.coloroskit.components.CoCardRow
import click.erikaalk.coloroskit.components.CoContentColumn
import click.erikaalk.coloroskit.components.CoReorderableList
import click.erikaalk.coloroskit.components.CoToastAction
import click.erikaalk.coloroskit.components.CoToastHost
import click.erikaalk.coloroskit.components.CoToastKind
import click.erikaalk.coloroskit.components.CoToastState
import click.erikaalk.coloroskit.components.CoTopBar
import click.erikaalk.coloroskit.tokens.CoTokens
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** 轻提示与拖拽排序的演示（spec 12）。adb 直达：--es page interact */
@Composable
internal fun InteractionScreen(onBack: () -> Unit) {
    val scope = rememberCoroutineScope()
    val toasts = remember { CoToastState() }
    val list = rememberLazyListState()
    var sheet by remember { mutableStateOf(false) }
    var items by remember { mutableStateOf(listOf("城市步行路线", "长跑训练", "周末书单", "咖啡冲煮记录", "旅行清单", "装修报价", "播客笔记", "体检报告", "家庭账本", "读书摘抄", "会议纪要", "健身计划")) }
    val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + CoTokens.TopBar.height
    Box(Modifier.fillMaxSize().background(CoTokens.Color.bgGrouped.current)) {
        CoContentColumn(Modifier.fillMaxHeight()) {
            CoReorderableList(
                items, key = { it }, label = { it }, onReorder = { items = it }, state = list,
                contentPadding = PaddingValues(top = top + 8.dp, bottom = coScrollBottomPadding(spacing = 120.dp)),
            ) { item, reorder ->
                CoCardRow(reorder.position) {
                    CoText(item, Modifier.weight(1f))
                    Box(reorder.handle.size(CoTokens.Drag.handleHit), contentAlignment = Alignment.Center) { Grip() }
                }
            }
        }
        CoTopBar(
            title = "轻提示与排序",
            scrolledPx = { if (list.firstVisibleItemIndex > 0) 1000f else list.firstVisibleItemScrollOffset.toFloat() },
            navigation = CoBarAction("返回", onBack, icon = { CoBackIcon(it) }),
            actions = listOf(CoBarAction("提示", { sheet = true })),
        )
        CoToastHost(toasts, Modifier.align(Alignment.BottomCenter))
    }
    if (sheet) CoBottomSheet(onDismissRequest = { sheet = false }) {
        Column(Modifier.fillMaxWidth().padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            fun ColumnScope.act(block: () -> Unit) = { sheet = false; block() }
            CoButton("普通", act { toasts.show("笔记已恢复至原笔记本") }, Modifier.fillMaxWidth())
            CoButton("带操作", act { toasts.show("已归档 3 篇笔记", action = CoToastAction("撤销") { toasts.show("已撤销") }) }, Modifier.fillMaxWidth())
            CoButton("失败", act { toasts.show("无法连接服务器", "请检查网络或稍后重试", CoToastKind.Error) }, Modifier.fillMaxWidth())
            CoButton("进行中到成功", act { scope.launch { toasts.track("正在同步…", { _: Unit -> "已同步" }, { "同步失败，请稍后重试" }) { delay(1200) } } }, Modifier.fillMaxWidth())
            CoButton("堆叠四条", act { listOf("一", "二", "三", "四").forEach { toasts.show("第${it}条通知", durationMillis = 8000) } }, Modifier.fillMaxWidth())
        }
    }
}

/** 手柄：两列三行圆点。 */
@Composable
private fun Grip() {
    val color = CoTokens.Color.label2.current
    Canvas(Modifier.size(CoTokens.Drag.handle)) {
        val u = size.minDimension / 24f
        for (x in listOf(9f, 15f)) for (y in listOf(6f, 12f, 18f)) drawCircle(color, 1.2f * u, Offset(x * u, y * u))
    }
}
