package click.erikaalk.coloroskit.motion

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost

/** 使用 COUI 页面转场，并由系统导航驱动返回预览、取消与完成。 */
@Composable
fun CoNavHost(
    controller: NavHostController,
    startDestination: String,
    modifier: Modifier = Modifier,
    builder: NavGraphBuilder.() -> Unit,
) {
    NavHost(
        navController = controller,
        startDestination = startDestination,
        modifier = modifier.coPageHost(),
        enterTransition = { CoPageTransitions.enter() },
        exitTransition = { CoPageTransitions.exit() },
        popEnterTransition = { CoPageTransitions.popEnter() },
        popExitTransition = { CoPageTransitions.popExit() },
        predictivePopEnterTransition = { CoPageTransitions.previewEnter() },
        predictivePopExitTransition = { CoPageTransitions.previewExit() },
        builder = builder,
    )
}
