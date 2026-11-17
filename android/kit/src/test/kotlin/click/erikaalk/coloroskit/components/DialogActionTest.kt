package click.erikaalk.coloroskit.components

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.click
import click.erikaalk.coloroskit.CoTheme
import click.erikaalk.coloroskit.CoText
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h923dp")
class DialogActionTest {
    @get:Rule val rule = createComposeRule()

    @Test fun tappingContentKeepsDialogOpen() {
        var dismissed = 0
        rule.setContent {
            CoTheme {
                CoAlertDialog(onDismissRequest = { dismissed++ }, content = { CoText("支付方式") })
            }
        }
        rule.onNodeWithText("支付方式", useUnmergedTree = true).performTouchInput { click() }
        rule.mainClock.advanceTimeBy(1000)
        rule.waitForIdle()
        assertEquals(0, dismissed)
    }

    @Test fun loadingActionWaitsWithoutSubmittingAgain() {
        var loading by mutableStateOf(true)
        var clicks = 0
        var dismissed = 0
        rule.setContent {
            CoTheme {
                CoAlertDialog(onDismissRequest = { dismissed++ }, buttons = listOf(
                    CoDialogButton("提交", loading = loading, dismissOnClick = false, onClick = { clicks++ }),
                ))
            }
        }
        rule.onNodeWithText("提交", substring = true).assertIsNotEnabled().performClick()
        assertEquals(0, clicks)
        assertEquals(0, dismissed)
        rule.runOnIdle { loading = false }
        rule.onNodeWithText("提交").performClick()
        assertEquals(1, clicks)
        assertEquals(0, dismissed)
    }

    @Test fun refreshStaysOpenAndUsesTheSameButtonRow() {
        var refreshed = 0
        var dismissed = 0
        rule.setContent {
            CoTheme {
                CoAlertDialog(onDismissRequest = { dismissed++ }, buttons = listOf(
                    CoDialogButton("关闭", onClick = {}),
                    CoDialogButton("刷新", dismissOnClick = false, onClick = { refreshed++ }),
                ))
            }
        }
        rule.onNodeWithText("刷新").performClick()
        rule.waitForIdle()
        assertEquals(1, refreshed)
        assertEquals(0, dismissed)
        val close = rule.onNodeWithText("关闭").fetchSemanticsNode().boundsInRoot
        val refresh = rule.onNodeWithText("刷新").fetchSemanticsNode().boundsInRoot
        assertEquals(close.top, refresh.top)
        assertTrue(close.right < refresh.left)
        rule.onNodeWithText("关闭").performClick()
        rule.mainClock.advanceTimeBy(1000)
        rule.waitForIdle()
        assertEquals(1, dismissed)
    }

    @Test fun disabledActionDoesNotRunAndCanBecomeEnabled() {
        var enabled by mutableStateOf(false)
        var clicks = 0
        rule.setContent {
            CoTheme {
                CoAlertDialog(onDismissRequest = {}, buttons = listOf(
                    CoDialogButton("刷新", enabled = enabled, dismissOnClick = false, onClick = { clicks++ }),
                ))
            }
        }
        rule.onNodeWithText("刷新").assertIsNotEnabled().performClick()
        assertEquals(0, clicks)
        rule.runOnIdle { enabled = true }
        rule.onNodeWithText("刷新").performClick()
        assertEquals(1, clicks)
    }

    @Test
    @Config(qualifiers = "w240dp-h800dp")
    fun narrowButtonBarUsesVerticalLayoutWithoutOverlap() {
        rule.setContent {
            CoTheme {
                CoAlertDialog(onDismissRequest = {}, buttons = listOf(
                    CoDialogButton("关闭", onClick = {}),
                    CoDialogButton("刷新付款码", dismissOnClick = false, onClick = {}),
                ))
            }
        }
        val close = rule.onNodeWithText("关闭").fetchSemanticsNode().boundsInRoot
        val refresh = rule.onNodeWithText("刷新付款码").fetchSemanticsNode().boundsInRoot
        assertTrue(close.bottom < refresh.top)
        assertEquals(close.left, refresh.left)
        assertEquals(close.right, refresh.right)
    }
}
