package click.erikaalk.coloroskit.motion

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalView
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.ComposeNavigator
import androidx.navigation.compose.DialogHost
import androidx.navigation.compose.DialogNavigator
import androidx.navigation.compose.LocalOwnersProvider
import androidx.navigation.createGraph
import androidx.navigation.get
import androidx.navigationevent.compose.LocalNavigationEventDispatcherOwner
import click.erikaalk.coloroskit.tokens.CoTokens
import kotlin.math.roundToInt

/**
 * COUI 页面导航。用 [coPage] 注册页面，打开、返回和系统侧滑都可以随时互相打断。
 *
 * ```
 * CoNavHost(rememberNavController(), "home") {
 *     coPage("home") { … }
 *     coPage("detail") { … }
 * }
 * ```
 */
@Composable
fun CoNavHost(
    controller: NavHostController,
    startDestination: String,
    modifier: Modifier = Modifier,
    builder: NavGraphBuilder.() -> Unit,
) {
    val owner = LocalLifecycleOwner.current
    val store = checkNotNull(LocalViewModelStoreOwner.current) { "CoNavHost 需要 ViewModelStoreOwner" }
    val dispatcher = checkNotNull(LocalNavigationEventDispatcherOwner.current).navigationEventDispatcher
    val view = LocalView.current
    val focus = LocalFocusManager.current
    val scope = rememberCoroutineScope()
    val navigator = remember(controller) { attachedNavigator(controller) ?: CoPageNavigator().also(controller.navigatorProvider::addNavigator) }
    controller.setViewModelStore(store.viewModelStore)
    controller.graph = remember(controller, startDestination) {
        controller.createGraph(startDestination, builder = builder).also(::requirePages)
    }
    val stack by navigator.pages.collectAsState()
    val pages = remember(controller, view, focus) { PageStack(controller, navigator, scope, view, focus).apply { show(navigator.pages.value) } }

    DisposableEffect(controller, owner) {
        controller.setLifecycleOwner(owner)
        onDispose { }
    }
    // 先于页面注册，页面内的返回处理优先
    DisposableEffect(dispatcher, pages) {
        dispatcher.addHandler(pages.handler)
        onDispose { pages.handler.remove() }
    }
    LifecycleStartEffect(stack.size > 1, pages) {
        pages.handler.isBackEnabled = stack.size > 1
        onStopOrDispose { pages.handler.isBackEnabled = false }
    }
    LaunchedEffect(pages, stack) { pages.show(stack) }

    val states = rememberSaveableStateHolder()
    Box(modifier.coPageHost().onSizeChanged { pages.width = it.width }.onFocusChanged { pages.focused = it.hasFocus }, propagateMinConstraints = true) {
        pages.layers.forEach { layer ->
            key(layer.entry.id) {
                Box(
                    Modifier.graphicsLayer {
                        translationX = pages.x(layer).roundToInt().toFloat()
                        alpha = 1f - (1f - CoTokens.PageTransition.dimAlpha) * pages.cover(layer)
                    },
                    propagateMinConstraints = true,
                ) {
                    layer.entry.LocalOwnersProvider(states) {
                        (layer.entry.destination as CoPageNavigator.Page).content(layer.entry)
                    }
                }
            }
        }
    }
    DialogHost(controller.navigatorProvider[DialogNavigator::class])
}

/** 宿主曾经离开组合时，控制器仍在使用原来的导航器。 */
private fun attachedNavigator(controller: NavHostController): CoPageNavigator? {
    val root = controller.currentBackStackEntry?.destination?.hierarchy?.last() as NavGraph?
    return (root?.findStartDestination() as CoPageNavigator.Page?)?.navigator
}

private fun requirePages(graph: NavGraph) {
    for (node in graph) {
        if (node is NavGraph) requirePages(node)
        require(node !is ComposeNavigator.Destination) { "CoNavHost 的页面用 coPage 注册：${node.route}" }
    }
}
