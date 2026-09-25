package click.erikaalk.coloroskit.motion

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.Velocity
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * performFling 返回的是「消耗了多少」。列表中间甩一下，速度全被列表吃掉，不该再有越界回弹。
 * 以前把返回值当成剩余速度，每次快速甩完都会拿整个甩动速度再弹一次。
 * （这里没有帧时钟：要是走进回弹动画，animate 会直接抛异常，测试就红。）
 */
class OverscrollFlingTest {
    @Test
    fun flingFullyConsumedMidList_noBounce() = runBlocking {
        val effect = CoBounceOverscroll()
        effect.applyToFling(Velocity(0f, -12000f)) { it }
        assertEquals(Offset.Zero, effect.offset)
    }
}
