package click.erikaalk.coloroskit.material

import android.graphics.RuntimeShader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.unit.Dp
import click.erikaalk.coloroskit.bridge.ShadowEdge

/**
 * 软件材质模式（COUI 的 drawable material）：在对话框、面板、弹出列表这类已经做了窗口级模糊的容器里为 true。
 * 此时里面的控件不再各自开视图模糊，改画半透明底色 + 软件边缘光（COUIButton.mIsDrawMaterialEffect）。
 */
val LocalCoDrawableMaterial = compositionLocalOf { false }

/**
 * COUI 软件边缘光与内发光（COUIShadowEdgeDrawable，spec 02 §5.3）。
 * [above] 为 true 画在内容之上（按钮），否则画在内容之下（对话框、弹出列表、悬浮栏）。
 * [radius] 为 null 时取短边一半（胶囊、圆）。系统描边开关由调用方判断后传 [enabled]；需要 Android 13。
 */
fun Modifier.coShadowEdge(
    style: ShadowEdge.Style,
    stroke: ShadowEdge.Stroke,
    weight: Float,
    radius: Dp? = null,
    enabled: Boolean = true,
    above: Boolean = false,
    topCornersOnly: Boolean = false,
): Modifier = if (!enabled || Build.VERSION.SDK_INT < 33) this else composed {
    val shader = remember { edgeShader() }
    drawWithContent {
        if (above) drawContent()
        val r = radius?.toPx() ?: (minOf(size.width, size.height) / 2f)
        val rb = if (topCornersOnly) 0f else r
        ShadowEdge.apply(shader, size.width, size.height, density, floatArrayOf(r, r, rb, rb), weight, style, stroke)
        drawRect(ShaderBrush(shader))
        if (!above) drawContent()
    }
}

@RequiresApi(33)
private fun edgeShader() = RuntimeShader(ShadowEdge.AGSL)
