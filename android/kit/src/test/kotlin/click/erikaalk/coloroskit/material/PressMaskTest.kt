package click.erikaalk.coloroskit.material

import androidx.compose.foundation.interaction.HoverInteraction
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.ui.geometry.Offset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** 按压蒙层只对真实的按下 / 松手 / 取消起反应；滚动取消不补到 70%，否则手指底下那行会闪一下。 */
class PressMaskTest {
    private val press = PressInteraction.Press(Offset.Zero)

    @Test
    fun press_showsMask() = assertEquals(listOf(1f), pressMaskTargets(press, 0f, 0.7f))

    @Test
    fun quickTapRelease_topsUpToMinThenFades() = assertEquals(listOf(0.7f, 0f), pressMaskTargets(PressInteraction.Release(press), 0.2f, 0.7f))

    @Test
    fun longPressRelease_justFades() = assertEquals(listOf(0f), pressMaskTargets(PressInteraction.Release(press), 0.9f, 0.7f))

    @Test
    fun scrollCancel_fadesWithoutTopUp() = assertEquals(listOf(0f), pressMaskTargets(PressInteraction.Cancel(press), 0.2f, 0.7f))

    @Test
    fun otherInteractions_ignored() = assertNull(pressMaskTargets(HoverInteraction.Enter(), 0f, 0.7f))
}
