package click.erikaalk.coloroskit.motion

import androidx.compose.runtime.MonotonicFrameClock
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.Velocity
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.yield
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.max

/** 越界回弹在松手 / 再次拖动时的行为。三条都在 PJZ110 录屏里出过问题（2026-09-25）。 */
class OverscrollFlingTest {

    /** 每次要帧就前进 16ms，并让出一次，好让观察协程插进来看偏移。 */
    private class StepClock : MonotonicFrameClock {
        private var now = 0L
        override suspend fun <R> withFrameNanos(onFrame: (Long) -> R): R {
            yield()
            now += 16_000_000L
            return onFrame(now)
        }
    }

    private fun effect() = CoBounceOverscroll().apply { size = IntSize(1440, 3168) }

    /** performFling 返回的是「消耗了多少」：列表中间速度全被吃掉，不该再回弹（这里没有帧时钟，走进回弹就抛异常）。 */
    @Test
    fun flingFullyConsumedMidList_noBounce() = runBlocking {
        val e = effect()
        e.applyToFling(Velocity(0f, -12000f)) { it }
        assertEquals(Offset.Zero, e.offset)
    }

    /** 在顶部拉出 100px 后快速一甩松手：从 100 直接收回，不能被松手速度再甩出去。 */
    @Test
    fun releaseWhileOverscrolled_springsBackWithoutThrowingFurther() = runBlocking(StepClock()) {
        val e = effect()
        e.offset = Offset(0f, 100f)
        var farthest = 0f
        val watch = launch { while (isActive) { farthest = max(farthest, e.offset.y); yield() } }
        e.applyToFling(Velocity(0f, 15000f)) { error("越界中松手不该再惯性滚动") }
        watch.cancel()
        assertTrue("被甩到了 $farthest", farthest <= 100.5f)
        assertEquals(0f, e.offset.y, 0.5f)
    }

    /** 在顶部拉出 100px 后往回（往内容方向）快速一甩：这一甩要交给列表惯性，不能丢掉只剩回弹。 */
    @Test
    fun inwardFlingWhileOverscrolled_stillFlingsTheList() = runBlocking(StepClock()) {
        val e = effect()
        e.offset = Offset(0f, 100f)
        var flung: Velocity? = null
        e.applyToFling(Velocity(0f, -15000f)) { v -> flung = v; v }
        assertEquals(Velocity(0f, -15000f), flung)
        assertEquals(0f, e.offset.y, 0.5f)
    }

    /** 回弹进行中手指又拖：回弹动画要立刻停，偏移只听手指的。否则两边互相拽，偏移归不了零，下一甩会被回弹吃掉。 */
    @Test
    fun dragDuringSpringBack_stopsTheAnimation() = runBlocking(StepClock()) {
        val e = effect()
        e.offset = Offset(0f, 300f)
        val springBack = launch { e.applyToFling(Velocity.Zero) { error("不该惯性滚动") } }
        repeat(3) { yield() }
        // 手指往上滑 50px：先收越界，列表在顶部这里不滚
        e.applyToScroll(Offset(0f, -50f), NestedScrollSource.UserInput) { Offset.Zero }
        val afterDrag = e.offset.y
        repeat(20) { yield() }
        assertTrue("回弹动画还在跑", springBack.isCompleted)
        assertEquals(afterDrag, e.offset.y, 0.01f)
    }
}
