package click.erikaalk.coloroskit.components

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.Modifier
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.util.Locale

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class CalendarTimeLimitTest {
    @get:Rule val rule = createComposeRule()

    @Test
    fun yearSelectionClampsLeapDayAndReturnsToThatMonth() {
        var date by mutableStateOf(LocalDate.of(2028, 2, 29))
        var month by mutableStateOf(YearMonth.of(2028, 2))
        rule.setContent {
            CoCalendarPicker(date, { date = it }, month, { month = it }, min = LocalDate.of(2028, 2, 1),
                max = LocalDate.of(2030, 3, 31), locale = Locale.CHINA)
        }
        rule.onNodeWithContentDescription("2028年2月").performClick()
        rule.onNode(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "2028年"))
            .performTouchInput { click(Offset(centerX, height - 1f)) }
        rule.waitForIdle()
        assertEquals(LocalDate.of(2029, 2, 28), date)
        assertEquals(YearMonth.of(2029, 2), month)
        rule.onNodeWithContentDescription("2029年2月").performClick()
        rule.onNodeWithContentDescription("2029年2月28日").assertExists()
    }

    @Test
    fun pickerReportsOneStopAndDisabledPickerDoesNotChange() {
        var value by mutableStateOf(12)
        var enabled by mutableStateOf(true)
        val stops = mutableListOf<Int>()
        rule.setContent {
            CoNumberPicker(value, { value = it }, 0..23, Modifier.testTag("wheel"), enabled = enabled, unitText = "时", onScrollStopped = { stops += it })
        }
        rule.onNodeWithTag("wheel").performTouchInput { click(Offset(centerX, height - 1f)) }
        rule.waitForIdle()
        assertEquals(13, value)
        assertEquals(listOf(13), stops)
        rule.runOnIdle { enabled = false }
        rule.onNodeWithTag("wheel").performTouchInput { click(Offset(centerX, height - 1f)) }
        rule.waitForIdle()
        assertEquals(13, value)
        assertEquals(listOf(13), stops)
    }

    @Test
    fun disabledTimeLimitKeepsItsCombinedState() {
        var time by mutableStateOf(LocalTime.of(13, 24))
        rule.setContent {
            CoTimeLimitPicker(time, { time = it }, is24Hour = false, locale = Locale.CHINA, showLabels = true, showUnits = false, enabled = false)
        }
        rule.onNodeWithContentDescription("分钟").performTouchInput { click(Offset(centerX, height - 1f)) }
        rule.waitForIdle()
        assertEquals(LocalTime.of(13, 24), time)
        rule.onNode(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "下午，1时，24分")).assertExists()
    }

    @Test
    fun accessibleTargetCommitsOnceAndCancelsPendingMotion() {
        var value by mutableStateOf(33)
        val changes = mutableListOf<Int>()
        val stops = mutableListOf<Int>()
        rule.setContent {
            CoNumberPicker(value, { value = it; changes += it }, 0..59, Modifier.testTag("wheel"),
                wrap = true, onScrollStopped = { stops += it })
        }
        rule.mainClock.autoAdvance = false
        val wheel = rule.onNodeWithTag("wheel")
        wheel.performTouchInput { click(Offset(centerX, height - 1f)) }
        wheel.performSemanticsAction(SemanticsActions.SetProgress) { it(50f) }
        assertEquals(50, value)
        rule.mainClock.advanceTimeBy(2000)
        assertEquals(listOf(50), changes)
        assertEquals(listOf(50), stops)
        wheel.performSemanticsAction(SemanticsActions.SetProgress) { it(2f) }
        rule.mainClock.advanceTimeBy(2000)
        assertEquals(2, value)
        assertEquals(listOf(50, 2), changes)
        assertEquals(changes, stops)
    }

    @Test
    fun externalValueReplacesRunningWheelAnimation() {
        var value by mutableStateOf(4)
        val stops = mutableListOf<Int>()
        rule.setContent {
            CoNumberPicker(value, { value = it }, 0..30, Modifier.testTag("wheel"), onScrollStopped = { stops += it })
        }
        rule.mainClock.autoAdvance = false
        rule.onNodeWithTag("wheel").performTouchInput { click(Offset(centerX, height - 1f)) }
        rule.mainClock.advanceTimeBy(80)
        rule.runOnIdle { value = 20 }
        rule.mainClock.advanceTimeBy(2000)
        assertEquals(20, value)
        assertEquals(emptyList<Int>(), stops)
    }
}
