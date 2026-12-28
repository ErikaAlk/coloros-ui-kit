package click.erikaalk.coloroskit.sample

import android.graphics.BitmapFactory
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import click.erikaalk.coloroskit.components.CoAdaptiveNavigation
import click.erikaalk.coloroskit.components.CoWindowClass
import click.erikaalk.coloroskit.components.coButtonWidth
import click.erikaalk.coloroskit.components.coPageMargin
import click.erikaalk.coloroskit.components.coWindowClass
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import click.erikaalk.coloroskit.components.coScrolledPx
import click.erikaalk.coloroskit.components.coScrollBottomPadding
import click.erikaalk.coloroskit.components.CoBackIcon
import click.erikaalk.coloroskit.components.CoBarAction
import click.erikaalk.coloroskit.components.CoTopBar
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import click.erikaalk.coloroskit.components.showCoSnackBar
import click.erikaalk.coloroskit.components.CoSnackBarHost
import click.erikaalk.coloroskit.components.CoSnackBarState
import click.erikaalk.coloroskit.components.CoStepper
import click.erikaalk.coloroskit.components.CoToolTip
import click.erikaalk.coloroskit.components.CoNumberPicker
import click.erikaalk.coloroskit.components.CoFloatingButton
import click.erikaalk.coloroskit.components.CoFabItem
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Share
import androidx.compose.foundation.layout.navigationBarsPadding
import click.erikaalk.coloroskit.components.CoRedDot
import click.erikaalk.coloroskit.components.CoCircleProgress
import click.erikaalk.coloroskit.components.CoLoading
import click.erikaalk.coloroskit.components.CoLottieLoading
import click.erikaalk.coloroskit.components.CoProgressBar
import click.erikaalk.coloroskit.components.CoTextField
import androidx.compose.runtime.mutableFloatStateOf
import click.erikaalk.coloroskit.components.CoSeekBar
import click.erikaalk.coloroskit.components.CoSegmentedButton
import click.erikaalk.coloroskit.components.CoChip
import click.erikaalk.coloroskit.components.CoCheckState
import click.erikaalk.coloroskit.components.CoCheckBox
import click.erikaalk.coloroskit.components.CoBottomSheet
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Search
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import click.erikaalk.coloroskit.CoText
import click.erikaalk.coloroskit.CoTheme
import click.erikaalk.coloroskit.components.CoAccessory
import click.erikaalk.coloroskit.components.CoAlertDialog
import click.erikaalk.coloroskit.components.CoCardGroup
import click.erikaalk.coloroskit.components.CoCategoryTitle
import click.erikaalk.coloroskit.components.CoTrailing
import click.erikaalk.coloroskit.components.CoDialogButton
import click.erikaalk.coloroskit.components.CoDialogButtonRole
import click.erikaalk.coloroskit.components.CoDialogPlacement
import click.erikaalk.coloroskit.components.CoMenuItem
import click.erikaalk.coloroskit.components.CoPopupMenu
import click.erikaalk.coloroskit.components.CoButton
import click.erikaalk.coloroskit.components.CoButtonSize
import click.erikaalk.coloroskit.components.CoButtonType
import click.erikaalk.coloroskit.components.CoFloatingNavigationBar
import click.erikaalk.coloroskit.components.CoNavItem
import click.erikaalk.coloroskit.components.CoSwitch
import click.erikaalk.coloroskit.tokens.CoTokens

class SampleActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        // 示例应用对卡片间距用严格模式：框贴在一起直接崩（DESIGN §6.1）
        click.erikaalk.coloroskit.components.CoCardSpacing.strict = true
        // A/B 调试：--ez bg true 时用 adb push 到 files/bg.png 的系统应用截图当背景，和原生组件放在同样内容上比
        val bg = if (intent.getBooleanExtra("bg", false)) BitmapFactory.decodeFile(java.io.File(getExternalFilesDir(null), "bg.png").path)?.asImageBitmap() else null
        setContent { CoTheme { if (bg != null) AbBackdrop(bg) else SampleRoot(intent.getStringExtra("page")) } }
    }
}

private fun icon(on: ImageVector, off: ImageVector): @Composable (Boolean, Color) -> Unit = { selected, tint ->
    Image(if (selected) on else off, null, Modifier.size(24.dp), colorFilter = ColorFilter.tint(tint))
}

