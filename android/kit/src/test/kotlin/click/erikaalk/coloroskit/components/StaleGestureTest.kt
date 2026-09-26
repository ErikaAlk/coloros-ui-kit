package click.erikaalk.coloroskit.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeRight
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * 手势协程（pointerInput）第一次触摸时才启动，之后只在 key 变化时重启（Compose 1.12：lambda 换了实例不算），
 * 里面直接读的参数一直停在启动那次组合的值。会变的参数要进 key 或走 rememberUpdatedState。
 * 所以每条都要先摸一次把协程起起来、再改参数、再摸：改完参数才第一次摸的话协程拿到的就是新值，测不出问题。
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class StaleGestureTest {
    @get:Rule val rule = createComposeRule()

    /** bird_alarm 发现：闹钟卡片上的开关每次启动只能切一次，第二次点没反应。 */
    @Test
    fun switch_togglesBackAndForth() {
        var checked by mutableStateOf(false)
        rule.setContent { CoSwitch(checked, { checked = it }, Modifier.testTag("switch")) }
        for (expected in listOf(true, false, true)) {
            rule.onNodeWithTag("switch").performClick()
            rule.waitForIdle()
            assertEquals(expected, checked)
        }
    }

    /** 甩动途中上报的是滑块走到的位置，不是组件第一次组合时的 value。 */
    @Test
    fun seekBar_flingReportsWhereItGoes() {
        var value by mutableFloatStateOf(0f)
        rule.setContent { Box(Modifier.width(300.dp)) { CoSeekBar(value, { value = it }, Modifier.testTag("bar")) } }
        rule.onNodeWithTag("bar").performTouchInput { swipeRight(width * 0.1f, width * 0.5f, durationMillis = 50) }
        rule.waitForIdle()
        assertTrue("甩动后 value = $value，应在松手处 0.5 之后", value > 0.5f)
    }

    /** 点上 / 下行各走一格，用的是当前的范围：范围变大后不能还按旧的末尾截住。 */
    @Test
    fun numberPicker_tapUsesCurrentRange() {
        var range by mutableStateOf(0..4)
        var value by mutableIntStateOf(4)
        rule.setContent { CoNumberPicker(value, { value = it }, range, Modifier.testTag("picker")) }
        val picker = rule.onNodeWithTag("picker")
        picker.performTouchInput { click(Offset(centerX, 1f)) } // 上一行
        rule.waitForIdle()
        assertEquals(3, value)
        range = 0..9
        rule.waitForIdle()
        repeat(2) {
            picker.performTouchInput { click(Offset(centerX, height - 1f)) } // 下一行
            rule.waitForIdle()
        }
        assertEquals(5, value)
    }

    /** 点底栏派发给当前这次组合传进来的 onSelect。 */
    @Test
    fun navBar_selectsWithLatestCallback() {
        val items = listOf(CoNavItem("甲") { _, _ -> }, CoNavItem("乙") { _, _ -> })
        var generation by mutableIntStateOf(0)
        val log = mutableListOf<String>()
        rule.setContent {
            val g = generation
            CoFloatingNavigationBar(items, 0, { log += "$g:$it" })
        }
        rule.onNodeWithText("乙").performClick()
        rule.waitForIdle()
        generation = 1
        rule.waitForIdle()
        rule.onNodeWithText("乙").performClick()
        rule.waitForIdle()
        assertEquals(listOf("0:1", "1:1"), log)
    }
}
