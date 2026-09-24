package click.erikaalk.coloroskit.material

import android.graphics.RuntimeShader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.unit.Dp
import click.erikaalk.coloroskit.bridge.ShadowEdge

/**
 * 窗口类组件（对话框、弹出列表、面板）的边缘光与内发光，画在内容之下。
 * 系统的窗口级模糊不带边缘光，COUI 自己用软件着色器画这一层（COUIShadowEdgeDrawable，spec 02 §4），这里同算法。
 * 只在窗口模糊生效且系统描边开关打开时画（由调用方传 [enabled]）；需要 Android 13。
 */
fun Modifier.coWindowEdge(
    style: ShadowEdge.Style,
    stroke: ShadowEdge.Stroke,
    radius: Dp,
    weight: Float,
    enabled: Boolean = true,
    topCornersOnly: Boolean = false,
): Modifier = if (!enabled || Build.VERSION.SDK_INT < 33) this else composed {
    val shader = remember { edgeShader() }
    drawBehind {
        val r = radius.toPx()
        val rb = if (topCornersOnly) 0f else r
        ShadowEdge.apply(shader, size.width, size.height, density, floatArrayOf(r, r, rb, rb), weight, style, stroke)
        drawRect(ShaderBrush(shader))
    }
}

@RequiresApi(33)
private fun edgeShader() = RuntimeShader(ShadowEdge.AGSL)
