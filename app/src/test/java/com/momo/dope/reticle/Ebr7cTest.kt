package com.momo.dope.reticle

import com.momo.dope.ballistics.Wind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class Ebr7cTest {
    @Test
    fun treeRowsHaveExpectedDotCounts() {
        val expected = listOf(9, 9, 14, 14, 19, 19, 24, 24, 29, 29)
        for (row in 1..10) assertEquals("row $row", expected[row - 1], Ebr7c.rowDots(row).size)
        // whole-mil dots are the large ones
        val r5 = Ebr7c.rowDots(5)
        assertEquals(Ebr7c.DOT_LARGE, r5.first { it.first == 1.0 }.second, 0.0)
        assertEquals(Ebr7c.DOT_SMALL, r5.first { it.first == 0.4 }.second, 0.0)
    }

    @Test
    fun describeReadsReticleLanguage() {
        assertEquals("row 4, 0.8 left (dot 3)", Ebr7c.describe(-0.8, 4.0))
        assertEquals("on the horizontal line, 0.8 right (hash 4)", Ebr7c.describe(0.8, 0.0))
        assertTrue(Ebr7c.describe(1.25, 6.3).startsWith("row 6 + 0.3 below"))
    }

    @Test
    fun clockConvention() {
        assertEquals(270.0, Wind.fromClock(10.0, 3.0).fromDeg, 1e-9)   // from the right
        assertEquals(90.0, Wind.fromClock(10.0, 9.0).fromDeg, 1e-9)    // from the left
        assertEquals(180.0, Wind.fromClock(10.0, 12.0).fromDeg, 1e-9)  // headwind
        assertTrue(Wind.fromClock(10.0, 9.0).crossFps > 0)             // pushes bullet right
    }
}