private val navItems = listOf(
    CoNavItem("首页", icon = icon(Icons.Rounded.Home, Icons.Outlined.Home)),
    CoNavItem("收藏", icon = icon(Icons.Rounded.Favorite, Icons.Rounded.FavoriteBorder)),
    CoNavItem("我的", icon = icon(Icons.Rounded.Person, Icons.Outlined.Person)),
    CoNavItem("设置", icon = icon(Icons.Rounded.Settings, Icons.Outlined.Settings)),
)

private val swatches = listOf(
    Color(0xFFFF5F6D) to Color(0xFFFFC371), Color(0xFF2193B0) to Color(0xFF6DD5ED), Color(0xFF8E2DE2) to Color(0xFF4A00E0),
    Color(0xFF11998E) to Color(0xFF38EF7D), Color(0xFFFC466B) to Color(0xFF3F5EFB), Color(0xFFF7971E) to Color(0xFFFFD200),
)

@Composable
internal fun SampleScreen(openNew: () -> Unit) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var accessoryStyle by rememberSaveable { mutableStateOf(false) }
    var s1 by rememberSaveable { mutableStateOf(true) }
    var s2 by rememberSaveable { mutableStateOf(false) }
    var dialog by rememberSaveable { mutableStateOf<String?>(null) }
    var menuOpen by rememberSaveable { mutableStateOf(false) }
    var duration by rememberSaveable { mutableIntStateOf(1) }
    var gradual by rememberSaveable { mutableStateOf(true) }
    var sheet by rememberSaveable { mutableIntStateOf(0) }
    var name by rememberSaveable { mutableStateOf("") }
    var code by rememberSaveable { mutableStateOf("") }
    var snooze by rememberSaveable { mutableIntStateOf(3) }
    var tip by rememberSaveable { mutableStateOf(false) }
    var hour by rememberSaveable { mutableIntStateOf(7) }
    var minute by rememberSaveable { mutableIntStateOf(30) }
    var fabOpen by rememberSaveable { mutableStateOf(false) }
    val snack = remember { CoSnackBarState() }
    val snackScope = rememberCoroutineScope()
    var check1 by rememberSaveable { mutableStateOf(true) }
    var chip by rememberSaveable { mutableIntStateOf(0) }
    var segment by rememberSaveable { mutableIntStateOf(1) }
    var segment2 by rememberSaveable { mutableIntStateOf(0) }
    var seek by rememberSaveable { mutableFloatStateOf(0.4f) }
    val durations = listOf("1 分钟", "5 分钟", "10 分钟", "15 分钟", "20 分钟", "30 分钟")
    val c = CoTokens.Color

    val navList = if (accessoryStyle) navItems.take(3) else navItems
    val selected = tab.coerceAtMost(navList.lastIndex)
    // 一级导航按窗口宽度换（spec 13 §1）：手机悬浮底栏，中等窗口竖栏，平板横竖屏与电脑侧栏
    CoAdaptiveNavigation(
        navList, selected, { tab = it },
        Modifier.background(c.bgGrouped.current),
        compactBar = {
            CoFloatingNavigationBar(
                items = navList,
                selectedIndex = selected,
                onSelect = { tab = it },
                modifier = Modifier.align(Alignment.BottomCenter),
                startAccessory = if (accessoryStyle) CoAccessory("菜单", {}) { Image(Icons.Filled.Menu, null, colorFilter = ColorFilter.tint(it)) } else null,
                endAccessory = if (accessoryStyle) CoAccessory("搜索", {}) { Image(Icons.Filled.Search, null, colorFilter = ColorFilter.tint(it)) } else null,
            )
        },
    ) { width ->
        val compact = coWindowClass(width) == CoWindowClass.Compact
        // 按钮定宽（spec 13 §2）：手机填满卡片，中等 245dp、展开 320dp
        val wide = coButtonWidth(width)?.let { Modifier.width(it) } ?: Modifier.fillMaxWidth()
        val listState = rememberLazyListState()
        // 卡片自带左右页边距，顶栏与卡片左缘对齐。
        val card = CoTokens.List.cardMarginH
        val gutter = coPageMargin(width) - card
        val columnWidth = CoTokens.Layout.contentMax + card * 2
        val column = Modifier.align(Alignment.TopCenter).padding(horizontal = gutter)
            .widthIn(max = columnWidth).fillMaxWidth()
        SampleHomeList(listState, gutter, columnWidth, bottom = coScrollBottomPadding(
            floatingNavigation = compact, spacing = if (compact) 80.dp else 96.dp,
        )) {
            item {
                Card {
                    CoText("2026-11 新组件：TabLayout、搜索栏、聊天、页面转场")
                    CoButton("打开", openNew, wide, type = CoButtonType.Secondary)
                }
            }
            item {
                Card {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CoText("附属圆钮样式（相册）", Modifier.weight(1f))
                        CoSwitch(accessoryStyle, { accessoryStyle = it })
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CoText("开关", Modifier.weight(1f))
                        CoSwitch(s1, { s1 = it })
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CoText("另一个开关", Modifier.weight(1f))
                        CoSwitch(s2, { s2 = it })
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CoText("禁用（开 / 关）", Modifier.weight(1f), color = c.label3.current)
                        CoSwitch(true, null, enabled = false)
                        Spacer(Modifier.size(12.dp))
                        CoSwitch(false, null, enabled = false)
                    }
                }
            }
            item {
                Card {
                    CoButton("主按钮", {}, wide)
                    CoButton("次按钮", {}, wide, type = CoButtonType.Secondary)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CoButton("小按钮", {}, size = CoButtonSize.Small)
                        CoButton("小次按钮", {}, type = CoButtonType.Secondary, size = CoButtonSize.Small)
                        CoButton("禁用", {}, size = CoButtonSize.Small, enabled = false)
                    }
                }
            }
            item {
                Card {
                    CoButton("底部对话框", { dialog = "bottom" }, wide, type = CoButtonType.Secondary)
                    CoButton("居中对话框", { dialog = "center" }, wide, type = CoButtonType.Secondary)
                    CoButton("面板", { sheet = 1 }, wide, type = CoButtonType.Secondary)
                    CoButton("模糊面板", { sheet = 2 }, wide, type = CoButtonType.Secondary)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CoText("响铃时长", Modifier.weight(1f))
                        Box {
                            CoText(durations[duration], Modifier.clickable { menuOpen = true }, color = c.label2.current)
                            CoPopupMenu(menuOpen, { menuOpen = false }, durations.mapIndexed { i, t -> CoMenuItem(t, checked = i == duration) { duration = i } })
                        }
                    }
                }
            }
            item {
                Card {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        CoCheckBox(check1, { check1 = it })
                        CoCheckBox(CoCheckState.Partial, {})
                        CoCheckBox(true, null, enabled = false)
                        CoCheckBox(false, null, enabled = false)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("全部", "闹钟", "计时", "禁用").forEachIndexed { i, t ->
                            CoChip(t, chip == i, { chip = i }, enabled = i != 3)
                        }
                    }
                    CoSegmentedButton(listOf("日", "周", "月"), segment, { segment = it }, Modifier.fillMaxWidth())
                    CoSegmentedButton(listOf("全部", "进行中", "已完成的闹钟"), segment2, { segment2 = it })
                    CoSeekBar(seek, { seek = it })
                }
            }
            item {
                Card {
                    CoTextField(name, { name = it }, label = "闹钟名称")
                    CoTextField(code, { code = it }, label = "验证码", error = if (code.isNotEmpty() && code.length < 4) "至少 4 位" else null)
                    CoProgressBar(seek)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        CoLoading(); CoLoading(large = true); CoCircleProgress(seek, large = true)
                        CoLottieLoading("loading/light.json", "loading/dark.json")
                        CoRedDot(); CoRedDot(3); CoRedDot(42); CoRedDot(1200)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CoText("贪睡次数", Modifier.weight(1f))
                        CoStepper(snooze, { snooze = it }, min = 0, max = 10)
                    }
                    CoButton("显示 Snackbar", { snackScope.showCoSnackBar(snack, "已删除 1 个闹钟", "撤销") {} }, wide, type = CoButtonType.Secondary)
                }
            }
            item {
                Card {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CoText("气泡提示", Modifier.weight(1f))
                        CoToolTip("长按卡片可以拖动排序", tip, { tip = false }) {
                            CoButton("显示", { tip = true }, type = CoButtonType.Secondary, size = CoButtonSize.Small)
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CoNumberPicker(hour, { hour = it }, 0..23, Modifier.weight(1f), wrap = true, format = { "%02d".format(it) })
                        CoNumberPicker(minute, { minute = it }, 0..59, Modifier.weight(1f), wrap = true, format = { "%02d".format(it) })
                    }
                }
            }
            item {
                Column {
                    CoCategoryTitle("闹钟")
                    CoCardGroup {
                        item("响铃时长", trailing = CoTrailing.Menu(durations[duration])) { menuOpen = true }
                        item("默认铃声", trailing = CoTrailing.Status("Cloudscape")) {}
                        item("铃声渐响", summary = "闹钟响铃时逐渐增大至设定音量", trailing = CoTrailing.Switch(gradual) { gradual = it })
                        item("日期和时间", summary = "系统时间、双时钟", trailing = CoTrailing.Arrow) {}
                    }
                }
            }
            items(swatches.size * 3) { i ->
                val (a, b) = swatches[i % swatches.size]
                Box(
                    Modifier.padding(horizontal = 16.dp).fillMaxWidth().height(120.dp).clip(RoundedCornerShape(20.dp)).background(Brush.linearGradient(listOf(a, b))),
                    contentAlignment = Alignment.Center,
                ) {
                    if (i % 3 == 1) CoButton("透明按钮", {}, type = CoButtonType.Transparent)
                    else CoText("卡片 ${i + 1}", Modifier.align(Alignment.BottomStart).padding(16.dp), CoTokens.Type.headlineM, Color.White)
                }
            }
        }
        CoTopBar(
            title = navItems[tab].label,
            navigation = CoBarAction("返回", {}, icon = { CoBackIcon(it) }),
            actions = listOf(CoBarAction("更多", {}, icon = { Image(Icons.Filled.MoreVert, null, colorFilter = ColorFilter.tint(it)) })),
            modifier = column,
            scrolledPx = { listState.coScrolledPx() },
            largeTitle = true,
            snap = listState,
        )
        CoFloatingButton(
            onClick = { fabOpen = !fabOpen },
            // 手机上停在悬浮底栏上方；竖栏、侧栏布局没有底栏，按页边距贴右下
            modifier = Modifier.align(Alignment.BottomEnd).navigationBarsPadding().padding(end = coPageMargin(width), bottom = if (compact) 88.dp else coPageMargin(width)),
            items = listOf(
                CoFabItem("新建闹钟", { Image(Icons.Filled.Edit, null, colorFilter = ColorFilter.tint(it)) }) { fabOpen = false },
                CoFabItem("分享", { Image(Icons.Filled.Share, null, colorFilter = ColorFilter.tint(it)) }) { fabOpen = false },
            ),
            expanded = fabOpen,
        )
        dialog?.let { kind ->
            CoAlertDialog(
                onDismissRequest = { dialog = null },
                title = "删除这条闹钟？",
                message = "删除后无法恢复。",
                placement = if (kind == "center") CoDialogPlacement.Center else CoDialogPlacement.Bottom,
                buttons = listOf(
                    CoDialogButton("删除", CoDialogButtonRole.Danger) {},
                    CoDialogButton("取消") {},
                ),
            )
        }
        if (sheet != 0) CoBottomSheet(onDismissRequest = { sheet = 0 }, blur = sheet == 2, grouped = true) {
            CoText("设置闹钟", Modifier.align(Alignment.CenterHorizontally).padding(bottom = 16.dp), style = CoTokens.Type.headlineS)
            CoCardGroup {
                item("响铃时长", trailing = CoTrailing.Menu(durations[duration])) {}
                item("铃声渐响", summary = "闹钟响铃时逐渐增大至设定音量", trailing = CoTrailing.Switch(gradual) { gradual = it })
            }
            Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CoButton("取消", { sheet = 0 }, Modifier.weight(1f), type = CoButtonType.Secondary)
                CoButton("完成", { sheet = 0 }, Modifier.weight(1f))
            }
        }
        CoSnackBarHost(snack, Modifier.align(Alignment.BottomCenter))
    }
}

@Composable
private fun SampleHomeList(
    state: LazyListState,
    gutter: Dp,
    columnWidth: Dp,
    bottom: Dp,
    content: LazyListScope.() -> Unit,
) {
    // 留白属于列表的触摸区域，内容用内边距保持居中和限宽。
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val horizontal = maxOf(gutter, (maxWidth - columnWidth) / 2)
        LazyColumn(
            Modifier.fillMaxSize().imePadding(),
            state = state,
            contentPadding = PaddingValues(
                start = horizontal,
                end = horizontal,
                top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + CoTokens.TopBar.largeTitleHeight + 8.dp,
                bottom = bottom,
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            content = content,
        )
    }
}

@Composable
private fun AbBackdrop(bg: ImageBitmap) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    Box(Modifier.fillMaxSize().background(Color.Black)) {
        Image(bg, null, Modifier.fillMaxSize(), contentScale = ContentScale.FillWidth, alignment = Alignment.BottomCenter)
        CoFloatingNavigationBar(navItems, tab, { tab = it }, Modifier.align(Alignment.BottomCenter))
    }
}

@Composable
internal fun Card(content: @Composable () -> Unit) {
    click.erikaalk.coloroskit.components.CoCard {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) { content() }
    }
}
