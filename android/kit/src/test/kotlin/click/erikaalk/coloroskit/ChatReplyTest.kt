package click.erikaalk.coloroskit

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createComposeRule
import click.erikaalk.coloroskit.components.CoChatBubble
import click.erikaalk.coloroskit.components.CoChatComposer
import click.erikaalk.coloroskit.components.CoChatReply
import org.junit.Rule
import org.junit.Test
import org.junit.Assert.assertTrue
import org.junit.Assert.assertEquals
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ChatReplyTest {
    @get:Rule val rule = createComposeRule()

    @Test fun previewChangesHeightWhileEditorStaysAnchored() {
        var reply by mutableStateOf<CoChatReply?>(null)
        rule.setContent {
            CoTheme(dark = false) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
                    CoChatComposer("草稿", {}, {}, Modifier.testTag("composer"), reply = reply)
                }
            }
        }
        val composer = rule.onNodeWithTag("composer")
        fun height() = composer.fetchSemanticsNode().size.height
        fun editorBottom() = rule.onNode(hasSetTextAction()).getUnclippedBoundsInRoot().bottom
        val closed = height()
        val bottom = editorBottom()
        rule.mainClock.autoAdvance = false
        rule.runOnIdle { reply = CoChatReply("小林", "原文") {} }
        rule.mainClock.advanceTimeByFrame()
        rule.waitForIdle()
        rule.mainClock.advanceTimeBy(64)
        val opening = height()
        assertEquals(bottom, editorBottom())
        rule.mainClock.advanceTimeBy(240)
        val expanded = height()
        assertTrue("展开高度 $closed / $opening / $expanded", opening > closed && opening < expanded)
        rule.runOnIdle { reply = null }
        rule.mainClock.advanceTimeByFrame()
        rule.waitForIdle()
        rule.mainClock.advanceTimeBy(64)
        val closing = height()
        assertTrue("收起高度 $expanded / $closing / $closed", closing > closed && closing < expanded)
        assertEquals(bottom, editorBottom())
        rule.mainClock.advanceTimeBy(240)
        assertEquals(closed, height())
    }

    @Test fun inwardSwipeSelectsSenderAndCancelKeepsDraft() {
        rule.setContent {
            var sender by remember { mutableStateOf<String?>(null) }
            var draft by remember { mutableStateOf("") }
            CoTheme(dark = false) {
                Column {
                    for (name in listOf("对方", "自己")) {
                        CoChatBubble(name, mine = name == "自己", onReply = { sender = name })
                    }
                    CoChatComposer(draft, { draft = it }, onSend = { draft = ""; sender = null },
                        reply = sender?.let { CoChatReply(it, "原文") { sender = null } })
                }
            }
        }
        fun drag(name: String, direction: Int) {
            rule.onNodeWithText(name).performTouchInput {
                swipe(center, center + Offset(180 * density * direction, 0f))
            }
        }
        drag("对方", -1)
        rule.onNodeWithText("回复给 对方").assertDoesNotExist()
        drag("对方", 1)
        rule.onNodeWithText("回复给 对方").assertExists()
        rule.onNode(hasSetTextAction()).performTextInput("草稿")
        drag("自己", 1)
        rule.onNodeWithText("回复给 对方").assertExists()
        drag("自己", -1)
        rule.onNodeWithText("回复给 自己").assertExists()
        rule.onNodeWithContentDescription("取消回复").performClick()
        rule.onNodeWithText("原文").assertDoesNotExist()
        rule.onNodeWithText("草稿").assertExists()
    }
}
