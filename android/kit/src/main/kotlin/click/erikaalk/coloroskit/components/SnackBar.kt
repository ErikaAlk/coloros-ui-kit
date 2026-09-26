package click.erikaalk.coloroskit.components

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import click.erikaalk.coloroskit.coThemeColor
import click.erikaalk.coloroskit.material.CoCapsuleShape
import click.erikaalk.coloroskit.tokens.CoTokens
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

private val N = CoTokens.SnackBar

internal class CoSnack(val text: String, val actionText: String?, val onAction: (() -> Unit)?)

/** Snackbar 的状态：在协程里调 [show]，排队依次显示。 */
@Stable
class CoSnackBarState {
    internal var snack by mutableStateOf<CoSnack?>(null)
    internal var visible by mutableStateOf(false)
    private val mutex = Mutex()

    suspend fun show(text: String, actionText: String? = null, onAction: (() -> Unit)? = null) = mutex.withLock {
        snack = CoSnack(text, actionText, onAction)
        visible = true
        delay(N.duration.toLong())
        visible = false
        delay(300) // 等出场弹簧走完
        // 出场后拿出组合：透明的那条还在的话，它的“撤销”仍能被点到（2026-09-25 拾笺接入时发现）
        snack = null
    }
}

/**
 * ColorOS 17 Snackbar（COUISnackBar，spec 04 §4）。放在页面底部居中（底边距 88dp，另加导航条），不用模糊。
 * 背景 backgroundTop；单行为胶囊，多行圆角 16dp。进场 0.8→1 同时淡入 (0, 0.3)，出场反向 (0, 0.25)。
 */
@Composable
fun CoSnackBarHost(state: CoSnackBarState, modifier: Modifier = Modifier) {
    val snack = state.snack ?: return
    val c = CoTokens.Color
    val p = remember { Animatable(0f) }
    LaunchedEffect(state.visible) { p.animateTo(if (state.visible) 1f else 0f, (if (state.visible) N.enter else N.exit).spec()) }
    var lines by remember(snack) { mutableIntStateOf(1) }
    val shape = if (lines > 1) RoundedCornerShape(N.multiLineRadius) else CoCapsuleShape
    Box(modifier.windowInsetsPadding(WindowInsets.navigationBars).padding(bottom = N.marginBottom, start = 16.dp, end = 16.dp)) {
        Row(
            Modifier
                .graphicsLayer {
                    val s = N.scaleFrom + (1f - N.scaleFrom) * p.value
                    scaleX = s; scaleY = s; alpha = p.value.coerceIn(0f, 1f)
                }
                .shadow(N.shadowElevation, shape, ambientColor = N.shadowColor, spotColor = N.shadowColor)
                .background(N.bg.current, shape)
                .padding(horizontal = N.paddingH, vertical = N.paddingV)
                .semantics { liveRegion = LiveRegionMode.Polite },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BasicText(
                snack.text, Modifier.weight(1f, fill = false),
                style = TextStyle(fontSize = N.textSize, fontWeight = FontWeight(N.textWeight), color = c.label1.current),
                onTextLayout = { lines = it.lineCount },
            )
            snack.actionText?.let {
                Spacer(Modifier.width(16.dp))
                BasicText(
                    it,
                    // 只在显示着的时候能点，点过一次就收起：连点两下不会执行两次
                    Modifier.widthIn(max = N.actionMaxWidth).then(
                        if (!state.visible) Modifier
                        else Modifier.clickable(remember { MutableInteractionSource() }, indication = null) {
                            state.visible = false; snack.onAction?.invoke()
                        },
                    ),
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                    style = TextStyle(fontSize = N.textSize, fontWeight = FontWeight(N.textWeight), color = coThemeColor.primaryText.current),
                )
            }
        }
    }
}

/** 协程里显示一条 Snackbar 的便捷写法（配合 rememberCoroutineScope）。 */
fun kotlinx.coroutines.CoroutineScope.showCoSnackBar(state: CoSnackBarState, text: String, actionText: String? = null, onAction: (() -> Unit)? = null) {
    launch { state.show(text, actionText, onAction) }
}
