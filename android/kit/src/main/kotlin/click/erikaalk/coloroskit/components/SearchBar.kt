package click.erikaalk.coloroskit.components

import android.os.Build
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import click.erikaalk.coloroskit.bridge.SystemMaterial
import click.erikaalk.coloroskit.coThemeColor
import click.erikaalk.coloroskit.material.CoCapsuleShape
import click.erikaalk.coloroskit.material.CoMaterialSurface
import click.erikaalk.coloroskit.tokens.CoTokens
import click.erikaalk.coloroskit.tokens.LocalCoDark
import kotlin.math.roundToInt

private val S = CoTokens.SearchBar

/**
 * ColorOS 17 搜索栏（COUISearchBar，spec 03 §7）。整高 52dp，40dp 材质胶囊（与顶栏按钮同一套 TOP_BAR 预设、CAPSULE_1 描边）。
 *
 * 两个状态：常态是胶囊 + 右侧外部圆钮（[actions]）；点进胶囊进入编辑态，外部钮缩到 0.8 并收起，
 * 右侧“取消”功能键从 0.5 放大进来，弹簧 (0.25, 0.5)。点“取消”清空、收键盘、回常态。
 * [navigation] 是左侧返回键（40dp 圆，距胶囊 10dp），两个状态都在。
 * [shadow] 控制胶囊与按钮的焦散外阴影，见 [CoSearchBarShadow]；默认同系统设置：常态没有，进入编辑态时渐显。
 *
 * 本库不依赖 androidx.activity，系统返回键退出编辑态由应用处理：[onEditingChange] 告诉你当前状态，
 * 编辑中收到返回时调用 [CoSearchBarState.cancel]（或者自己清焦点）。
 */
/**
 * 搜索栏的焦散外阴影（COUISearchBar.updateDropShadow，与顶栏按钮同款：焦散 level2 + 外阴影等级 6）。
 * COUI 默认 [Always]；系统设置的搜索页都调用 setNoShadowInNormalState(true)，即 [EditOnly]（17.0.1.202 浅色真机截图确认）。
 */
enum class CoSearchBarShadow {
    /** 常态和编辑态都有阴影（COUI 默认）。 */
    Always,
    /** 常态没有；进入编辑态时进度过 0.8 后渐显，到 1 时完整（系统设置的做法）。 */
    EditOnly,
    /** 不画阴影。 */
    None,
}

/** 编辑进度 → 阴影强度。[EditOnly] 同 COUISearchBar.remapShadowProgress：≤ 0.8 为 0，之后线性到 1。 */
internal fun coSearchShadowFraction(mode: CoSearchBarShadow, progress: Float): Float = when (mode) {
    CoSearchBarShadow.Always -> 1f
    CoSearchBarShadow.None -> 0f
    CoSearchBarShadow.EditOnly -> ((progress.coerceIn(0f, 1f) - 0.8f) / 0.2f).coerceIn(0f, 1f)
}

@Composable
fun CoSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    hint: String = "搜索",
    cancelText: String = "取消",
    onSearch: (String) -> Unit = {},
    onEditingChange: (Boolean) -> Unit = {},
    navigation: CoBarAction? = null,
    actions: List<CoBarAction> = emptyList(),
    enabled: Boolean = true,
    state: CoSearchBarState = remember { CoSearchBarState() },
    shadow: CoSearchBarShadow = CoSearchBarShadow.EditOnly,
) {
    val c = CoTokens.Color
    val dark = LocalCoDark.current
    val focus = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    val onEditing by rememberUpdatedState(onEditingChange)
    val onQuery by rememberUpdatedState(onQueryChange)
    val progress = remember { Animatable(0f) }
    LaunchedEffect(state.editing) {
        onEditing(state.editing)
        progress.animateTo(if (state.editing) 1f else 0f, (if (state.editing) S.toEdit else S.toNormal).spec())
    }
    state.cancelAction = {
        onQuery("")
        focusManager.clearFocus()
        state.editing = false
    }
    val p = { progress.value }
    // 阴影强度按 1/20 取整：只在进度最后 20% 里重组十几次，材质跟着重设
    val shadowF by remember(shadow) { derivedStateOf { (coSearchShadowFraction(shadow, progress.value) * 20f).roundToInt() / 20f } }
    // 外部圆钮组的自然宽度（含间距），测量时写入。弹簧越过 1 时“取消”的宽度要扣掉圆钮组已经收不掉的那部分，
    // 让尾部总宽 = 圆钮组 × (1 − p) + 取消 × p 在整个过冲段保持线性，同 COUI 按 max/min 宽度插值胶囊（17.0.1.202 真机对照）
    val outerWidth = remember { IntArray(1) }
    val fallback = if (dark) c.fillSolid.current else c.bar.current
    val textColor = if (enabled) c.label1.current else c.label3.current
    val hintColor = if (enabled) c.label2.current else c.label3.current

    Row(
        modifier.fillMaxWidth().height(S.height).padding(horizontal = S.paddingH),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        navigation?.let { BarButton(it, shadow = shadowF); Spacer(Modifier.width(S.buttonGap)) }
        CoMaterialSurface(
            material = { ctx, d -> SystemMaterial.Presets.topBarButton(ctx, d, false, shadowFraction = shadowF) },
            fallbackColor = fallback,
            shape = CoCapsuleShape,
            modifier = Modifier.weight(1f).height(S.capsuleHeight)
                .clickable(remember { MutableInteractionSource() }, indication = null, enabled = enabled) { focus.requestFocus() },
        ) {
            Row(Modifier.fillMaxWidth().align(Alignment.CenterStart).padding(start = S.iconStartGap, end = S.endGap), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(S.iconArea), contentAlignment = Alignment.Center) { CoSearchIcon(hintColor) }
                Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                    if (query.isEmpty()) BasicText(hint, maxLines = 1, style = TextStyle(fontSize = S.textSize, color = hintColor))
                    BasicTextField(
                        query, onQueryChange,
                        Modifier.fillMaxWidth().focusRequester(focus).onFocusChanged { state.editing = it.isFocused },
                        enabled = enabled, singleLine = true,
                        textStyle = TextStyle(fontSize = S.textSize, color = textColor),
                        cursorBrush = SolidColor(coThemeColor.primary.current),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { onSearch(query) }),
                    )
                }
                if (query.isNotEmpty() && enabled) {
                    ClearIcon(
                        c.label2.current,
                        Modifier.padding(horizontal = CoTokens.Input.clearGap).size(CoTokens.Input.clearSize)
                            .clickable(remember { MutableInteractionSource() }, indication = null) { onQueryChange("") }
                            .semantics { contentDescription = "清除"; role = Role.Button },
                    )
                }
            }
        }
        // 外部圆钮：编辑态缩到 0.8 并淡出，占位宽度一起收掉
        if (actions.isEmpty()) outerWidth[0] = 0
        if (actions.isNotEmpty()) Row(
            Modifier.collapse({ 1f - p() }, S.outerScaleEdit, onNaturalWidth = { outerWidth[0] = it }),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            actions.forEach { Spacer(Modifier.width(S.buttonGap)); BarButton(it, shadow = shadowF) }
        }
        // “取消”功能键：顶栏材质胶囊（SearchBarFunctionButton），从 0.5 放大进来
        Box(Modifier.collapse(p, S.functionScaleFrom, S.functionBlurFrom, widthFraction = { w -> coTrailingFraction(p(), outerWidth[0], w) })) {
            Box(Modifier.padding(start = S.buttonGap).widthIn(max = S.functionMaxWidth)) {
                BarButton(
                    CoBarAction(cancelText, onClick = { state.cancel() }, text = cancelText),
                    textStyle = TextStyle(fontSize = S.functionTextSize, fontWeight = FontWeight(S.functionTextWeight)),
                    textPaddingH = S.functionPaddingH,
                    shadow = shadowF,
                )
            }
        }
    }
}

