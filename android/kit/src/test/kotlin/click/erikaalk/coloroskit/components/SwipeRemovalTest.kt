package click.erikaalk.coloroskit.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import click.erikaalk.coloroskit.tokens.CoTokens
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SwipeRemovalTest {
    @get:Rule val rule = createComposeRule()

    @Test fun menuLeavesBeforeNextRowMoves() {
        lateinit var swipe: CoSwipeState
        var removals = 0
        rule.setContent {
            swipe = rememberCoSwipeState()
            Column {
                CoSwipeActions(listOf(CoSwipeAction("删除", { removals++ }, destructive = true)), state = swipe) {
                    Box(Modifier.size(280.dp, 64.dp))
                }
                Box(Modifier.size(280.dp, 64.dp).testTag("next"))
            }
        }
        rule.runOnIdle { swipe.open() }
        rule.waitForIdle()
        rule.mainClock.autoAdvance = false
        val next = rule.onNodeWithTag("next")
        val top = next.getUnclippedBoundsInRoot().top
        rule.onNodeWithText("删除").performClick()
        rule.mainClock.advanceTimeBy(CoTokens.SlideView.deleteSlide.toLong() / 2)
        assertEquals(top, next.getUnclippedBoundsInRoot().top)
        rule.mainClock.advanceTimeBy(CoTokens.SlideView.deleteSlide.toLong() / 2 + CoTokens.SlideView.deleteCollapse.toLong() / 2)
        rule.onNodeWithText("删除").assertIsNotDisplayed()
        assertTrue(next.getUnclippedBoundsInRoot().top < top)
        assertEquals(0, removals)
        rule.mainClock.advanceTimeBy(CoTokens.SlideView.deleteCollapse.toLong())
        rule.runOnIdle { assertEquals(1, removals) }
    }

    @Test fun nextRowStaysAfterRemovalInCardGroup() {
        val items = mutableStateListOf("甲", "乙", "丙")
        rule.setContent {
            CoCardGroup {
                for (name in items) row(key = name, swipe = listOf(CoSwipeAction("删除", { items.remove(name) }, destructive = true))) {
                    Box(Modifier.size(280.dp, 64.dp).testTag(name))
                }
            }
        }
        val first = rule.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.CustomActions)).fetchSemanticsNodes().first()
        rule.runOnUiThread { first.config[SemanticsActions.CustomActions].single().action() }
        rule.waitForIdle()
        assertEquals(listOf("乙", "丙"), items.toList())
        rule.onNodeWithTag("乙").assertIsDisplayed()
        rule.onNodeWithTag("丙").assertIsDisplayed()
    }
}
