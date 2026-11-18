package click.erikaalk.coloroskit.motion

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalView
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigationevent.compose.LocalNavigationEventDispatcherOwner

/** 使用 COUI 页面转场，并由系统导航驱动返回预览、取消与完成。 */
@Composable
fun CoNavHost(
    controller: NavHostController,
    startDestination: String,
    modifier: Modifier = Modifier,
    builder: NavGraphBuilder.() -> Unit,
) {
    val parent = checkNotNull(LocalNavigationEventDispatcherOwner.current).navigationEventDispatcher
    val view = LocalView.current
    val motion = remember(parent, controller, view) { PageBackMotion(controller, view) }
    DisposableEffect(motion) {
        motion.attach(parent)
        onDispose { motion.dispose() }
    }
    CompositionLocalProvider(LocalNavigationEventDispatcherOwner provides motion) {
        NavHost(
            navController = controller,
            startDestination = startDestination,
            modifier = modifier.coPageHost().onSizeChanged { motion.width = it.width },
            enterTransition = { CoPageTransitions.enter() },
            exitTransition = { CoPageTransitions.exit() },
            popEnterTransition = { CoPageTransitions.popEnter() },
            popExitTransition = { CoPageTransitions.popExit() },
            predictivePopEnterTransition = { CoPageTransitions.previewEnter() },
            predictivePopExitTransition = { CoPageTransitions.previewExit() },
            builder = builder,
        )
    }
}
