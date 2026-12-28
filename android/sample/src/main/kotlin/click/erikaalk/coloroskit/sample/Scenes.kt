package click.erikaalk.coloroskit.sample

import click.erikaalk.coloroskit.components.coScrollBottomPadding

import click.erikaalk.coloroskit.components.coScrolledPx
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Star
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.unit.dp
import click.erikaalk.coloroskit.CoText
import click.erikaalk.coloroskit.components.CoAppInfoHeader
import click.erikaalk.coloroskit.components.CoBackIcon
import click.erikaalk.coloroskit.components.CoBarAction
import click.erikaalk.coloroskit.components.CoButton
import click.erikaalk.coloroskit.components.CoButtonSize
import click.erikaalk.coloroskit.components.CoButtonType
import click.erikaalk.coloroskit.components.CoCardPosition
import click.erikaalk.coloroskit.components.CoCardGroup
import click.erikaalk.coloroskit.components.CoCardRow
import click.erikaalk.coloroskit.components.CoTrailing
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import click.erikaalk.coloroskit.components.CoChoice
import click.erikaalk.coloroskit.components.CoChoiceDialog
import click.erikaalk.coloroskit.components.CoDatePicker
import click.erikaalk.coloroskit.components.CoDateTimePicker
import click.erikaalk.coloroskit.components.CoDialogButton
import click.erikaalk.coloroskit.components.CoDialogButtonRole
import click.erikaalk.coloroskit.components.CoExpandArrow
import click.erikaalk.coloroskit.components.CoFloatingToolbar
import click.erikaalk.coloroskit.components.CoFullPageStatement
import click.erikaalk.coloroskit.components.CoIndexBar
import click.erikaalk.coloroskit.components.CoListDetail
import click.erikaalk.coloroskit.components.CoListItem
import click.erikaalk.coloroskit.components.CoPageIndicator
import click.erikaalk.coloroskit.components.CoPullRefresh
import click.erikaalk.coloroskit.components.CoScrollbar
import click.erikaalk.coloroskit.components.CoSwipeAction
import click.erikaalk.coloroskit.components.CoSwipeActions
import click.erikaalk.coloroskit.components.CoTimePicker
import click.erikaalk.coloroskit.components.CoToolbarAction
import click.erikaalk.coloroskit.components.CoTopBar
import click.erikaalk.coloroskit.components.coExpandState
import click.erikaalk.coloroskit.components.coScrollbarAdapter
import click.erikaalk.coloroskit.tokens.CoTokens
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

/**
 * 2026-11-17 补的场景组件：单选 / 多选对话框、日期时间选择器、页面指示点、展开箭头、加载按钮、左滑操作、字母索引、滚动条、
 * 下拉刷新、浮动工具栏、关于页头、全屏声明、列表-详情。adb 直达：am start -n click.erikaalk.coloroskit.sample/.SampleActivity --es page scenes
 */
