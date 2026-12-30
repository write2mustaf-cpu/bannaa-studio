package ai.m3ecanvas

import ai.m3ecanvas.core.Rect
import ai.m3ecanvas.core.snapDelta
import org.junit.Assert.assertEquals
import org.junit.Test

/** Alignment guides only work if the snap pulls a dragged part onto its neighbour and leaves it alone otherwise. */
class SnapTest {

    @Test
    fun aNearEdgeSnapsOntoTheNeighbour() {
        val moving = Rect(100, 300, 300, 360)
        val other = Rect(104, 40, 304, 120)
        val (dx, _) = snapDelta(moving, listOf(other))
        assertEquals("a 4dp gap must snap the two left edges together", 4, dx)
    }

    @Test
    fun aFarEdgeIsLeftAlone() {
        val moving = Rect(100, 300, 300, 360)
        val other = Rect(160, 40, 190, 120)
        val (dx, dy) = snapDelta(moving, listOf(other))
        assertEquals("nothing within the threshold, so no horizontal pull", 0, dx)
        assertEquals("nothing within the threshold, so no vertical pull", 0, dy)
    }

    @Test
    fun aBottomEdgeSnapsToTheTopOfTheNextPart() {
        val moving = Rect(40, 100, 200, 208)
        val other = Rect(400, 212, 560, 300)
        val (_, dy) = snapDelta(moving, listOf(other))
        assertEquals("a 4dp gap between the bottom and the next part must snap", 4, dy)
    }
}
