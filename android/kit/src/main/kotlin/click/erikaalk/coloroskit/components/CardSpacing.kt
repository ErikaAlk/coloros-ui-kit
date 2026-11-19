package click.erikaalk.coloroskit.components

import android.content.pm.ApplicationInfo
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.compose.LocalLifecycleOwner
import click.erikaalk.coloroskit.tokens.CoTokens
import java.util.WeakHashMap

/**
 * 卡片间距硬约束（全局 DESIGN §6.1「框和框不许贴在一起」）。
 *
 * [CoCard]、[CoCardRow]、[CoListItem] 画出的每一张卡片都会登记自己的位置。布局停稳 300ms 后逐对检查同一页面里的卡片：
 * - 上下相邻的卡片间距至少 `list.cardGapMin`（12dp）。只有同一组里 Head/Middle 接 Middle/Tail 的行可以贴着（这是一张卡）；
 *   两张 Full、Tail 接 Head、Full 接任意一张都必须留空。
 * - 左右并排的卡片间距至少 `list.cardGapSideMin`（8dp）。
 * - 卡片放进 [CoAlertDialog]、[CoChoiceDialog]、[CoBottomSheet] 里也算违规（对话框、面板里不放卡片）。
 * 重叠的卡片（转场中的两页、叠在页面上的浮层）不比较。
 *
 * 可调试的应用默认开启：违规的卡片画红框，并调用 [onViolation]（默认写 error 日志）。示例应用和测试把 [strict] 设成 true，违规直接抛异常。
 * 正式包（不可调试）不做任何检查。
 */
object CoCardSpacing {
    /** null 表示跟随应用是否可调试。 */
    @JvmStatic var enabled: Boolean? = null
    /** true 时违规直接抛 [IllegalStateException]。 */
    @JvmStatic var strict: Boolean = false
    /** 违规回调，[strict] 为 false 时使用。 */
    @JvmStatic var onViolation: (String) -> Unit = { Log.e("CoCardSpacing", it) }

    internal const val SETTLE_MS = 300L
}

/** 对话框、面板的内容区声明自己不能放卡片。 */
internal val LocalCoNoCardZone = androidx.compose.runtime.staticCompositionLocalOf<String?> { null }

internal class CardEntry(val position: CoCardPosition, var rect: Rect = Rect.Zero)

internal class CardRegistry(private val density: Float) {
    val entries = LinkedHashMap<Any, CardEntry>()
    val flagged = mutableStateOf<Set<Any>>(emptySet())
    private val handler = Handler(Looper.getMainLooper())
    private val run = Runnable { check() }

    fun update(key: Any, entry: CardEntry) { entries[key] = entry; schedule() }
    fun remove(key: Any) { if (entries.remove(key) != null) schedule() }
    private fun schedule() { handler.removeCallbacks(run); handler.postDelayed(run, CoCardSpacing.SETTLE_MS) }

    fun check() {
        val (bad, messages) = cardSpacingViolations(entries.mapValues { it.value.position to it.value.rect }, density)
        flagged.value = bad
        messages.forEach { m -> if (CoCardSpacing.strict) throw IllegalStateException(m) else CoCardSpacing.onViolation(m) }
    }

    companion object {
        private val all = WeakHashMap<LifecycleOwner, WeakHashMap<View, CardRegistry>>()
        fun of(owner: LifecycleOwner, view: View, density: Float) =
            all.getOrPut(owner) { WeakHashMap() }.getOrPut(view) { CardRegistry(density) }
    }
}

/**
 * 纯函数：给出每张卡片的位置和窗口坐标（px），返回违规的卡片和描述。单元测试直接调用。
 */
