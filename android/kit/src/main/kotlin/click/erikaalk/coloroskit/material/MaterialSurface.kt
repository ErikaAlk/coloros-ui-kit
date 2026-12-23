package click.erikaalk.coloroskit.material

import android.content.Context
import android.view.View
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import click.erikaalk.coloroskit.bridge.MaterialState
import click.erikaalk.coloroskit.bridge.SystemMaterial
import click.erikaalk.coloroskit.bridge.ViewMaterial
import click.erikaalk.coloroskit.tokens.LocalCoDark

/**
 * 系统材质做背景的容器。OPPO / 一加 / 真我（ColorOS 17）和小米 / 红米（澎湃玻璃）上用一个原生 View 承载系统材质
 * （Compose 内嵌 AndroidView 可正确采样背后内容，spec 09 在 ColorOS 实测），内容用 Compose 叠在上面；不可用时画 [fallbackColor] + 普通阴影（与 COUI 降级一致）。
 */
@Composable
fun CoMaterialSurface(
    material: (Context, Boolean) -> ViewMaterial,
    fallbackColor: Color,
    shape: Shape,
    modifier: Modifier = Modifier,
    fallbackElevation: Dp = 0.dp,
    fallbackShadowColor: Color = Color.Black,
    keepFallbackWithoutBlur: Boolean = false,
    content: @Composable BoxScope.() -> Unit,
) {
    val ctx = LocalContext.current
    val dark = LocalCoDark.current
    var applied by remember { mutableStateOf(false) }
    var settingsVersion by remember { mutableIntStateOf(0) }
    DisposableEffect(ctx) {
        val stop = MaterialState.observe(ctx) { settingsVersion++ }
        onDispose { stop() }
    }
    // 尺寸变了要重新应用：材质的平滑圆角路径、描边按应用时的尺寸生成，输入框长高后不重设就只剩一层半透明叠色（2026-11-16 聊天输入栏真机发现）
    var sizeVersion by remember { mutableIntStateOf(0) }
    settingsVersion
    Box(modifier) {
        AndroidView(
            factory = { View(it) },
            modifier = Modifier.matchParentSize().onSizeChanged { sizeVersion++ },
            update = { v ->
                settingsVersion // 系统开关变化时重跑
                sizeVersion
                v.post {
                    applied = SystemMaterial.apply(v, material(v.context, dark))
                    if (!applied) SystemMaterial.clear(v)
                }
            },
        )
        if (!applied || keepFallbackWithoutBlur && !MaterialState.blurEnabled(ctx)) {
            Box(
                Modifier.matchParentSize()
                    .shadow(fallbackElevation, shape, ambientColor = fallbackShadowColor, spotColor = fallbackShadowColor)
                    .background(fallbackColor, shape),
            )
        }
        content()
    }
}
