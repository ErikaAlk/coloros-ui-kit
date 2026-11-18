package click.erikaalk.coloroskit.sample

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import click.erikaalk.coloroskit.components.CoBackIcon
import click.erikaalk.coloroskit.components.CoBarAction
import click.erikaalk.coloroskit.components.CoButton
import click.erikaalk.coloroskit.components.CoButtonSize
import click.erikaalk.coloroskit.components.CoButtonType
import click.erikaalk.coloroskit.components.CoChatBubble
import click.erikaalk.coloroskit.components.CoStreamingText
import click.erikaalk.coloroskit.components.CoThinkingSection
import click.erikaalk.coloroskit.components.CoTopBar
import click.erikaalk.coloroskit.tokens.CoTokens
import kotlinx.coroutines.delay

/** 模拟模型输出：思考过程和回答都按小片段到达，片段长短不一（2～6 个字），间隔 60～140ms。 */
internal object AiScript {
    const val QUESTION = "从图书馆走到东门，哪条路最快？"
    const val THINK = "用户在图书馆，目标是东门。校内有两条路：沿湖边小路，或者穿过教学楼。" +
        "湖边小路平坦，约 850 米；教学楼那条近 120 米，但要上下两段台阶，下课时人多。" +
        "现在是下午四点，正赶上下课。综合来看湖边小路更稳。"
    const val ANSWER = "建议走湖边小路，步行大约 11 分钟。\n\n出图书馆南门后左转，沿湖边一直走到尽头，看到体育馆再右转就是东门。" +
        "穿教学楼那条路更近一些，但现在正好下课，楼梯上人多，反而更慢。"

    /** 把一段话切成不等长的片段（不切开代理对）。 */
    fun chunks(s: String): List<String> {
        val out = ArrayList<String>()
        var i = 0
        var k = 0
        while (i < s.length) {
            var n = 2 + (k * 7 + 3) % 5
            if (i + n < s.length && Character.isHighSurrogate(s[i + n - 1])) n++
            out += s.substring(i, minOf(s.length, i + n))
            i += n
            k++
        }
        return out
    }

    fun gap(k: Int) = 60L + (k * 37) % 80
}

private enum class Phase { Thinking, Answering, Done, Stopped }

@Composable
internal fun AiScreen(onBack: () -> Unit) {
    val c = CoTokens.Color
    var run by rememberSaveable { mutableIntStateOf(0) }
    var phase by remember(run) { mutableStateOf(Phase.Thinking) }
    var think by remember(run) { mutableStateOf("") }
    var answer by remember(run) { mutableStateOf("") }
    var expanded by rememberSaveable(run) { mutableStateOf(true) }
    var seconds by remember(run) { mutableLongStateOf(0L) }

    LaunchedEffect(run) {
        val t0 = System.currentTimeMillis()
        delay(400)
        for ((k, piece) in AiScript.chunks(AiScript.THINK).withIndex()) {
            if (phase == Phase.Stopped) return@LaunchedEffect
            think += piece
            delay(AiScript.gap(k))
        }
        seconds = (System.currentTimeMillis() - t0 + 999) / 1000
        phase = Phase.Answering
        delay(300)
        for ((k, piece) in AiScript.chunks(AiScript.ANSWER).withIndex()) {
            if (phase == Phase.Stopped) return@LaunchedEffect
            answer += piece
            delay(AiScript.gap(k))
        }
        phase = Phase.Done
    }

    val title = when {
        phase == Phase.Thinking -> "深度思考中…"
        phase == Phase.Stopped && answer.isEmpty() -> "思考已停止"
        else -> "已深度思考（用时 $seconds 秒）"
    }
    val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + CoTokens.TopBar.height
    val bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val scroll = rememberScrollState()
    Box(Modifier.fillMaxSize().background(c.bg.current)) {
        Column(
            Modifier.fillMaxSize().verticalScroll(scroll).padding(start = 16.dp, end = 16.dp, top = top + 8.dp, bottom = bottom + 32.dp),
        ) {
            CoChatBubble(AiScript.QUESTION, mine = true)
            Spacer(Modifier.height(16.dp))
            CoThinkingSection(think, expanded, { expanded = it }, title = title)
            if (answer.isNotEmpty()) {
                Spacer(Modifier.height(12.dp))
                CoStreamingText(answer, Modifier.fillMaxWidth().padding(horizontal = 4.dp))
            }
            Spacer(Modifier.height(24.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val busy = phase == Phase.Thinking || phase == Phase.Answering
                if (busy) CoButton("停止", { phase = Phase.Stopped }, type = CoButtonType.Secondary, size = CoButtonSize.Small)
                else CoButton("重新生成", { run++ }, type = CoButtonType.Secondary, size = CoButtonSize.Small)
            }
        }
        CoTopBar(
            title = "流式文本与思考过程",
            scrolledPx = { scroll.value.toFloat() },
            navigation = CoBarAction("返回", onBack, icon = { CoBackIcon(it) }),
        )
    }
}
