package click.erikaalk.coloroskit.components

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AdaptiveToolbarTest {
    @get:Rule val rule = createComposeRule()

    @Test
    fun itemRemovalKeepsPendingItemAndSurvivesInterruptedInsertion() {
        val labels = mutableStateOf(listOf("复制", "分享"))
        rule.setContent {
            CoFloatingToolbar(groups = listOf(labels.value.map { CoToolbarAction(it, {}) }))
        }
        rule.mainClock.autoAdvance = false
        rule.runOnIdle { labels.value = listOf("复制") }
        rule.mainClock.advanceTimeBy(100)
        rule.onNodeWithText("分享").assertExists()
        rule.mainClock.advanceTimeBy(150)
        rule.runOnIdle { labels.value = listOf("复制", "收藏") }
        rule.mainClock.advanceTimeBy(2000)
        rule.onNodeWithText("分享").assertDoesNotExist()
        rule.onNodeWithText("收藏").assertExists()
    }
}