/** 搜索栏的编辑状态。应用拦截系统返回时调 [cancel]。 */
class CoSearchBarState {
    var editing by mutableStateOf(false)
        internal set
    internal var cancelAction: () -> Unit = {}

    /** 退出编辑：清空输入、收键盘、回到常态。 */
    fun cancel() = cancelAction()
}

/**
 * 按进度 [f]（0 收起、1 展开）缩放、淡入，并把占位宽度按同一进度收放；只在布局与绘制阶段读进度，不重组。
 * 弹簧回冲时宽度可以略超，透明度截在 [0, 1]。
 */
/** [blurFromPx] > 0 时入场过程中模糊半径从它降到 0（取消键，COUISearchBar.updateBlurWithAnimationProgress；API 31+）。 */
/** “取消”槽的宽度比例：p ≤ 1 时就是 p；越过 1 时扣掉外部圆钮组（宽 [outer]）已收到 0 后多出的那份，保持尾部总宽线性。 */
internal fun coTrailingFraction(p: Float, outer: Int, cancel: Int): Float =
    if (p <= 1f || outer <= 0 || cancel <= 0) p else (p - (p - 1f) * outer / cancel).coerceAtLeast(0f)

private fun Modifier.collapse(
    f: () -> Float, scaleFrom: Float, blurFromPx: Float = 0f,
    onNaturalWidth: (Int) -> Unit = {}, widthFraction: (Int) -> Float = { f() },
) = this
    .layout { m, c ->
        val pl = m.measure(c.copy(minWidth = 0, maxWidth = Constraints.Infinity))
        onNaturalWidth(pl.width)
        val w = (pl.width * widthFraction(pl.width).coerceAtLeast(0f)).roundToInt().coerceAtMost(c.maxWidth)
        layout(w, pl.height) { pl.placeRelative(0, 0) }
    }
    .graphicsLayer {
        val v = f()
        val s = scaleFrom + (1f - scaleFrom) * v.coerceIn(0f, 1.2f)
        scaleX = s; scaleY = s
        alpha = v.coerceIn(0f, 1f)
        clip = false
        val r = blurFromPx * (1f - v.coerceIn(0f, 1f))
        renderEffect = if (r > 0.5f && Build.VERSION.SDK_INT >= 31) BlurEffect(r, r, TileMode.Decal) else null
    }

/** 搜索图标（24dp 放大镜，线宽 1.8dp）：按常见形状自绘，不含 OPPO 图标资源。 */
@Composable
fun CoSearchIcon(tint: Color) = Canvas(Modifier.size(S.iconSize)) {
    val u = size.minDimension / 24f
    val w = 1.8.dp.toPx()
    drawCircle(tint, radius = 6.5f * u, center = Offset(10.5f * u, 10.5f * u), style = Stroke(w))
    drawLine(tint, Offset(15.4f * u, 15.4f * u), Offset(19.5f * u, 19.5f * u), w, StrokeCap.Round)
}
