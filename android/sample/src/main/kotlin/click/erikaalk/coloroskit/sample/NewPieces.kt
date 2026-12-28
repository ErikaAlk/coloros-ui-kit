package click.erikaalk.coloroskit.sample

import click.erikaalk.coloroskit.motion.CoNavHost
import androidx.compose.foundation.verticalScroll
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.LaunchedEffect
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import click.erikaalk.coloroskit.components.coScrollBottomPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.unit.dp
import click.erikaalk.coloroskit.CoText
import click.erikaalk.coloroskit.components.CoBackIcon
import click.erikaalk.coloroskit.components.CoBarAction
import click.erikaalk.coloroskit.components.CoBubbleGroup
import click.erikaalk.coloroskit.components.CoChatBubble
import click.erikaalk.coloroskit.components.CoChatComposer
import click.erikaalk.coloroskit.components.CoChatReply
import click.erikaalk.coloroskit.components.CoChatDivider
import click.erikaalk.coloroskit.components.CoReaction
import click.erikaalk.coloroskit.components.CoBarButton
import click.erikaalk.coloroskit.components.CoBottomSheet
import click.erikaalk.coloroskit.components.CoChatHeader
import click.erikaalk.coloroskit.components.CoChatMedia
import click.erikaalk.coloroskit.components.CoDownIcon
import click.erikaalk.coloroskit.components.CoMessageAction
import click.erikaalk.coloroskit.components.CoMessageActionPanel
import click.erikaalk.coloroskit.components.CoSearchBar
import click.erikaalk.coloroskit.components.CoSearchBarState
import click.erikaalk.coloroskit.components.CoTabLayout
import click.erikaalk.coloroskit.components.CoTopBar
import kotlinx.coroutines.launch
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Create
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import click.erikaalk.coloroskit.components.CoTypingIndicator
import click.erikaalk.coloroskit.components.coChatGap
import click.erikaalk.coloroskit.tokens.CoTokens

/**
 * 2026-11-16 新增组件的演示：TabLayout、搜索栏、聊天，以及进出这一页用的 COUI 页面转场。
 * adb 直达：am start -n click.erikaalk.coloroskit.sample/.SampleActivity --es page new（或 page chat / ai / scenes / photo）
 */
@Composable
fun SampleRoot(start: String?) {
    val nav = rememberNavController()
    val back = { nav.navigateUp(); Unit }
    CoNavHost(nav, "home") {
        composable("home") { SampleScreen(openNew = { nav.navigate("new") }) }
        composable("new") {
            NewPiecesScreen(onBack = back, openChat = { nav.navigate("chat") }, openScenes = { nav.navigate("scenes") }, openAi = { nav.navigate("ai") },
                openPhoto = { nav.navigate("photo") }, openInteraction = { nav.navigate("interact") })
        }
        composable("interact") { InteractionScreen(onBack = back) }
        composable("photo") { PhotoScreen(onBack = back) }
        composable("ai") { AiScreen(onBack = back) }
        composable("chat") { ChatScreen(onBack = back) }
        composable("scenes") { ScenesScreen(onBack = back) }
    }
    var openedStart by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(start) {
        if (!openedStart && start in listOf("new", "chat", "scenes", "ai", "photo", "interact")) {
            nav.navigate("new")
            if (start != "new") nav.navigate(start!!)
        }
        openedStart = true
    }
}

