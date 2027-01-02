package click.erikaalk.coloroskit.motion

import android.os.SystemClock
import android.view.View
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavController
import androidx.navigationevent.NavigationEvent
import androidx.navigationevent.NavigationEventHandler
import androidx.navigationevent.NavigationEventInfo
import click.erikaalk.coloroskit.tokens.CoTokens
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

private val P = CoTokens.PageTransition
private val B = CoTokens.PageTransition.Predictive

/** 一层页面。[shift] 是离开的比例：0 停在原位，1 完全移出右侧。 */
internal class PageLayer(val entry: NavBackStackEntry, shift: Float) {
    val shift = Animatable(shift).apply { updateBounds(0f, 1f) }
    var leaving = false

    /** 下一层让出的比例。只在下一层完全被盖住时更换，避免跳动。 */
    var parallax by mutableFloatStateOf(-P.exitTo)
        private set

    fun parallaxFrom(value: Float) {
        if (shift.value == 0f) parallax = value
    }
}

/**
 * 页面的层次和位置。
 *
 * 每一页的位置只由自己的 [PageLayer.shift] 和上一层决定，打开、返回和侧滑都从当前值继续，
 * 上一段动画没有结束时也不会跳动。
 */
internal class PageStack(
    private val controller: NavController,
    private val navigator: CoPageNavigator,
    private val scope: CoroutineScope,
    private val view: View,
    private val focus: FocusManager,
) {
    val layers = mutableStateListOf<PageLayer>()
    var width by mutableIntStateOf(0)
    /** 焦点在某一页里。 */
    var focused = false

    private var held: PageLayer? = null
    private var grabbed = false
    /** 手指与页面左边缘之差。接住移动中的页面时，页面从当前位置跟随。 */
    private var grip = 0f
    private var release: Float? = null
    private val velocity = VelocityTracker()

    private fun motion(stiffness: Float, damping: Float = B.dampingRatio) =
        spring(damping, stiffness, P.slideThreshold / width.coerceAtLeast(1))

    private fun above(page: PageLayer) = layers.subList(layers.indexOf(page) + 1, layers.size)

    /** 变暗的程度：1 为被上层完全盖住。 */
    fun cover(page: PageLayer): Float = above(page).maxOfOrNull { 1f - it.shift.value } ?: 0f

    fun x(page: PageLayer): Float {
        val back = above(page).maxOfOrNull { it.parallax * (1f - it.shift.value) } ?: 0f
        return (page.shift.value * P.enterFrom - back) * width
    }

    fun show(stack: List<NavBackStackEntry>) {
        val top = stack.lastOrNull() ?: return
        val current = layers.lastOrNull { !it.leaving }
        if (current == null) {
            layers.add(PageLayer(top, 0f))
            navigator.settle()
            return
        }
        if (current.entry.id == top.id) return
        // 侧滑途中应用自己切换了页面，这次侧滑不再生效
        held = null
        // 离开的页面立即交出焦点，键盘和转场一起收起；此时新页面还没有显示，不会影响它自己请求的焦点
        if (focused) focus.clearFocus()
        val shown = layers.indexOfFirst { it.entry.id == top.id }
        when {
            shown >= 0 -> layers.drop(shown + 1).forEach(::leave)
            navigator.popped -> {
                layers.add(layers.indexOf(current), PageLayer(top, 0f))
                leave(current)
            }
            else -> {
                val page = PageLayer(top, 1f)
                layers.add(page)
                scope.launch {
                    page.shift.animateTo(0f, motion(P.slideStiffness, P.slideDampingRatio))
                    trim()
                }
            }
        }
    }

    private fun leave(page: PageLayer) {
        if (page.leaving) return
        page.leaving = true
        val speed = release
        release = null
        if (speed == null) page.parallaxFrom(-P.exitTo)
        scope.launch {
            if (speed == null) page.shift.animateTo(1f, motion(P.slideStiffness, P.slideDampingRatio))
            else page.shift.animateTo(1f, motion(B.commitStiffness), speed)
            trim()
        }
    }

    /** 移除已离开和已被完全盖住的页面，全部停稳后通知导航器。 */
    private suspend fun trim() {
        layers.removeAll { it.leaving && it.shift.value == 1f }
        val cover = layers.indexOfLast { !it.leaving && it.shift.value == 0f && it !== held }
        if (cover > 0) layers.removeRange(0, cover)
        if (layers.size > 1) return
        // 等移除的页面退出组合，再销毁它的状态
        withFrameNanos { }
        if (layers.size == 1) navigator.settle()
    }

    val handler: NavigationEventHandler<NavigationEventInfo> =
        object : NavigationEventHandler<NavigationEventInfo>(NavigationEventInfo.None, false) {
            override fun onBackStarted(event: NavigationEvent) = grab(event)
            override fun onBackProgressed(event: NavigationEvent) = follow(event)
            override fun onBackCancelled() = restore()
            override fun onBackCompleted() = commit()
        }

    private fun distance(e: NavigationEvent) = when (e.swipeEdge) {
        NavigationEvent.EDGE_LEFT -> e.touchX
        NavigationEvent.EDGE_RIGHT -> view.rootView.width - e.touchX
        else -> e.progress * width
    }

    private fun grab(e: NavigationEvent) {
        grabbed = false
        val stack = navigator.pages.value
        if (stack.size < 2 || width == 0) return
        // 刚发生的页面变化可能还没有显示
        show(stack)
        val page = layers.last { !it.leaving }
        val below = stack[stack.lastIndex - 1]
        navigator.prepare(page.entry)
        navigator.prepare(below)
        page.parallaxFrom(B.parallax)
        if (layers.none { it.entry.id == below.id }) layers.add(layers.indexOf(page), PageLayer(below, 0f))
        held = page
        grabbed = true
        grip = if (page.shift.value > 0f) page.shift.value * width - distance(e) else 0f
        velocity.resetTracking()
        follow(e)
    }

    private fun follow(e: NavigationEvent) {
        val page = held ?: return
        val x = (distance(e) + grip).coerceIn(0f, width.toFloat())
        velocity.addPosition(e.frameTimeMillis.takeIf { it > 0 } ?: SystemClock.uptimeMillis(), Offset(x, 0f))
        scope.launch { page.shift.animateTo(x / width, motion(B.followStiffness)) }
    }

    private fun restore() {
        grabbed = false
        val page = held ?: return
        held = null
        scope.launch {
            page.shift.animateTo(0f, motion(B.cancelStiffness), 0f)
            trim()
        }
    }

    private fun commit() {
        val page = held
        val replaced = grabbed && page == null
        grabbed = false
        if (replaced) return
        if (page != null) {
            held = null
            release = velocity.calculateVelocity().x.coerceIn(B.minVelocity, B.maxVelocity) / width
        }
        controller.popBackStack()
        show(navigator.pages.value)
        release = null
    }
}
