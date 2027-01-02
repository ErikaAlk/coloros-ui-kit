package click.erikaalk.coloroskit

import android.view.View
import android.view.WindowManager
import androidx.activity.BackEventCompat
import androidx.activity.ComponentActivity
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogWindowProvider
import androidx.navigation.NavHostController
import androidx.navigation.compose.rememberNavController
import click.erikaalk.coloroskit.components.CoAlertDialog
import click.erikaalk.coloroskit.components.CoBottomSheet
import click.erikaalk.coloroskit.components.CoDialogButton
import click.erikaalk.coloroskit.components.LocalCoBottomSheetClose
import click.erikaalk.coloroskit.motion.CoNavHost
import click.erikaalk.coloroskit.motion.coPage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** 面板、对话框和页面一开始退场就交出输入焦点，键盘不会留到动画结束。 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class FocusReleaseTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()
    private lateinit var nav: NavHostController
    private val lost = mutableMapOf<String, Int>()
    private fun lost(tag: String) = lost[tag] ?: 0
    private var dismissed = 0
    private val back get() = rule.activity.onBackPressedDispatcher

    @Composable
    private fun Field(tag: String = "field", modifier: Modifier = Modifier) {
        var text by remember { mutableStateOf("") }
        BasicTextField(text, { text = it }, modifier.testTag(tag).onFocusChanged { if (!it.isFocused) lost[tag] = lost(tag) + 1 })
    }

    private fun focusThenPause() {
        rule.onNodeWithTag("field").performClick()
        rule.onNodeWithTag("field").assertIsFocused()
        rule.mainClock.autoAdvance = false
        lost.clear()
    }

    private fun pages() {
        rule.setContent {
            nav = rememberNavController()
            CoNavHost(nav, "first") {
                coPage("first") { Box(Modifier.fillMaxSize()) { Field() } }
                coPage("second") {
                    val request = remember { FocusRequester() }
                    LaunchedEffect(Unit) { request.requestFocus() }
                    Box(Modifier.fillMaxSize()) { Field("second", Modifier.focusRequester(request)) }
                }
            }
        }
    }

    @Test fun sheetReleasesFocusWhenClosingStarts() {
        rule.setContent {
            CoTheme(dark = false) {
                CoBottomSheet({ dismissed++ }) {
                    val close = LocalCoBottomSheetClose.current
                    Column {
                        Field()
                        Box(Modifier.size(80.dp).testTag("done").clickable(onClick = close))
                    }
                }
            }
        }
        focusThenPause()
        rule.onNodeWithTag("done").performClick()
        rule.mainClock.advanceTimeByFrame()
        assertTrue("退场开始时应失焦", lost("field") > 0)
        assertEquals("退场动画应仍在播放", 0, dismissed)
    }

    @Test fun dialogReleasesFocusWhenClosingStarts() {
        rule.setContent {
            CoTheme(dark = false) {
                CoAlertDialog({ dismissed++ }, buttons = listOf(CoDialogButton("完成") {})) { Field() }
            }
        }
        focusThenPause()
        rule.onNodeWithText("完成").performClick()
        rule.mainClock.advanceTimeByFrame()
        assertTrue("退场开始时应失焦", lost("field") > 0)
        assertEquals("退场动画应仍在播放", 0, dismissed)
    }

    @Test fun sheetHandsBackWindowFocusWhenClosingStarts() {
        lateinit var view: View
        rule.setContent {
            CoTheme(dark = false) {
                CoBottomSheet({ dismissed++ }) {
                    view = LocalView.current
                    Box(Modifier.size(80.dp).testTag("done").clickable(onClick = LocalCoBottomSheetClose.current))
                }
            }
        }
        handsBackWindowFocus({ view }) { rule.onNodeWithTag("done").performClick() }
    }

    @Test fun dialogHandsBackWindowFocusWhenClosingStarts() {
        lateinit var view: View
        rule.setContent {
            CoTheme(dark = false) { CoAlertDialog({ dismissed++ }, buttons = listOf(CoDialogButton("完成") {})) { view = LocalView.current } }
        }
        handsBackWindowFocus({ view }) { rule.onNodeWithText("完成").performClick() }
    }

    /** 窗口一开始退场就不再占用焦点，下面的输入框可以边退场边弹键盘。 */
    private fun handsBackWindowFocus(view: () -> View, close: () -> Unit) {
        rule.waitForIdle()
        fun focusable() = (view().parent as DialogWindowProvider).window.attributes.flags and WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE == 0
        assertTrue("打开时窗口应能获得焦点", focusable())
        rule.mainClock.autoAdvance = false
        close()
        rule.mainClock.advanceTimeByFrame()
        assertEquals("退场动画应仍在播放", 0, dismissed)
        assertFalse("退场开始时应交还窗口焦点", focusable())
    }

    @Test fun openingPageMovesFocusToNewPage() {
        pages()
        focusThenPause()
        rule.runOnUiThread { nav.navigate("second") }
        repeat(3) { rule.mainClock.advanceTimeByFrame(); rule.waitForIdle() }
        assertTrue("打开新页面时旧页面应失焦", lost("field") > 0)
        rule.onNodeWithTag("second").assertIsFocused()
        rule.mainClock.autoAdvance = true
        rule.waitForIdle()
        rule.onNodeWithTag("second").assertIsFocused()
    }

    @Test fun leavingPageReleasesFocusWhenTransitionStarts() {
        pages()
        rule.runOnUiThread { nav.navigate("second") }
        rule.waitForIdle()
        rule.onNodeWithTag("second").assertIsFocused()
        rule.mainClock.autoAdvance = false
        lost.clear()
        rule.runOnUiThread { back.onBackPressed() }
        rule.mainClock.advanceTimeByFrame()
        rule.waitForIdle()
        rule.onNodeWithTag("second").assertExists()
        assertTrue("返回时离开的页面应失焦", lost("second") > 0)
    }

    @Test fun cancelledSwipeKeepsFocus() {
        pages()
        rule.runOnUiThread { nav.navigate("second") }
        rule.waitForIdle()
        lost.clear()
        rule.runOnUiThread {
            back.dispatchOnBackStarted(BackEventCompat(5f, 300f, 0f, BackEventCompat.EDGE_LEFT))
            back.dispatchOnBackProgressed(BackEventCompat(60f, 300f, 0.2f, BackEventCompat.EDGE_LEFT))
            back.dispatchOnBackCancelled()
        }
        rule.waitForIdle()
        assertEquals("取消侧滑不应失焦", 0, lost("second"))
        rule.onNodeWithTag("second").assertIsFocused()
    }
}
