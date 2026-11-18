package click.erikaalk.coloroskit.material

import androidx.compose.runtime.Composable
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.currentStateAsState
import androidx.navigation.NavBackStackEntry

/** 导航开始时结束离开页面的触摸反馈。非导航宿主沿用控件自身的手势状态。 */
@Composable
internal fun pageAcceptsPressFeedback(): Boolean {
    val entry = LocalLifecycleOwner.current as? NavBackStackEntry ?: return true
    return entry.lifecycle.currentStateAsState().value == Lifecycle.State.RESUMED
}
