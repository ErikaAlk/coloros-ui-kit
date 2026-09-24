package click.erikaalk.coloroskit.components

import org.junit.Assert.assertEquals
import org.junit.Test

/** 段宽分配照 COUI calculateChildrenWidths。 */
class DistributeTest {
    @Test
    fun allNarrowerThanShare_equalWidths() = assertEquals(listOf(100, 100, 100), distribute(listOf(52, 60, 70), 300))

    @Test
    fun wideSegmentKeepsWidth_restGoesToOthers() = assertEquals(listOf(100, 114, 108), distribute(listOf(52, 66, 108), 322))

    @Test
    fun overflow_wideSegmentsSplitRemainder() = assertEquals(listOf(52, 124, 124), distribute(listOf(52, 200, 300), 300))
}
