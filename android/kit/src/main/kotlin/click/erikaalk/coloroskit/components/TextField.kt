package click.erikaalk.coloroskit.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import click.erikaalk.coloroskit.coThemeColor
import click.erikaalk.coloroskit.LocalEnhancedReadability
import click.erikaalk.coloroskit.tokens.CoTokens
import kotlinx.coroutines.flow.collectLatest
import kotlin.math.roundToInt

private val I = CoTokens.Input

/**
 * ColorOS 17 输入框（COUIInputView / COUIEditText 下划线式，spec 05 §10）。
 * [label] 单行空着且未聚焦时垂直居中，聚焦或有内容时缩到 10sp 浮到上方（200ms）；聚焦时主题色下划线从左展开（250ms）。
 * 由代码填入内容时光标在末尾，打开就能接着输入。[error] 非空时下划线与提示变错误色、文字横向抖动 450ms、下方显示错误说明。聚焦且有内容时右侧出现清除键。
 */
@Composable
fun CoTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    error: String? = null,
    enabled: Boolean = true,
    singleLine: Boolean = true,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    visualTransformation: VisualTransformation = VisualTransformation.None,
) {
    val c = CoTokens.Color
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val floated = focused || value.isNotEmpty()
    val focusEase = CubicBezierEasing(0f, 0f, 0.1f, 1f)
    val hintEase = CubicBezierEasing(0.3f, 0f, 0.1f, 1f)
    val float by animateFloatAsState(if (floated) 1f else 0f, tween(I.hintDuration, easing = hintEase), label = "hintFloat")
    val focusLine by animateFloatAsState(if (focused) 1f else 0f, tween(I.focusDuration, easing = focusEase), label = "focusLine")
    val errorColor = c.error.current
    val accent by animateColorAsState(if (error != null) errorColor else coThemeColor.primary.current, tween(I.errorColorDuration), label = "accent")
    val hintColor by animateColorAsState(if (error != null) errorColor else c.label2.current, tween(I.errorColorDuration), label = "hint")
    val shake = remember { Animatable(0f) }
    LaunchedEffect(error) {
        if (error != null) shake.animateTo(0f, keyframes {
            durationMillis = I.shakeDuration
            0f at 0; -1f at 83; 0.5f at 216; -0.5f at 333; 0f at 450
        })
    }
    val (shown, onField) = cursorField(value, onValueChange)
    val line = if (enabled) I.line.current else I.lineDisabled.current
    val enhanced = LocalEnhancedReadability.current
    val textColor = if (enabled) c.label1.current else I.textDisabled.current
    // 聚焦期间整块（文字、下划线和错误说明）留在滚动容器的可见区：键盘升起让视口变矮、出现或换了错误说明时都再滚一次。
    // BasicTextField 自己只把光标所在行滚进来，下面的错误说明会留在键盘后面
    val requester = remember { BringIntoViewRequester() }
    val ime = WindowInsets.ime
    val density = LocalDensity.current
    LaunchedEffect(focused, error) {
        if (focused) snapshotFlow { ime.getBottom(density) }.collectLatest { requester.bringIntoView() }
    }

    Column(modifier.bringIntoViewRequester(requester).semantics { if (error != null) this.error(error) }) {
        BasicTextField(
            shown, onField,
            Modifier.fillMaxWidth().offset { IntOffset((shake.value * I.shakeAmplitude.toPx()).roundToInt(), 0) },
            enabled = enabled, singleLine = singleLine, interactionSource = interaction,
            keyboardOptions = keyboardOptions, keyboardActions = keyboardActions, visualTransformation = visualTransformation,
            textStyle = TextStyle(fontSize = I.textSize, color = textColor),
            cursorBrush = SolidColor(accent),
            decorationBox = { inner ->
                Box(Modifier.fillMaxWidth()) {
                    Row(
                        Modifier.fillMaxWidth().padding(top = if (label != null) I.hintTop + I.paddingV else I.paddingV, bottom = I.paddingV)
                            .heightIn(min = I.clearSize),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(Modifier.weight(1f)) { inner() }
                        if (focused && value.isNotEmpty() && enabled) {
                            Spacer(Modifier.width(I.clearGap))
                            ClearIcon(c.label2.current, Modifier.size(I.clearSize).clickable(remember { MutableInteractionSource() }, indication = null) { onValueChange("") }
                                .semantics { contentDescription = "清除" })
                        }
                    }
                    label?.let {
                        val size = lerp(I.textSize, if (enhanced) CoTokens.Readability.Input.hintFloatSize else I.hintFloatSize, float)
                        // 单行从整行中央上浮，多行从第一行上浮。提示不参与输入区域测量。
                        val start = if (singleLine) 0.dp else I.hintTop + I.paddingV
                        val top = lerp(start, I.hintTop - 2.dp, float)
                        val alignment = if (singleLine) BiasAlignment(-1f, -float) else Alignment.TopStart
                        BasicText(it, Modifier.matchParentSize().padding(top = top).wrapContentSize(alignment),
                            style = TextStyle(fontSize = size, color = if (floated) hintColor else c.label2.current),
                            maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            },
        )
        // 下划线：常态 1px；聚焦时 1dp 主题色从左向右展开
        Canvas(Modifier.fillMaxWidth().height(I.lineFocusWidth)) {
            drawLine(if (error != null) errorColor else line, Offset(0f, size.height - 0.5f), Offset(size.width, size.height - 0.5f), 1f)
            if (focusLine > 0f && error == null) drawLine(accent, Offset(0f, size.height / 2), Offset(size.width * focusLine, size.height / 2), size.height)
        }
        error?.let {
            val errorSize = if (enhanced) CoTokens.Readability.Input.errorTextSize else I.errorTextSize
            BasicText(it, Modifier.padding(vertical = I.errorGap), style = TextStyle(fontSize = errorSize, color = errorColor))
        }
    }
}

/**
 * 无框输入框（COUIEditText 的 noLine 背景模式，spec 05 §10）：没有下划线、浮动提示和清除键，适合整块面板只有一句话要写的场合。
 * 空着时在文字位置显示 [placeholder]，字号和正文相同，它同时是读屏念的名字。光标用主题色，由代码填入内容时光标在末尾。
 * [maxLines] 同时限制正文和占位文字的行数。
 */
@Composable
fun CoPlainTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    textStyle: TextStyle = CoTokens.Type.bodyXL.toTextStyle(),
    maxLines: Int = 1,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
) {
    val c = CoTokens.Color
    val (shown, onField) = cursorField(value, onValueChange)
    BasicTextField(
        shown, onField,
        modifier.semantics { contentDescription = placeholder },
        singleLine = maxLines == 1, maxLines = maxLines,
        keyboardOptions = keyboardOptions, keyboardActions = keyboardActions,
        textStyle = textStyle.copy(color = c.label1.current),
        cursorBrush = SolidColor(coThemeColor.primary.current),
        decorationBox = { inner ->
            Box(contentAlignment = Alignment.CenterStart) {
                if (value.isEmpty()) BasicText(placeholder, Modifier.clearAndSetSemantics {}, style = textStyle.copy(color = c.label2.current), maxLines = maxLines, overflow = TextOverflow.Ellipsis)
                inner()
            }
        },
    )
}

/** 光标：由代码填进来的内容，光标放在末尾；调用方没有收下的输入，光标留在原处。 */
@Composable
private fun cursorField(value: String, onValueChange: (String) -> Unit): Pair<TextFieldValue, (TextFieldValue) -> Unit> {
    var field by remember { mutableStateOf(TextFieldValue(value, TextRange(value.length))) }
    var shownText by remember { mutableStateOf(value) }
    val shown = when (value) {
        field.text -> field
        shownText -> field.copy(text = value)
        else -> TextFieldValue(value, TextRange(value.length))
    }
    SideEffect {
        field = shown
        shownText = value
    }
    return shown to {
        val changed = it.text != value
        field = it
        if (changed) onValueChange(it.text)
    }
}

/** 清除键：圆底上一个 ×（自绘）。 */
@Composable
internal fun ClearIcon(color: androidx.compose.ui.graphics.Color, modifier: Modifier) = Canvas(modifier) {
    drawCircle(color.copy(alpha = color.alpha * 0.35f))
    val r = size.minDimension * 0.18f
    val c = center
    val w = 1.5.dp.toPx()
    drawLine(color, Offset(c.x - r, c.y - r), Offset(c.x + r, c.y + r), w, StrokeCap.Round)
    drawLine(color, Offset(c.x + r, c.y - r), Offset(c.x - r, c.y + r), w, StrokeCap.Round)
}
