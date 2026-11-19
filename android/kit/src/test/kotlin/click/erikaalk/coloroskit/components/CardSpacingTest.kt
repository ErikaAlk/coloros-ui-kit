package click.erikaalk.coloroskit.components

import androidx.compose.ui.geometry.Rect
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.unit.dp
import click.erikaalk.coloroskit.CoText
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLooper

/** DESIGN §6.1：框和框不许贴在一起。density 取 3（PJZ110 当前设置）。 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class CardSpacingTest {
    @get:Rule val rule = createComposeRule()
    private val d = 3f

    /** 真组件：两张 CoCard 直接叠在一起会被报出来，隔开 12dp 后不再报。 */
    @Test fun composedCardsAreChecked() {
        val reports = mutableListOf<String>()
        CoCardSpacing.enabled = true
        CoCardSpacing.strict = false
        CoCardSpacing.onViolation = { reports += it }
        var gap by mutableStateOf(0)
        try {
            rule.setContent {
                Column {
                    CoCard { CoText("一") }
                    Spacer(Modifier.height(gap.dp))
                    CoListItem("二", CoCardPosition.Full)
                }
            }
            rule.waitForIdle()
            ShadowLooper.idleMainLooper(CoCardSpacing.SETTLE_MS + 50, java.util.concurrent.TimeUnit.MILLISECONDS)
            assertEquals(1, reports.size)
            reports.clear()
            gap = 12
            rule.waitForIdle()
            ShadowLooper.idleMainLooper(CoCardSpacing.SETTLE_MS + 50, java.util.concurrent.TimeUnit.MILLISECONDS)
            assertTrue(reports.toString(), reports.isEmpty())
        } finally {
            CoCardSpacing.enabled = null
            CoCardSpacing.onViolation = {}
        }
    }

    /** 对话框里放卡片直接报。 */
    @Test fun cardInDialogIsReported() {
        val reports = mutableListOf<String>()
        CoCardSpacing.enabled = true
        CoCardSpacing.onViolation = { reports += it }
        try {
            rule.setContent { CoNoCardZone("对话框") { CoListItem("选项", CoCardPosition.Full) } }
            rule.waitForIdle()
            assertTrue(reports.single().contains("对话框"))
        } finally {
            CoCardSpacing.enabled = null
            CoCardSpacing.onViolation = {}
        }
    }
    private fun card(top: Float, h: Float, left: Float = 16f, right: Float = 344f) = Rect(left * d, top * d, right * d, (top + h) * d)

    @Test fun twoFullCardsTouchingAreReported() {
        val (bad, msgs) = cardSpacingViolations(mapOf("a" to (CoCardPosition.Full to card(0f, 52f)), "b" to (CoCardPosition.Full to card(52f, 52f))), d)
        assertEquals(setOf("a", "b"), bad)
        assertTrue(msgs.single().contains("12dp"))
    }

    @Test fun cardsCloserThanTwelveAreReported() {
        val (bad, _) = cardSpacingViolations(mapOf("a" to (CoCardPosition.Full to card(0f, 52f)), "b" to (CoCardPosition.Full to card(60f, 52f))), d)
        assertEquals(2, bad.size)
    }

    @Test fun twelveDpApartIsFine() {
        val (bad, _) = cardSpacingViolations(mapOf("a" to (CoCardPosition.Full to card(0f, 52f)), "b" to (CoCardPosition.Full to card(64f, 52f))), d)
        assertTrue(bad.isEmpty())
    }

    @Test fun rowsOfOneGroupMayTouch() {
        val cards = mapOf(
            "h" to (CoCardPosition.Head to card(0f, 50f)),
            "m" to (CoCardPosition.Middle to card(50f, 48f)),
            "t" to (CoCardPosition.Tail to card(98f, 50f)),
        )
        assertTrue(cardSpacingViolations(cards, d).first.isEmpty())
    }

    @Test fun tailFollowedByHeadIsTwoCards() {
        val cards = mapOf("t" to (CoCardPosition.Tail to card(0f, 50f)), "h" to (CoCardPosition.Head to card(50f, 50f)))
        assertEquals(2, cardSpacingViolations(cards, d).first.size)
    }

    @Test fun overlappingLayersAreIgnored() {
        // 转场中的两页、浮层盖在页面上：卡片互相重叠，不属于“贴在一起”
        val cards = mapOf("a" to (CoCardPosition.Full to card(0f, 200f)), "b" to (CoCardPosition.Full to card(100f, 200f)))
        assertTrue(cardSpacingViolations(cards, d).first.isEmpty())
    }

    @Test fun sideBySideNeedsEightDp() {
        val tight = mapOf("l" to (CoCardPosition.Full to card(0f, 80f, 16f, 176f)), "r" to (CoCardPosition.Full to card(0f, 80f, 180f, 344f)))
        assertEquals(2, cardSpacingViolations(tight, d).first.size)
        val ok = mapOf("l" to (CoCardPosition.Full to card(0f, 80f, 16f, 176f)), "r" to (CoCardPosition.Full to card(0f, 80f, 184f, 344f)))
        assertTrue(cardSpacingViolations(ok, d).first.isEmpty())
    }
}
