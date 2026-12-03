package click.erikaalk.coloroskit.sample

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelected
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w1292dp-h914dp-land")
class SampleHomeScrollTest {
    @get:Rule val rule = createAndroidComposeRule<SampleActivity>()

    @Test
    fun tabletHomeScrollsFromBothGutters() {
        val list = rule.onAllNodes(hasScrollToIndexAction()).onFirst()
        val control = rule.onNodeWithText("附属圆钮样式（相册）")
        val root = rule.onRoot()
        val initialTop = control.getBoundsInRoot().top

        fun swipeAt(x: Float) {
            root.performTouchInput {
                swipe(Offset(x.dp.toPx(), height * 0.75f), Offset(x.dp.toPx(), height * 0.60f), 600)
            }
            rule.waitForIdle()
        }

        swipeAt(100f)
        assertEquals(initialTop, control.getBoundsInRoot().top)
        for (x in listOf(248f, 1268f)) {
            swipeAt(x)
            assertTrue("swipe starting at x=$x should scroll the content", control.getBoundsInRoot().top < initialTop)
            list.performSemanticsAction(SemanticsActions.ScrollToIndex) { it(0) }
            rule.waitForIdle()
        }
    }

    @Test
    fun tabletSidebarCanCollapseAndExpandWithoutResettingContent() {
        val list = rule.onAllNodes(hasScrollToIndexAction()).onFirst()
        rule.onNodeWithText("收藏").performClick()
        list.performSemanticsAction(SemanticsActions.ScrollBy) { it(0f, with(rule.density) { 120.dp.toPx() }) }
        rule.waitForIdle()
        val control = rule.onNodeWithText("附属圆钮样式（相册）")
        val initial = control.getBoundsInRoot()

        rule.onNodeWithContentDescription("折叠侧栏").performClick()
        rule.waitForIdle()
        val collapsed = control.getBoundsInRoot()
        assertEquals(initial.top, collapsed.top)
        assertEquals(76.dp, initial.left - collapsed.left)
        rule.onNode(isSelected() and hasText("收藏")).assertExists()

        rule.onNodeWithContentDescription("展开侧栏").performClick()
        rule.waitForIdle()
        assertEquals(initial, control.getBoundsInRoot())
    }
}
