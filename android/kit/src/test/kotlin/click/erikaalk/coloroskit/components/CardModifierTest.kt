package click.erikaalk.coloroskit.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicText
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertLeftPositionInRootIsEqualTo
import androidx.compose.ui.test.assertWidthIsEqualTo
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** cardModifier 作用在卡片本身：共享元素转场要贴合卡片边界，不能带上行的左右外边距。 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class CardModifierTest {
    @get:Rule val rule = createComposeRule()

    @Test
    fun listItem_cardModifierExcludesTheSideMargin() {
        rule.setContent {
            Box(Modifier.width(300.dp)) {
                CoListItem("微信", CoCardPosition.Full, cardModifier = Modifier.testTag("card"))
            }
        }
        rule.onNodeWithTag("card").assertLeftPositionInRootIsEqualTo(16.dp).assertWidthIsEqualTo(268.dp)
    }

    @Test
    fun cardRow_cardModifierExcludesTheSideMargin() {
        rule.setContent {
            Box(Modifier.width(300.dp)) {
                CoCardRow(CoCardPosition.Full, cardModifier = Modifier.testTag("card")) { BasicText("资料") }
            }
        }
        rule.onNodeWithTag("card").assertLeftPositionInRootIsEqualTo(16.dp).assertWidthIsEqualTo(268.dp)
    }
}
