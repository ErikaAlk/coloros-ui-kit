package click.erikaalk.coloroskit.material

import android.view.View
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import click.erikaalk.coloroskit.bridge.MaterialState
import click.erikaalk.coloroskit.bridge.MaterialVendor
import click.erikaalk.coloroskit.bridge.SystemMaterial
import click.erikaalk.coloroskit.bridge.WindowBlurSpec

/**
 * 弹窗背后有没有真正的窗口模糊。为 false 时背后是实色，里面处于软件材质模式的控件要用实色底，半透明白底会看不见。
 * 只有澎湃机型会给出 false：系统按应用名单决定能不能模糊其他窗口。
 */
internal val LocalCoWindowBlurred = compositionLocalOf { true }

/** 给 [LocalCoWindowBlurred] 的值。ColorOS 与 COUI 一致，控件外观只看材质开关。 */
internal fun coWindowBlurred(blurred: Boolean) = blurred || MaterialVendor.current != MaterialVendor.HYPER_OS

/**
 * 对话框、菜单、面板的窗口级模糊层，铺满父容器。[onResult] 报告模糊是否生效，不生效时由调用方画实色。
 * 澎湃材质要等 View 有尺寸后才能应用，关闭开关后接口也不报错，所以尺寸和开关变化时都重新应用。
 */
@Composable
internal fun BoxScope.CoWindowBlurBackground(spec: WindowBlurSpec, cornerRadiusPx: Float, corners: FloatArray? = null, onResult: (Boolean) -> Unit) {
    val context = LocalContext.current
    var version by remember { mutableIntStateOf(0) }
    val hyper = MaterialVendor.current == MaterialVendor.HYPER_OS
    if (hyper) DisposableEffect(context) {
        val stop = MaterialState.observe(context) { version++ }
        onDispose { stop() }
    }
    AndroidView(
        factory = { View(it) },
        modifier = Modifier.matchParentSize().onSizeChanged { if (hyper) version++ },
        update = { v ->
            version
            v.post { onResult(SystemMaterial.windowBlur(v, cornerRadiusPx, spec, corners)) }
        },
    )
}
