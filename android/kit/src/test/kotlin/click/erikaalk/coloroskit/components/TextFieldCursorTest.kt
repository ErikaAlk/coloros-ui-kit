package click.erikaalk.coloroskit.components

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextInputSelection
import androidx.compose.ui.text.TextRange
import click.erikaalk.coloroskit.CoTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** 由代码填入的内容，光标在末尾；中间编辑和被调用方拒绝的输入，光标留在原处。 */
@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class TextFieldCursorTest {
    @get:Rule val rule = createComposeRule()

    private var text by mutableStateOf("11.00")

    private fun field() = rule.onNode(hasSetTextAction())
    private fun selection() = field().fetchSemanticsNode().config[SemanticsProperties.TextSelectionRange]

    @Test
    fun emptyLabelCentersAndFloatsWithoutResizing() {
        text = ""
        rule.setContent { CoTheme(dark = false) { CoTextField(text, { text = it }, label = "密钥") } }
        fun label() = rule.onNodeWithText("密钥", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        val bounds = field().fetchSemanticsNode().boundsInRoot
        assertEquals(bounds.center.y, label().center.y, 1f)
        field().performClick()
        field().performTextInput("A")
        rule.waitForIdle()
        assertTrue(label().center.y < bounds.center.y)
        assertEquals(bounds.height, field().fetchSemanticsNode().boundsInRoot.height, 0f)
    }

    @Test
    fun prefilledAndReplacedTextPutsCursorAtEnd() {
        rule.setContent { CoTheme(dark = false) { CoTextField(text, { text = it }) } }
        assertEquals(TextRange(5), selection())
        rule.runOnIdle { text = "128.50" }
        rule.waitForIdle()
        assertEquals(TextRange(6), selection())
    }

    @Test
    fun editingInTheMiddleKeepsCursor() {
        rule.setContent { CoTheme(dark = false) { CoTextField(text, { raw -> if (raw.all { it.isDigit() || it == '.' }) text = raw }) } }
        field().performTextInputSelection(TextRange(1))
        field().performTextInput("2")
        rule.waitForIdle()
        assertEquals("121.00", text)
        assertEquals(TextRange(2), selection())
        field().performTextInput("a")
        rule.waitForIdle()
        assertEquals("121.00", text)
        assertEquals("121.00", field().fetchSemanticsNode().config[SemanticsProperties.EditableText].text)
    }
}
