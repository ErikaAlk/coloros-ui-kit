package click.erikaalk.coloroskit.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** 大标题吸附：停在内容末尾时不动，否则短页面一松手就弹回顶部、底下几行永远看不到。 */
class LargeTitleSnapTest {
    @Test
    fun belowHalf_backToExpanded() = assertEquals(-40f, largeTitleSnapDelta(40f, 150f, atEnd = false))

    @Test
    fun pastHalf_collapse() = assertEquals(50f, largeTitleSnapDelta(100f, 150f, atEnd = false))

    @Test
    fun atEndOfShortPage_stays() {
        assertNull(largeTitleSnapDelta(40f, 150f, atEnd = true))
        assertNull(largeTitleSnapDelta(100f, 150f, atEnd = true))
    }

    @Test
    fun outsideTitleRange_noSnap() {
        assertNull(largeTitleSnapDelta(0f, 150f, atEnd = false))
        assertNull(largeTitleSnapDelta(300f, 150f, atEnd = false))
    }
}
