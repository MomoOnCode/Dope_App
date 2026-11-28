package com.momo.dope.reticle

import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Vortex EBR-7C MRAD reticle geometry (Strike Eagle 5-25x56 FFP), from Vortex reticle manual M-00271-0.
 * All values in mils. Origin at the centre dot, +x right, +y DOWN (hold-over direction).
 */
object Ebr7c {
    const val CENTER_DOT = 0.04
    const val LINE = 0.03
    const val GAP = 0.10
    const val H_STADIA_END = 8.0
    const val V_STADIA_END = 10.0
    const val POST_START = 10.0
    const val POST_THICK = 0.5
    const val BOTTOM_POST_START = 11.0
    const val TREE_DOT_SPACING = 0.2
    const val TREE_FIRST_DOT = 0.4
    const val DOT_SMALL = 0.06
    const val DOT_LARGE = 0.09

    /** Half-width of tree row n (1..10). */
    fun rowHalfWidth(row: Int): Double = when (row) {
        1, 2 -> 2.0
        3, 4 -> 3.0
        5, 6 -> 4.0
        7, 8 -> 5.0
        else -> 6.0
    }

    /** A hash mark on a stadia line. [pos] along the line; [a]/[b] extents on either side (perpendicular). */
    data class Tick(val pos: Double, val before: Double, val after: Double, val width: Double = LINE)

    /** Horizontal stadia ticks for one side (positive positions; mirror for the other). before = above, after = below. */
    val horizontalTicks: List<Tick> by lazy {
        val t = ArrayList<Tick>()
        // 0..4: 0.2 pitch above-only, 0.5 below-only, whole numbers full cross
        var i = 1
        while (i <= 20) {
            val p = i * 0.2
            val r = (p * 10).roundToInt()
            when {
                r % 10 == 0 -> t.add(Tick(p, 0.5, 0.5, 0.05))
                r % 10 == 5 -> t.add(Tick(p, 0.0, 0.30, 0.05))
                else -> t.add(Tick(p, 0.25, 0.0))
            }
            i++
        }
        // half-mil ticks 0.5, 1.5, 2.5, 3.5 below the line
        for (h in listOf(0.5, 1.5, 2.5, 3.5)) t.add(Tick(h, 0.0, 0.30, 0.05))
        // 4..8: 0.1 pitch symmetric
        var k = 41
        while (k <= 80) {
            val p = k / 10.0
            val ext = when {
                k % 10 == 0 -> 0.25
                k % 10 == 5 -> 0.15
                else -> 0.10
            }
            t.add(Tick(p, ext, ext))
            k++
        }
        t
    }
    val horizontalNumbers = listOf(1, 2, 3, 4, 6, 8)

    /** Vertical stadia ticks going UP (positive = mils above centre). before = left, after = right. */
    val upTicks: List<Tick> by lazy {
        val t = ArrayList<Tick>()
        for (h in 1..8) { // 0.5 .. 4.0
            val p = h * 0.5
            t.add(if (h % 2 == 0) Tick(p, 0.25, 0.25) else Tick(p, 0.15, 0.15))
        }
        var k = 41
        while (k <= 100) {
            val p = k / 10.0
            val ext = when {
                k % 10 == 0 -> 0.25
                k % 10 == 5 -> 0.15
                else -> 0.10
            }
            t.add(Tick(p, ext, ext))
            k++
        }
        t
    }
    val upNumbers = listOf(2, 4, 6, 8, 10)

    /** Vertical stadia ticks going DOWN (positive = mils below centre). */
    val downTicks: List<Tick> by lazy {
        (1..20).map { h ->
            val p = h * 0.5
            if (h % 2 == 0) Tick(p, 0.20, 0.20) else Tick(p, 0.10, 0.10)
        }
    }

    /** Tree dots for one side of a row: list of (x, diameter). Mirror for the other side. */
    fun rowDots(row: Int): List<Pair<Double, Double>> {
        val half = rowHalfWidth(row)
        val out = ArrayList<Pair<Double, Double>>()
        var x = TREE_FIRST_DOT
        while (x <= half + 1e-9) {
            val whole = abs(x - x.roundToInt()) < 1e-6
            out.add(x to if (whole) DOT_LARGE else DOT_SMALL)
            x += TREE_DOT_SPACING
        }
        return out
    }

    /** Human description of a reticle hold point, in reticle language. */
    fun describe(x: Double, y: Double): String {
        val vert = when {
            abs(y) < 0.05 -> "on the horizontal line"
            y < 0 -> "${fmt(-y)} above centre on the vertical"
            else -> {
                val row = y.roundToInt().coerceIn(1, 10)
                val d = y - row
                when {
                    abs(d) < 0.05 -> "row $row"
                    d > 0 -> "row $row + ${fmt(d)} below"
                    else -> "row $row - ${fmt(-d)} above"
                }
            }
        }
        val side = if (x < 0) "left" else "right"
        val ax = abs(x)
        val horiz = when {
            ax < 0.05 -> "on the vertical line"
            y >= 0.5 -> {
                val n = (ax / TREE_DOT_SPACING).roundToInt() // dot index where 0.4 = 2
                val dotNum = n - 1
                val near = n * TREE_DOT_SPACING
                val off = ax - near
                val base = if (dotNum >= 1) "${fmt(ax)} $side (dot $dotNum" else "${fmt(ax)} $side (before dot 1"
                base + (if (abs(off) >= 0.05) ", ${if (off > 0) "+" else "-"}${fmt(abs(off))}" else "") + ")"
            }
            else -> {
                val pitch = if (ax < 4.0) 0.2 else 0.1
                val n = (ax / pitch).roundToInt()
                val off = ax - n * pitch
                "${fmt(ax)} $side (hash $n" + (if (abs(off) >= 0.05) ", ${if (off > 0) "+" else "-"}${fmt(abs(off))}" else "") + ")"
            }
        }
        return "$vert, $horiz"
    }

    private fun fmt(v: Double) = String.format(java.util.Locale.US, "%.1f", v)
}
