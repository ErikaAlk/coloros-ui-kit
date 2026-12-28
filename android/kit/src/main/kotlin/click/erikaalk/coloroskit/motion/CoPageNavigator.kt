package click.erikaalk.coloroskit.motion

import androidx.compose.runtime.Composable
import androidx.navigation.NamedNavArgument
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavDeepLink
import androidx.navigation.NavDestination
import androidx.navigation.NavDestinationBuilder
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavOptions
import androidx.navigation.NavType
import androidx.navigation.Navigator
import androidx.navigation.get
import kotlin.reflect.KClass
import kotlin.reflect.KType

/** [CoNavHost] 的页面导航器。页面离开动画结束后才由宿主通知完成，期间保持存活。 */
@Navigator.Name("co-page")
class CoPageNavigator : Navigator<CoPageNavigator.Page>() {
    internal val pages get() = state.backStack

    /** 最近一次变化是否为返回。 */
    internal var popped = false
        private set

    override fun createDestination() = Page(this) {}

    override fun navigate(entries: List<NavBackStackEntry>, navOptions: NavOptions?, navigatorExtras: Extras?) {
        popped = false
        entries.forEach(state::pushWithTransition)
    }

    override fun popBackStack(popUpTo: NavBackStackEntry, savedState: Boolean) {
        popped = true
        state.popWithTransition(popUpTo, savedState)
    }

    internal fun prepare(entry: NavBackStackEntry) = state.prepareForTransition(entry)

    internal fun settle() = state.transitionsInProgress.value.forEach(state::markTransitionComplete)

    class Page(internal val navigator: CoPageNavigator, internal val content: @Composable (NavBackStackEntry) -> Unit) : NavDestination(navigator)
}

/** 用于 [coPage] 的目的地构建器。 */
class CoPageBuilder : NavDestinationBuilder<CoPageNavigator.Page> {
    private val pages: CoPageNavigator
    private val content: @Composable (NavBackStackEntry) -> Unit

    constructor(navigator: CoPageNavigator, route: String, content: @Composable (NavBackStackEntry) -> Unit) : super(navigator, route) {
        pages = navigator
        this.content = content
    }

    constructor(navigator: CoPageNavigator, route: KClass<*>, typeMap: Map<KType, NavType<*>>, content: @Composable (NavBackStackEntry) -> Unit) :
        super(navigator, route, typeMap) {
        pages = navigator
        this.content = content
    }

    override fun instantiateDestination() = CoPageNavigator.Page(pages, content)
}

/** 在 [CoNavHost] 中注册页面，参数与 Navigation Compose 的 `composable` 相同。 */
fun NavGraphBuilder.coPage(
    route: String,
    arguments: List<NamedNavArgument> = emptyList(),
    deepLinks: List<NavDeepLink> = emptyList(),
    content: @Composable (NavBackStackEntry) -> Unit,
) = destination(CoPageBuilder(provider[CoPageNavigator::class], route, content).apply {
    arguments.forEach { (name, argument) -> argument(name, argument) }
    deepLinks.forEach { deepLink(it) }
})

/** 用类型化路由注册页面。 */
inline fun <reified T : Any> NavGraphBuilder.coPage(
    typeMap: Map<KType, @JvmSuppressWildcards NavType<*>> = emptyMap(),
    deepLinks: List<NavDeepLink> = emptyList(),
    noinline content: @Composable (NavBackStackEntry) -> Unit,
) = destination(CoPageBuilder(provider[CoPageNavigator::class], T::class, typeMap, content).apply {
    deepLinks.forEach { deepLink(it) }
})