@Composable
private fun NewPiecesScreen(onBack: () -> Unit, openChat: () -> Unit, openScenes: () -> Unit, openAi: () -> Unit, openPhoto: () -> Unit, openInteraction: () -> Unit) {
    val c = CoTokens.Color
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var tab2 by rememberSaveable { mutableIntStateOf(0) }
    var query by rememberSaveable { mutableStateOf("") }
    val search = remember { CoSearchBarState() }
    BackHandler(search.editing) { search.cancel() }
    val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + CoTokens.TopBar.height
    Box(Modifier.fillMaxSize().background(c.bgGrouped.current)) {
        val scroll = androidx.compose.foundation.rememberScrollState()
        Column(Modifier.fillMaxSize().verticalScroll(scroll).padding(top = top, bottom = coScrollBottomPadding()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            CoSearchBar(
                query, { query = it }, state = search,
                actions = listOf(CoBarAction("新建", {}, icon = { Image(Icons.Filled.Add, null, colorFilter = ColorFilter.tint(it)) })),
            )
            CoText("TabLayout · COUISmall", Modifier.padding(horizontal = 16.dp), style = CoTokens.Type.caption)
            CoTabLayout(listOf("全部", "照片", "视频", "截图"), tab, { tab = it })
            CoText("TabLayout · COUIMiddle，可滚动", Modifier.padding(horizontal = 16.dp), style = CoTokens.Type.caption)
            CoTabLayout(
                listOf("推荐", "关注", "科技", "设计", "摄影", "旅行", "美食", "音乐", "电影", "读书"), tab2, { tab2 = it }, middle = true,
            )
            Spacer(Modifier.height(8.dp))
            Card {
                CoText("流式文本与可折叠的思考过程（模拟模型输出）")
                click.erikaalk.coloroskit.components.CoButton("打开 AI 回答演示", openAi, Modifier.fillMaxWidth())
            }
            Card {
                CoText("轻提示堆叠与拖拽排序")
                click.erikaalk.coloroskit.components.CoButton("打开轻提示与排序演示", openInteraction, Modifier.fillMaxWidth())
            }
            Card {
                CoText("照片从缩略图放大到全屏（相册转场）")
                click.erikaalk.coloroskit.components.CoButton("打开照片转场演示", openPhoto, Modifier.fillMaxWidth())
            }
            Card {
                CoText("聊天（布局交互参考 X 私信，视觉用 COUI）")
                click.erikaalk.coloroskit.components.CoButton("打开聊天演示", openChat, Modifier.fillMaxWidth())
            }
            Card {
                CoText("场景组件：选择对话框、日期时间、左滑、索引、滚动条、下拉刷新、工具栏、关于页")
                click.erikaalk.coloroskit.components.CoButton("打开场景演示", openScenes, Modifier.fillMaxWidth())
            }
        }
        CoTopBar(
            title = "新组件",
            scrolledPx = { scroll.value.toFloat() },
            navigation = CoBarAction("返回", onBack, icon = { CoBackIcon(it) }),
            actions = listOf(CoBarAction("更多", {}, icon = { Image(Icons.Filled.MoreVert, null, colorFilter = ColorFilter.tint(it)) })),
        )
    }
}

private class Msg(val text: String, val mine: Boolean, val meta: String? = null, val reactions: List<CoReaction> = emptyList(), val media: Boolean = false)

private fun vecIcon(v: androidx.compose.ui.graphics.vector.ImageVector): @Composable (androidx.compose.ui.graphics.Color) -> Unit =
    { Image(v, null, Modifier.fillMaxSize(), colorFilter = ColorFilter.tint(it)) }

@Composable
private fun ChatScreen(onBack: () -> Unit) {
    val c = CoTokens.Color
    val msgs = remember {
        mutableStateListOf(
            Msg("周末去看展吗？", false),
            Msg("新开的那个光影展，听说排队要一小时", false),
            Msg("", false, media = true),
            Msg("去！", true),
            Msg("我早上九点能到，先去排队", true, reactions = listOf(CoReaction("👍", 1, mine = false))),
            Msg("🥳🥳🥳", true, "已读"),
            Msg("好，那我带咖啡", false, reactions = listOf(CoReaction("❤️", 2, mine = true), CoReaction("😂", 1, mine = false))),
            Msg("😎", false),
        )
    }
    var text by rememberSaveable { mutableStateOf("") }
    var sheetFor by remember { mutableIntStateOf(-1) }
    var replyTo by remember { mutableStateOf<Msg?>(null) }
    var composerHeight by remember { mutableIntStateOf(0) }
    val bottomPadding = with(LocalDensity.current) { composerHeight.toDp() } + CoTokens.Chat.jumpGap
    val listState = androidx.compose.foundation.lazy.rememberLazyListState()
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + CoTokens.TopBar.height + CoTokens.Chat.headerNameHeight
    Box(Modifier.fillMaxSize().background(c.bg.current)) {
        // 列表铺到屏幕底边、从输入栏和导航栏下面滚过；输入栏自己让出导航栏和键盘（不托底、不加实色遮罩，同 X 私信）
        Box(Modifier.fillMaxSize()) {
            LazyColumn(
                Modifier.fillMaxSize(), state = listState,
                contentPadding = androidx.compose.foundation.layout.PaddingValues(start = 16.dp, end = 16.dp, top = top + 8.dp, bottom = bottomPadding),
            ) {
                item { CoChatDivider("今天") }
                itemsIndexed(msgs) { i, m ->
                    val prev = msgs.getOrNull(i - 1)
                    val next = msgs.getOrNull(i + 1)
                    val samePrev = prev?.mine == m.mine
                    val sameNext = next?.mine == m.mine
                    val group = when {
                        samePrev && sameNext -> CoBubbleGroup.Middle
                        samePrev -> CoBubbleGroup.Last
                        sameNext -> CoBubbleGroup.First
                        else -> CoBubbleGroup.Single
                    }
                    if (i > 0) Spacer(Modifier.height(coChatGap(samePrev)))
                    if (m.media) CoChatMedia(m.mine, onLongPress = { sheetFor = i }) {
                        Box(Modifier.fillMaxWidth().height(200.dp).background(
                            androidx.compose.ui.graphics.Brush.linearGradient(listOf(androidx.compose.ui.graphics.Color(0xFF2193B0), androidx.compose.ui.graphics.Color(0xFF6DD5ED)))))
                    } else CoChatBubble(
                        m.text, m.mine, group = group, meta = m.meta, reactions = m.reactions,
                        onLongPress = { sheetFor = i }, onReply = { replyTo = m },
                    )
                }
                item { Spacer(Modifier.height(12.dp)); CoTypingIndicator() }
            }
            Column(Modifier.align(Alignment.BottomCenter)) {
                // 回到底部：只在往上翻过时出现（同 X）
                if (listState.canScrollForward) Box(Modifier.fillMaxWidth().padding(end = 16.dp), contentAlignment = Alignment.CenterEnd) {
                    click.erikaalk.coloroskit.components.CoChatRoundButton(CoBarAction("回到底部", { scope.launch { listState.animateScrollToItem(msgs.size + 1) } }, icon = { CoDownIcon(it) }))
                }
                CoChatComposer(
                    text, { text = it },
                    modifier = Modifier.onSizeChanged { composerHeight = it.height },
                    onSend = { msgs += Msg(text.trim(), true); text = ""; replyTo = null },
                    attach = CoBarAction("附件", {}, icon = vecIcon(Icons.Filled.Add)),
                    voice = CoBarAction("语音", {}, icon = vecIcon(Icons.Filled.Call)),
                    reply = replyTo?.let { CoChatReply(if (it.mine) "自己" else "小林", if (it.media) "图片" else it.text) { replyTo = null } },
                )
            }
        }
        CoChatHeader(
            name = "小林",
            avatar = { Box(Modifier.fillMaxSize().background(androidx.compose.ui.graphics.Brush.linearGradient(listOf(androidx.compose.ui.graphics.Color(0xFFFC466B), androidx.compose.ui.graphics.Color(0xFF3F5EFB))))) },
            navigation = CoBarAction("返回", onBack, icon = { CoBackIcon(it) }),
            actions = listOf(CoBarAction("更多", {}, icon = vecIcon(Icons.Filled.MoreVert))),
        )
        if (sheetFor >= 0) CoBottomSheet(onDismissRequest = { sheetFor = -1 }, blur = true) {
            val i = sheetFor
            CoMessageActionPanel(
                emojis = listOf("❤️", "👍", "🎉", "🔥", "🤠", "💯", "🤔", "😭", "😂", "👎", "😮"),
                onReact = { e -> msgs.getOrNull(i)?.let { m -> msgs[i] = Msg(m.text, m.mine, m.meta, m.reactions + CoReaction(e, 1, mine = true), m.media) }; sheetFor = -1 },
                onMoreEmoji = {}, moreIcon = vecIcon(Icons.Filled.Add),
                actions = listOf(
                    CoMessageAction("回复", vecIcon(Icons.AutoMirrored.Filled.ArrowBack)) { replyTo = msgs.getOrNull(i); sheetFor = -1 },
                    CoMessageAction("转发", vecIcon(Icons.Filled.Share)) { sheetFor = -1 },
                    CoMessageAction("置顶", vecIcon(Icons.Filled.Star)) { sheetFor = -1 },
                    CoMessageAction("复制", vecIcon(Icons.Filled.Create)) { sheetFor = -1 },
                    CoMessageAction("仅删除我的", vecIcon(Icons.Filled.Delete), danger = true) { msgs.removeAt(i); sheetFor = -1 },
                ),
            )
        }
    }
}
