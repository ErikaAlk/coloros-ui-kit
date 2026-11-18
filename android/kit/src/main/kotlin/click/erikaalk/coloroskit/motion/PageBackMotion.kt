package click.erikaalk.coloroskit.motion

import android.animation.ValueAnimator
import android.os.SystemClock
import android.view.View
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.dynamicanimation.animation.FloatValueHolder
import androidx.dynamicanimation.animation.SpringAnimation
import androidx.dynamicanimation.animation.SpringForce
import androidx.navigation.NavController
import androidx.navigation.NavBackStackEntry
import androidx.navigation.compose.NavBackStackEntryInfo
import androidx.navigationevent.*
import click.erikaalk.coloroskit.tokens.CoTokens

private val tuning = CoTokens.PageTransition.Predictive

/** NavHost 仍负责保留两页及其生命周期，输入端把弹簧的实际位置交给它。 */
internal class PageBackMotion(private val controller: NavController, private val view: View) :
    NavigationEventDispatcherOwner {
    override val navigationEventDispatcher = NavigationEventDispatcher()
    var width = 0
    private var entry: NavBackStackEntry? = null
    private var event = NavigationEvent()
    private val velocity = VelocityTracker()
    private val holder = FloatValueHolder()
    private var animation: SpringAnimation? = null
    private var completion: Boolean? = null
    private var pageOwnsGesture = false

    private val input = object : NavigationEventInput() {
        fun start(e: NavigationEvent) = dispatchOnBackStarted(e)
        fun move(e: NavigationEvent) = dispatchOnBackProgressed(e)
        fun finish(commit: Boolean) = if (commit) dispatchOnBackCompleted() else dispatchOnBackCancelled()
        override fun onHasEnabledHandlersChanged(hasEnabledHandlers: Boolean) { handler.isBackEnabled = hasEnabledHandlers }
        override fun onHistoryChanged(history: NavigationEventHistory) {
            val items = history.mergedHistory
            val current = items.getOrNull(history.currentIndex)
            pageOwnsGesture = current is NavBackStackEntryInfo
            // 嵌套宿主已经处理过页面弹簧。外层继续转发原始事件。
            val index = history.currentIndex.coerceIn(0, items.size)
            handler.setInfo(if (pageOwnsGesture) PageHostInfo else current ?: NavigationEventInfo.None,
                items.take(index), items.drop(index + 1))
        }
    }
    private val handler: NavigationEventHandler<NavigationEventInfo> = object :
        NavigationEventHandler<NavigationEventInfo>(NavigationEventInfo.None, false, false) {
        override fun onBackStarted(event: NavigationEvent) {
            finishPending()
            if (pageOwnsGesture && width > 0 && event.swipeEdge != NavigationEvent.EDGE_NONE) {
                entry = controller.currentBackStackEntry
                holder.value = 0f
                velocity.resetTracking()
                input.start(atProgress(event, 0f))
                follow(event)
            } else input.start(event)
        }
        override fun onBackProgressed(event: NavigationEvent) {
            if (entry == null) input.move(event) else follow(event)
        }
        override fun onBackCompleted() = settle(true)
        override fun onBackCancelled() = settle(false)
    }

    fun attach(parent: NavigationEventDispatcher) {
        parent.addHandler(handler)
        navigationEventDispatcher.addInput(input)
    }

    private fun atProgress(e: NavigationEvent, fraction: Float) = NavigationEvent(
        swipeEdge = e.swipeEdge, progress = fraction, touchX = e.touchX, touchY = e.touchY, frameTimeMillis = e.frameTimeMillis,
    )

    private fun follow(e: NavigationEvent) {
        event = e
        val x = if (e.swipeEdge == NavigationEvent.EDGE_RIGHT) view.rootView.width - e.touchX else e.touchX
        val target = x.coerceIn(0f, width.toFloat())
        velocity.addPosition(e.frameTimeMillis.takeIf { it > 0 } ?: SystemClock.uptimeMillis(), Offset(target, 0f))
        if (!ValueAnimator.areAnimatorsEnabled()) {
            holder.value = target
            input.move(atProgress(e, target / width))
            return
        }
        val spring = animation ?: newSpring(tuning.followStiffness, target)
        spring.animateToFinalPosition(target)
    }

    private fun newSpring(stiffness: Float, target: Float): SpringAnimation {
        val spring = SpringAnimation(holder).setSpring(SpringForce(target).setStiffness(stiffness).setDampingRatio(tuning.dampingRatio))
        spring.addUpdateListener { _, position, _ ->
            if (width > 0) input.move(atProgress(event, (position / width).coerceIn(0f, 1f)))
            if (completion == true && position >= width) spring.skipToEnd()
        }
        spring.addEndListener { _, cancelled, _, _ -> if (!cancelled && completion != null) finishPending() }
        animation = spring
        return spring
    }

    private fun settle(commit: Boolean) {
        if (completion != null) {
            finishPending()
            return
        }
        if (entry == null) {
            input.finish(commit)
            return
        }
        animation?.cancel()
        completion = commit
        if (!ValueAnimator.areAnimatorsEnabled() || controller.currentBackStackEntry !== entry) {
            finishPending()
            return
        }
        val target = if (commit) width.toFloat() else 0f
        val spring = newSpring(if (commit) tuning.commitStiffness else tuning.cancelStiffness, target)
        if (commit) spring.setStartVelocity(velocity.calculateVelocity().x.coerceIn(tuning.minVelocity, tuning.maxVelocity))
        spring.start()
    }

    private fun finishPending() {
        val commit = completion ?: return
        completion = null
        animation?.cancel()
        animation = null
        val samePage = controller.currentBackStackEntry === entry
        entry = null
        input.finish(commit && samePage)
    }

    fun dispose() {
        animation?.cancel()
        handler.remove()
        navigationEventDispatcher.dispose()
    }

    private object PageHostInfo : NavigationEventInfo()
}