internal fun cardSpacingViolations(cards: Map<out Any, Pair<CoCardPosition, Rect>>, density: Float): Pair<Set<Any>, List<String>> {
    val minV = CoTokens.List.cardGapMin.value * density
    val minH = CoTokens.List.cardGapSideMin.value * density
    val slack = density / 2 // 0.5dp：取整误差
    val list = cards.entries.filter { it.value.second.height >= 1f && it.value.second.width >= 1f }
    val bad = LinkedHashSet<Any>()
    val messages = mutableListOf<String>()
    for (i in list.indices) for (j in i + 1 until list.size) {
        var (ka, a) = list[i].key to list[i].value
        var (kb, b) = list[j].key to list[j].value
        if (a.second.top > b.second.top) { val tk = ka; ka = kb; kb = tk; val t = a; a = b; b = t }
        val gapY = b.second.top - a.second.bottom
        val gapX = maxOf(b.second.left - a.second.right, a.second.left - b.second.right)
        if (gapX < 0f && gapY < -slack) continue // 重叠：不同层或转场中的两页
        val msg = when {
            gapX < 0f -> {
                val sameCard = gapY in -slack..slack &&
                    (a.first == CoCardPosition.Head || a.first == CoCardPosition.Middle) &&
                    (b.first == CoCardPosition.Middle || b.first == CoCardPosition.Tail)
                if (sameCard || gapY >= minV - slack) null
                else "卡片贴在一起（DESIGN §6.1）：${a.first} 卡片下方 ${fmt(gapY / density)}dp 处是 ${b.first} 卡片，" +
                    "独立卡片之间至少留 ${CoTokens.List.cardGapMin.value.toInt()}dp；同一组的行用 CoCardGroup 或 Head/Middle/Tail 拼成一张卡"
            }
            gapY < 0f && gapX < minH - slack -> "卡片左右贴在一起（DESIGN §6.1）：并排卡片间距 ${fmt(gapX / density)}dp，至少 ${CoTokens.List.cardGapSideMin.value.toInt()}dp"
            else -> null
        }
        if (msg != null) { bad += ka; bad += kb; messages += msg }
    }
    return bad to messages
}

private fun fmt(v: Float) = if (v == v.toInt().toFloat()) v.toInt().toString() else "%.1f".format(v)

/** 卡片外观所在的节点挂上它：登记位置、违规时画红框。 */
internal fun Modifier.coCardProbe(position: CoCardPosition): Modifier = composed {
    val ctx = LocalContext.current
    val on = CoCardSpacing.enabled ?: ((ctx.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0)
    if (!on) return@composed this
    val zone = LocalCoNoCardZone.current
    if (zone != null) {
        val msg = "卡片放进了$zone（DESIGN §6.1、§8.1）：对话框、面板里用无卡片的行（CoChoiceItem、分段按钮、输入框），不要用 CoCard、CoListItem、CoCardGroup；面板确实要放卡片分组时传 grouped = true"
        DisposableEffect(Unit) {
            if (CoCardSpacing.strict) throw IllegalStateException(msg) else CoCardSpacing.onViolation(msg)
            onDispose {}
        }
    }
    val owner = LocalLifecycleOwner.current
    val view = LocalView.current
    val density = LocalDensity.current.density
    val registry = remember(owner, view) { CardRegistry.of(owner, view, density) }
    val key = remember { Any() }
    val entry = remember(position) { CardEntry(position) }
    DisposableEffect(registry, key) { onDispose { registry.remove(key) } }
    val red = Color(0xFFFF2D2D)
    this
        .onGloballyPositioned { c ->
            val r = c.boundsInWindow()
            if (r != entry.rect || registry.entries[key] !== entry) { entry.rect = r; registry.update(key, entry) }
        }
        .drawWithContent {
            drawContent()
            if (zone != null || key in registry.flagged.value) drawRect(red, style = Stroke(2.dp(density)))
        }
}

private fun Int.dp(density: Float) = this * density

/** 给对话框、面板的内容区用：里面再出现卡片就报违规。 */
@Composable
internal fun CoNoCardZone(name: String, content: @Composable () -> Unit) {
    androidx.compose.runtime.CompositionLocalProvider(LocalCoNoCardZone provides name, content = content)
}
