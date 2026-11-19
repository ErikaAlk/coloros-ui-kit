package click.erikaalk.coloroskit.motion

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import click.erikaalk.coloroskit.tokens.CoTokens
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PhotoTransitionTest {
    @get:Rule val rule = createComposeRule()

    private val container = Size(1000f, 2000f)
    private val image = Size(400f, 300f) // 横图，fit 后 1000 × 750，上下居中
    private val thumb = Rect(100f, 200f, 300f, 400f) // 正方形缩略图

    @Test
    fun frame_startsAsCenterCroppedThumbnailAndEndsFitted() {
        val start = coPhotoTransitionFrame(0f, thumb, image, container, 24f)
        assertEquals(thumb, start.clip)
        assertEquals(24f, start.cornerRadius)
        // 整图按 centerCrop 铺满缩略图：高对齐 200，宽 266.67，左右各超出 33.3
        assertEquals(200f, start.image.height, 0.01f)
        assertEquals(266.67f, start.image.width, 0.01f)
        assertEquals(thumb.center, start.image.center)

        val end = coPhotoTransitionFrame(1f, thumb, image, container, 24f)
        val fit = Rect(0f, 625f, 1000f, 1375f)
        assertEquals(fit, end.image)
        assertEquals(fit, end.clip)
        assertEquals(0f, end.cornerRadius)
    }

    @Test
    fun frame_withoutSourceStaysFitted() {
        val f = coPhotoTransitionFrame(0f, null, image, container, 24f)
        assertEquals(f.image, f.clip)
        assertEquals(1000f, f.image.width)
    }

    @Test
    fun polynomialCurves_matchGalleryEndpointsAndStayMonotonic() {
        for (curve in listOf(CoTokens.PhotoTransition.enterCurve, CoTokens.PhotoTransition.exitCurve)) {
            assertEquals(0f, curve.transform(0f), 1e-4f)
            assertEquals(1f, curve.transform(1f), 1e-4f)
            var last = 0f
            for (i in 1..100) {
                val v = curve.transform(i / 100f)
                assertTrue("t=${i / 100f} 回退", v >= last - 1e-4f)
                last = v
            }
        }
        // 相册打开曲线在 t = 0.5 时约 0.834（离线按系数计算）
        assertEquals(0.834f, CoTokens.PhotoTransition.enterCurve.transform(0.5f), 0.002f)
    }

    @Test
    fun closing_settlesAndRemovesContent() {
        var expanded by mutableStateOf(true)
        val settled = mutableListOf<Boolean>()
        rule.setContent {
            Box(Modifier.size(300.dp, 600.dp)) {
                CoPhotoTransition(expanded, Rect(10f, 10f, 110f, 110f), Size(4f, 3f), onSettled = { settled += it }) {
                    Box(Modifier.testTag("photo"))
                }
            }
        }
        rule.waitForIdle()
        rule.onNodeWithTag("photo").assertExists()
        assertEquals(listOf(true), settled)
        expanded = false
        rule.waitForIdle()
        rule.onNodeWithTag("photo").assertDoesNotExist()
        assertEquals(listOf(true, false), settled)
    }
}
