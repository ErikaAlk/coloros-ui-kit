package click.erikaalk.coloroskit.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.clickable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import click.erikaalk.coloroskit.coThemeColor
import click.erikaalk.coloroskit.tokens.CoTokens

private val AI = CoTokens.AppInfo

/**
 * 关于页头（COUIAppInfoPreference，spec 06 §7）：60dp 图标（16dp 圆角，距顶 42dp）、应用名 20sp、版本号 12sp。
 * 长按版本号复制到剪贴板并弹出"已复制"气泡（COUI 弹出"复制"气泡再 Toast；这里合成一步）。下面接 CoCardGroup 放"版本更新""隐私政策"这类行。
 */
@Composable
fun CoAppInfoHeader(
    name: String,
    version: String,
    modifier: Modifier = Modifier,
    copiedText: String = "已复制",
    icon: @Composable () -> Unit,
) {
    val c = CoTokens.Color
    val ctx = LocalContext.current
    val haptic = LocalHapticFeedback.current
    var copied by remember { mutableStateOf(false) }
    Column(modifier.fillMaxWidth().padding(top = AI.top, bottom = AI.bottom), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(AI.iconSize).clip(RoundedCornerShape(AI.iconRadius))) { icon() }
        BasicText(name, Modifier.padding(top = AI.nameTop).semantics { heading() },
            style = TextStyle(fontSize = AI.nameSize, fontWeight = FontWeight.Medium, color = c.label1.current, textAlign = TextAlign.Center))
        CoToolTip(copiedText, copied, { copied = false }, Modifier.padding(top = AI.versionTop)) {
            BasicText(
                version,
                Modifier.combinedClickable(remember { MutableInteractionSource() }, indication = null, role = Role.Button, onLongClickLabel = "复制", onClick = {}, onLongClick = {
                    (ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(ClipData.newPlainText(name, version))
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    copied = true
                }),
                style = TextStyle(fontSize = AI.versionSize, color = c.label2.current, textAlign = TextAlign.Center),
            )
        }
    }
}

/**
 * 全屏声明页（COUIFullPageStatement，spec 06 §7）：首次启动的用户协议 / 隐私说明。标题 16sp medium 居中；正文 13sp 次级色、左右 24dp，
 * 最高 248dp 可滚动、上下 32dp 渐隐；主按钮 174dp 宽，下面一行退出文字键（16sp，最小高 32dp）。整页铺满，自己处理系统栏 inset。
 * [body] 里的《用户协议》这类链接用 AnnotatedString 的 LinkAnnotation（withLink）给；[content] 是标题上方的插画或图标区。
 */
@Composable
fun CoFullPageStatement(
    title: String,
    confirmText: String,
    onConfirm: () -> Unit,
    exitText: String,
    onExit: () -> Unit,
    body: AnnotatedString,
    modifier: Modifier = Modifier,
    content: (@Composable () -> Unit)? = null,
) {
    val c = CoTokens.Color
    Column(
        modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) { content?.invoke() }
        BasicText(title, Modifier.padding(horizontal = AI.statementPaddingH).semantics { heading() },
            style = TextStyle(fontSize = AI.statementTitleSize, fontWeight = FontWeight.Medium, color = c.label1.current, textAlign = TextAlign.Center))
        Spacer(Modifier.height(AI.statementTitleGap))
        val fade = AI.statementFade
        Box(
            Modifier.fillMaxWidth().heightIn(max = AI.statementBodyMaxHeight)
                .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                .drawWithContent {
                    drawContent()
                    val f = fade.toPx().coerceAtMost(size.height / 2)
                    drawRect(Brush.verticalGradient(0f to Color.Transparent, f / size.height to Color.Black, 1f - f / size.height to Color.Black, 1f to Color.Transparent),
                        blendMode = BlendMode.DstIn)
                }
                .verticalScroll(rememberScrollState())
                .padding(horizontal = AI.statementPaddingH, vertical = fade / 2),
        ) {
            BasicText(body, style = TextStyle(fontSize = AI.statementBodySize, color = c.label2.current))
        }
        Spacer(Modifier.height(AI.statementButtonTop))
        CoButton(confirmText, onConfirm, Modifier.width(AI.statementButtonWidth))
        Box(
            Modifier.padding(bottom = AI.statementButtonBottom).heightIn(min = AI.statementExitMinHeight)
                .clickable(remember { MutableInteractionSource() }, indication = null, role = Role.Button, onClick = onExit),
            contentAlignment = Alignment.Center,
        ) {
            BasicText(exitText, style = TextStyle(fontSize = AI.statementExitSize, fontWeight = FontWeight.Medium, color = coThemeColor.primaryText.current, textAlign = TextAlign.Center))
        }
    }
}
