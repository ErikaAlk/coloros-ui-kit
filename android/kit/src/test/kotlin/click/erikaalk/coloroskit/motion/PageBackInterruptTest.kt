package click.erikaalk.coloroskit.motion

import android.animation.ValueAnimator
import android.os.Looper
import androidx.activity.BackEventCompat
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.lifecycle.Lifecycle
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavHostController
import androidx.navigation.compose.rememberNavController
import click.erikaalk.coloroskit.tokens.CoTokens
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.time.Duration
import kotlin.math.abs

/** 页面切换的任何阶段都能被侧滑或下一次切换打断，位置连续。 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PageBackInterruptTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()
    private lateinit var nav: NavHostController
    private val visits = mutableMapOf<String, androidx.compose.runtime.MutableIntState>()
    private val back get() = rule.activity.onBackPressedDispatcher
    private val width by lazy { rule.activity.window.decorView.width.toFloat() }

    private var shown by mutableStateOf(true)

    private fun host() {
        rule.setContent {
            nav = rememberNavController()
            val holder = rememberSaveableStateHolder()
            if (shown) holder.SaveableStateProvider("pages") { CoNavHost(nav, "a") {
                for (name in listOf("a", "b", "c", "d")) coPage(name) {
                    visits[name] = rememberSaveable { mutableIntStateOf(0) }
                    Box(Modifier.fillMaxSize().testTag(name))
                }
            } }
        }
        rule.waitForIdle()
        rule.mainClock.autoAdvance = false
    }

    private fun x(tag: String) = rule.onAllNodesWithTag(tag).fetchSemanticsNodes().firstOrNull()?.positionInRoot?.x

    private fun frame() {
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(16))
        rule.mainClock.advanceTimeByFrame()
        rule.waitForIdle()
    }

    private fun settle() = repeat(60) { frame() }
    private fun ui(block: () -> Unit) = rule.runOnUiThread(block)
    private fun event(x: Float) = BackEventCompat(x, 300f, x / width, BackEventCompat.EDGE_LEFT)

    /** 从 [from] 拖到 [to]，逐帧检查 [page] 没有跳动。 */
    private fun drag(page: String, from: Int, to: Int) {
        ui { back.dispatchOnBackStarted(event(from.toFloat())) }
        for (touch in from..to step 8) {
            val before = x(page)!!
            ui { back.dispatchOnBackProgressed(event(touch.toFloat())) }
            frame()
            assertTrue("$page 跳动 $before → ${x(page)}", abs(x(page)!! - before) < width * 0.08f)
        }
        repeat(6) { frame() }
    }

    @Test fun gestureCatchesOpeningPage() {
        host()
        ui { nav.navigate("b") }
        repeat(8) { frame() }
        val caught = x("b")!!
        assertTrue(caught > width * 0.2f)
        drag("b", 5, 93)
        assertEquals(caught + 88, x("b")!!, width * 0.06f)
        assertEquals(CoTokens.PageTransition.exitTo * (width - x("b")!!), x("a")!!, 1f)
        ui { back.dispatchOnBackCancelled() }
        settle()
        assertEquals(0f, x("b")!!, 0f)
        assertNull(x("a"))
        assertEquals(Lifecycle.State.RESUMED, nav.currentBackStackEntry!!.lifecycle.currentState)
    }

    @Test fun gestureCatchesReturningPage() {
        host()
        ui { nav.navigate("b") }
        settle()
        drag("b", 5, 205)
        ui { back.dispatchOnBackCancelled() }
        repeat(4) { frame() }
        val caught = x("b")!!
        assertTrue(caught > width * 0.1f)
        drag("b", 5, 45)
        assertEquals(caught + 40, x("b")!!, width * 0.1f)
        lateinit var left: NavBackStackEntry
        ui { left = nav.currentBackStackEntry!!; back.onBackPressed() }
        settle()
        assertNull(x("b"))
        assertEquals(0f, x("a")!!, 0f)
        assertEquals(Lifecycle.State.DESTROYED, left.lifecycle.currentState)
    }

    @Test fun nextGestureStartsWhilePreviousPageIsLeaving() {
        host()
        ui { nav.navigate("b") }
        settle()
        ui { visits.getValue("b").intValue = 7; nav.navigate("c") }
        settle()
        drag("c", 5, 101)
        ui { back.onBackPressed() }
        repeat(2) { frame() }
        assertEquals("b", nav.currentDestination!!.route)
        val leaving = x("c")!!
        assertTrue(leaving < width)
        drag("b", 5, 61)
        assertEquals(61f, x("b")!!, width * 0.02f)
        assertTrue(x("c")?.let { it > leaving } ?: true)
        ui { back.dispatchOnBackCancelled() }
        settle()
        assertEquals(0f, x("b")!!, 0f)
        assertNull(x("c"))
        assertEquals(7, visits.getValue("b").intValue)
    }

    @Test fun openingWhilePreviousPageIsLeavingKeepsBackgroundSteady() {
        host()
        ui { nav.navigate("b") }
        settle()
        ui { nav.popBackStack() }
        repeat(6) { frame() }
        ui { nav.navigate("c") }
        repeat(60) {
            val before = x("a")
            frame()
            val now = x("a")
            if (before != null && now != null) assertTrue("a 跳动 $before → $now", abs(now - before) < width * 0.08f)
        }
        assertEquals(0f, x("c")!!, 0f)
        assertNull(x("a"))
        assertNull(x("b"))
    }

    @Test fun hostRemovedDuringTransitionReturnsToSamePage() {
        host()
        ui { nav.navigate("b") }
        settle()
        ui { visits.getValue("b").intValue = 7 }
        ui { nav.navigate("c") }
        repeat(5) { frame() }
        ui { nav.popBackStack() }
        repeat(5) { frame() }
        ui { shown = false }
        settle()
        ui { shown = true }
        settle()
        assertEquals("b", nav.currentDestination!!.route)
        assertEquals(0f, x("b")!!, 0f)
        assertEquals(7, visits.getValue("b").intValue)
        assertEquals(Lifecycle.State.RESUMED, nav.currentBackStackEntry!!.lifecycle.currentState)
        ui { back.onBackPressed() }
        settle()
        assertEquals(0f, x("a")!!, 0f)
        assertNull(x("b"))
        ui { nav.navigate("d") }
        settle()
        assertEquals(0f, x("d")!!, 0f)
    }

    @Test fun gestureOnReplacedPageDoesNotCloseNewPage() {
        host()
        ui { nav.navigate("b") }
        settle()
        drag("b", 5, 61)
        ui { nav.navigate("c") }
        repeat(3) { frame() }
        ui { back.onBackPressed() }
        settle()
        assertEquals("c", nav.currentDestination!!.route)
        assertEquals(0f, x("c")!!, 0f)
    }
}