@Composable
internal fun ScenesScreen(onBack: () -> Unit) {
    val c = CoTokens.Color
    var refreshing by remember { mutableStateOf(false) }
    var single by remember { mutableStateOf(false) }
    var multi by remember { mutableStateOf(false) }
    var singleSel by remember { mutableStateOf(setOf(1)) }
    var multiSel by remember { mutableStateOf(setOf(0, 2)) }
    var date by remember { mutableStateOf(LocalDate.now()) }
    var time by remember { mutableStateOf(LocalTime.of(7, 30)) }
    var dateTime by remember { mutableStateOf(LocalDateTime.now().withSecond(0).withNano(0)) }
    var expanded by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(false) }
    var statement by remember { mutableStateOf(false) }
    var toolbar by remember { mutableStateOf(true) }
    val rows = remember { mutableStateListOf("便签：周末买菜", "便签：会议纪要", "便签：读书笔记", "便签：旅行清单") }
    val scope = rememberCoroutineScope()
    val pager = rememberPagerState { 9 }
    val list = rememberLazyListState()
    val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + CoTokens.TopBar.height

    LaunchedEffect(refreshing) { if (refreshing) { delay(1500); refreshing = false } }
    LaunchedEffect(loading) { if (loading) { delay(2500); loading = false } }

    if (statement) {
        Box(Modifier.fillMaxSize().background(c.bg.current)) {
            CoFullPageStatement(
                "欢迎使用", "同意并继续", { statement = false }, "不同意并退出", { statement = false },
                body = buildAnnotatedString { append("为了向你提供服务，我们需要访问网络与通知。我们会严格保护你的个人信息。".repeat(6)) },
            )
        }
        return
    }

    Box(Modifier.fillMaxSize().background(c.bgGrouped.current)) {
        // 内容滚到顶栏下面，顶栏按滚动距离渐显渐变模糊（DESIGN §8）
        CoPullRefresh(refreshing, { refreshing = true }, Modifier.fillMaxSize(), indicatorTop = top) {
            LazyColumn(state = list, contentPadding = PaddingValues(top = top, bottom = coScrollBottomPadding(spacing = 160.dp)), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                item { CoAppInfoHeader("ColorOS UI Kit", "版本 0.6.0") { Box(Modifier.fillMaxSize().background(CoTokens.Color.primary.current)) } }
                item {
                    Card {
                        CoText("对话框单选 / 多选")
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            CoButton("单选", { single = true }, Modifier.weight(1f), type = CoButtonType.Secondary)
                            CoButton("多选", { multi = true }, Modifier.weight(1f), type = CoButtonType.Secondary)
                        }
                        CoText("已选：单选 $singleSel，多选 $multiSel", style = CoTokens.Type.caption, color = c.label2.current)
                    }
                }
                item {
                    Card {
                        CoText("加载按钮（2.5 秒）")
                        CoButton("提交", { loading = true }, Modifier.fillMaxWidth(), loading = loading)
                        CoButton("重试", { loading = true }, size = CoButtonSize.Small, type = CoButtonType.Secondary, loading = loading)
                    }
                }
                item { Card { CoText("日期选择器"); Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { CoDatePicker(date, { date = it }) } } }
                item { Card { CoText("时间选择器（每 5 分钟）"); CoTimePicker(time, { time = it }, minuteStep = 5) } }
                item { Card { CoText("日期 + 时间"); CoDateTimePicker(dateTime, { dateTime = it }) } }
                item {
                    Card {
                        CoText("页面指示点（9 页）")
                        HorizontalPager(pager, Modifier.fillMaxWidth().height(96.dp)) { p ->
                            Box(Modifier.fillMaxSize().background(c.fill8.current), contentAlignment = Alignment.Center) { CoText("第 ${p + 1} 页") }
                        }
                        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                            CoPageIndicator(9, pager.currentPage, pageOffset = pager.currentPageOffsetFraction, onPageClick = { scope.launch { pager.animateScrollToPage(it) } })
                        }
                    }
                }
                item {
                    CoCardRow(CoCardPosition.Full, onClick = { expanded = !expanded }, cardModifier = Modifier.semantics { stateDescription = coExpandState(expanded) }) {
                        CoText("深度思考", Modifier.weight(1f))
                        CoExpandArrow(expanded)
                    }
                }
                item { Spacer(Modifier.height(4.dp)) }
                items(rows, key = { it }) { r ->
                    CoSwipeActions(
                        listOf(CoSwipeAction("置顶", {}), CoSwipeAction("删除", { rows.remove(r) }, destructive = true)),
                        fastDelete = true, onDelete = { rows.remove(r) },
                    ) {
                        CoListItem(r, CoCardPosition.Full, summary = "左滑露出操作，拉到底直接删除", onClick = {})
                    }
                }
                item {
                    Card {
                        CoText("全屏声明页")
                        CoButton("打开", { statement = true }, Modifier.fillMaxWidth(), type = CoButtonType.Secondary)
                        CoButton(if (toolbar) "隐藏浮动工具栏" else "显示浮动工具栏", { toolbar = !toolbar }, Modifier.fillMaxWidth(), type = CoButtonType.Secondary)
                    }
                }
                item {
                    Box(Modifier.fillMaxWidth().height(240.dp).padding(horizontal = 16.dp).clip(RoundedCornerShape(CoTokens.List.cardRadius))) {
                        CoListDetail(
                            showDetail = true,
                            list = { e -> Box(Modifier.fillMaxSize().background(c.card.current), contentAlignment = Alignment.Center) { CoText(if (e) "主栏（双栏）" else "单栏：只显示详情") } },
                            detail = { e -> Box(Modifier.fillMaxSize().background(c.fill8.current), contentAlignment = Alignment.Center) { CoText(if (e) "详情栏" else "列表-详情：窗口宽 ≥ 600dp 时双栏") } },
                        )
                    }
                }
                // 一组卡片行放在同一个 item 里：LazyColumn 的 spacedBy 会把逐个 item 的行隔开
                item { CoCardGroup { repeat(30) { i -> item("条目 ${i + 1}", trailing = CoTrailing.Arrow, onClick = {}) } } }
            }
        }
        Box(Modifier.fillMaxHeight().padding(top = top).align(Alignment.CenterEnd)) { CoScrollbar(list.coScrollbarAdapter) }
        Box(Modifier.fillMaxHeight().padding(top = top + 120.dp, bottom = 200.dp).align(Alignment.CenterEnd)) { CoIndexBar({ }) }
        CoFloatingToolbar(
            listOf(
                listOf(CoToolbarAction("上一章", {}, icon = vec(Icons.AutoMirrored.Filled.ArrowBack)), CoToolbarAction("目录", {}, icon = vec(Icons.Filled.Menu))),
                listOf(CoToolbarAction("收藏", {}, icon = vec(Icons.Filled.Star)), CoToolbarAction("下一章", {}, icon = vec(Icons.AutoMirrored.Filled.ArrowForward))),
            ),
            Modifier.align(Alignment.BottomCenter), visible = toolbar,
        )
        CoTopBar(title = "场景组件", scrolledPx = { list.coScrolledPx() }, navigation = CoBarAction("返回", onBack, icon = { CoBackIcon(it) }))
    }

    val choices = listOf(CoChoice("跟随系统"), CoChoice("浅色", "白天使用"), CoChoice("深色", "夜间使用"), CoChoice("护眼", enabled = false))
    if (single) CoChoiceDialog({ single = false }, choices, singleSel, { singleSel = it }, title = "外观")
    if (multi) CoChoiceDialog(
        { multi = false }, choices, multiSel, { multiSel = it }, title = "同步内容", multiple = true,
        buttons = listOf(CoDialogButton("取消", CoDialogButtonRole.Normal) {}, CoDialogButton("确定", CoDialogButtonRole.Recommended) {}),
    )
}

private fun vec(v: androidx.compose.ui.graphics.vector.ImageVector): @Composable (androidx.compose.ui.graphics.Color) -> Unit =
    { Image(v, null, Modifier.fillMaxSize(), colorFilter = ColorFilter.tint(it)) }
