package click.erikaalk.coloroskit.material

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.toRect
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import click.erikaalk.coloroskit.bridge.SmoothPath
import click.erikaalk.coloroskit.tokens.CoTokens
import kotlin.math.min

/**
 * ColorOS 17 平滑圆角（G2）。[radius] 为 null 时是胶囊（半径 = 短边一半）。
 * ColorOS 上用系统路径，精确一致；其他设备退回普通圆角。
 * ponytail: 非 ColorOS 回退是普通圆角；要更像就移植 COUIShapePath 的连续曲率贝塞尔（系数见 spec 01 §4）。
 */
class CoSmoothShape(
    private val radius: Dp?,
    private val weight: Float,
    private val top: Boolean = true,
    private val bottom: Boolean = true,
) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        // 卡片列表的中间行上下都不圆：直接矩形，不走反射生成路径、也不按任意路径裁剪（一屏里大多是这种行）
        if (!top && !bottom) return Outline.Rectangle(size.toRect())
        val r = radius?.let { with(density) { it.toPx() } }?.coerceAtMost(min(size.width, size.height) / 2) ?: (min(size.width, size.height) / 2)
        val t = if (top) r else 0f
        val b = if (bottom) r else 0f
        val path = if (top && bottom) SmoothPath.roundRect(size.width, size.height, r, weight)
        else SmoothPath.roundRect(size.width, size.height, t, t, b, b, weight)
        path?.let { return Outline.Generic(it.asComposePath()) }
        return Outline.Rounded(RoundRect(0f, 0f, size.width, size.height, CornerRadius(t), CornerRadius(t), CornerRadius(b), CornerRadius(b)))
    }

    override fun equals(other: Any?) =
        other is CoSmoothShape && other.radius == radius && other.weight == weight && other.top == top && other.bottom == bottom
    override fun hashCode() = ((31 * radius.hashCode() + weight.hashCode()) * 31 + top.hashCode()) * 31 + bottom.hashCode()
}

/** 胶囊：系统把"半径 ≥ 短边一半"按全圆处理，权重 1.0。 */
val CoCapsuleShape = CoSmoothShape(null, CoTokens.Radius.weightCapsule)

/** 正圆（附属圆钮、FAB）：权重 2.0。 */
val CoCircleShape = CoSmoothShape(null, CoTokens.Radius.weightCircle)
