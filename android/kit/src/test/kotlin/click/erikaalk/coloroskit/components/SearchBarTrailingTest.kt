package click.erikaalk.coloroskit.components

import org.junit.Assert.assertEquals
import org.junit.Test

/** 编辑态弹簧过冲时尾部（外部圆钮组 + “取消”）总宽保持线性：COUI 按 max/min 宽度插值胶囊，过冲只按两者差值放大。 */
class SearchBarTrailingTest {
    private fun total(p: Float, outer: Int, cancel: Int) =
        outer * (1f - p).coerceAtLeast(0f) + cancel * coTrailingFraction(p, outer, cancel)

    @Test
    fun overshootStaysLinearInProgress() {
        val outer = 150; val cancel = 210
        for (p in listOf(0f, 0.3f, 1f, 1.028f, 1.1f)) assertEquals(outer + (cancel - outer) * p, total(p, outer, cancel), 1e-3f)
    }

    @Test
    fun withoutOuterButtonsCancelOvershootsAsBefore() {
        assertEquals(1.028f, coTrailingFraction(1.028f, 0, 210), 1e-6f)
        assertEquals(0.5f, coTrailingFraction(0.5f, 150, 210), 1e-6f)
    }
}

class SearchBarShadowTest {
    @Test
    fun editOnlyFadesInAfterEightyPercent() {
        assertEquals(0f, coSearchShadowFraction(CoSearchBarShadow.EditOnly, 0f), 0f)
        assertEquals(0f, coSearchShadowFraction(CoSearchBarShadow.EditOnly, 0.8f), 1e-6f)
        assertEquals(0.5f, coSearchShadowFraction(CoSearchBarShadow.EditOnly, 0.9f), 1e-5f)
        assertEquals(1f, coSearchShadowFraction(CoSearchBarShadow.EditOnly, 1.03f), 1e-6f)
        assertEquals(1f, coSearchShadowFraction(CoSearchBarShadow.Always, 0f), 0f)
        assertEquals(0f, coSearchShadowFraction(CoSearchBarShadow.None, 1f), 0f)
    }
}
