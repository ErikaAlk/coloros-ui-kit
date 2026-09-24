package click.erikaalk.coloroskit.material

import android.graphics.RuntimeShader
import android.os.Build
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import click.erikaalk.coloroskit.bridge.MaterialState
import click.erikaalk.coloroskit.tokens.CoTokens
import click.erikaalk.coloroskit.tokens.LocalCoDark
import click.erikaalk.coloroskit.tokens.Themed
import kotlinx.coroutines.launch

/** 聚光参数（COUISpotLightEffect 的一档）。半径与光高单位 px。 */
class SpotlightSpec(
    val blend: Themed<BlendMode>,
    val intensity: Themed<Float>,
    val radiusStart: Float,
    val radiusEnd: Float,
    val lightHeight: Float,
    val ambient: Float,
    val diffuse: Float,
) {
    companion object {
        val OpaqueMedium2 = CoTokens.Spotlight.OpaqueMedium2.let { SpotlightSpec(it.blend, it.intensity, it.radiusStart, it.radiusEnd, it.lightHeight, it.ambient, it.diffuse) }
        val OpaqueMedium1 = CoTokens.Spotlight.OpaqueMedium1.let { SpotlightSpec(it.blend, it.intensity, it.radiusStart, it.radiusEnd, it.lightHeight, it.ambient, it.diffuse) }
        val TransparentMedium1 = CoTokens.Spotlight.TransparentMedium1.let { SpotlightSpec(it.blend, it.intensity, it.radiusStart, it.radiusEnd, it.lightHeight, it.ambient, it.diffuse) }
    }
}

// 按 spec 02 §2.4 的算法描述自行实现：漫反射 = 光高/距离，乘平滑衰减、1.5 与强度；alpha = 亮度。
// ponytail: 省略了 noise/dither 颗粒（强度 0.08，肉眼几乎不可见），需要时在这里加 softLight 噪声。
private const val AGSL = """
uniform float2 uLight;
uniform float uHeight;
uniform float uRadius;
uniform float uIntensity;
uniform float uAmbient;
uniform float uDiffuse;
half4 main(float2 p) {
    float d = distance(p, uLight);
    if (d >= uRadius) return half4(0);
    float diff = uHeight / sqrt(d * d + uHeight * uHeight);
    float att = 1.0 - smoothstep(0.0, 1.0, d / uRadius);
    float v = clamp((uAmbient + uDiffuse * diff) * att * 1.5 * uIntensity, 0.0, 1.0);
    return half4(v, v, v, v);
}
"""

/**
 * 按压时跟手的光斑（COUISpotLightEffectDrawable），画在内容之上并裁剪在 [shape] 内。
 * 需要 Android 13（RuntimeShader）且系统材质模糊开启；否则什么也不画。
 */
fun Modifier.coSpotlight(spec: SpotlightSpec, shape: Shape, enabled: Boolean = true): Modifier = composed {
    if (!enabled || Build.VERSION.SDK_INT < 33 || !MaterialState.blurEnabled(LocalContext.current)) return@composed this
    val dark = LocalCoDark.current
    val scope = rememberCoroutineScope()
    val glow = remember { Animatable(0f, 0.001f) }     // 按下：0 → 1
    val fade = remember { Animatable(0f, 0.001f) }     // 松手：1 → 0，同时光斑外扩
    var releasing by remember { mutableStateOf(false) }
    val posX = remember { Animatable(0.5f, 0.001f) }
    val posY = remember { Animatable(0.5f, 0.001f) }
    val shader = remember { RuntimeShader(AGSL) }
    val S = CoTokens.Spotlight

    this
        .pointerInput(Unit) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                val w = size.width.toFloat().coerceAtLeast(1f)
                val h = size.height.toFloat().coerceAtLeast(1f)
                releasing = false
                scope.launch { posX.snapTo(down.position.x / w); posY.snapTo(down.position.y / h) }
                scope.launch { glow.snapTo(0f); glow.animateTo(1f, S.glow.spec()) }
                try {
                    while (true) {
                        val c = awaitPointerEvent(PointerEventPass.Initial).changes.firstOrNull { it.id == down.id } ?: break
                        if (!c.pressed) break
                        scope.launch { posX.animateTo(c.position.x / w, S.follow.spec()) }
                        scope.launch { posY.animateTo(c.position.y / h, S.follow.spec()) }
                    }
                } finally {
                    releasing = true
                    scope.launch { fade.snapTo(glow.value); fade.animateTo(0f, S.extinguish.spec()) }
                }
            }
        }
        .drawWithContent {
            drawContent()
            val end = spec.intensity.of(dark)
            val (intensity, radius) = if (releasing) {
                val t = fade.value
                end * t to spec.radiusEnd + (1f - t) * 2f * spec.radiusEnd
            } else {
                end * glow.value to spec.radiusStart + (spec.radiusEnd - spec.radiusStart) * glow.value
            }
            if (intensity <= 0.001f) return@drawWithContent
            shader.setFloatUniform("uLight", posX.value * size.width, posY.value * size.height)
            shader.setFloatUniform("uHeight", spec.lightHeight)
            shader.setFloatUniform("uRadius", radius)
            shader.setFloatUniform("uIntensity", intensity)
            shader.setFloatUniform("uAmbient", spec.ambient)
            shader.setFloatUniform("uDiffuse", spec.diffuse)
            val path = when (val o = shape.createOutline(size, layoutDirection, this)) {
                is Outline.Rectangle -> Path().apply { addRect(o.rect) }
                is Outline.Rounded -> Path().apply { addRoundRect(o.roundRect) }
                is Outline.Generic -> o.path
            }
            clipPath(path) { drawRect(ShaderBrush(shader), blendMode = spec.blend.of(dark)) }
        }
}
