package com.momo.dope.ballistics

import kotlin.math.abs
import kotlin.math.sign

/**
 * Monotone cubic (PCHIP, Fritsch–Carlson) interpolator. Mirrors py-ballisticcalc's
 * `pchip_prepare` / `pchip_eval` so drag curves evaluate identically.
 */
class Pchip(private val xs: DoubleArray, ys: DoubleArray) {
    private val a: DoubleArray
    private val b: DoubleArray
    private val c: DoubleArray
    private val d: DoubleArray

    init {
        require(xs.size == ys.size && xs.size >= 2) { "need >= 2 matching points" }
        val n = xs.size
        val h = DoubleArray(n - 1) { xs[it + 1] - xs[it] }
        val delta = DoubleArray(n - 1) { (ys[it + 1] - ys[it]) / h[it] }
        val m = DoubleArray(n)
        if (n == 2) {
            m[0] = delta[0]; m[1] = delta[0]
        } else {
            for (i in 1 until n - 1) {
                val d0 = delta[i - 1]
                val d1 = delta[i]
                m[i] = if (d0 == 0.0 || d1 == 0.0 || sign(d0) != sign(d1)) 0.0 else {
                    val w1 = 2 * h[i] + h[i - 1]
                    val w2 = h[i] + 2 * h[i - 1]
                    (w1 + w2) / (w1 / d0 + w2 / d1)
                }
            }
            var m0 = ((2 * h[0] + h[1]) * delta[0] - h[0] * delta[1]) / (h[0] + h[1])
            if (sign(m0) != sign(delta[0])) m0 = 0.0 else if (abs(m0) > 3 * abs(delta[0])) m0 = 3 * delta[0]
            m[0] = m0
            val dn2 = delta[n - 2]
            val dn3 = delta[n - 3]
            var mn = ((2 * h[n - 2] + h[n - 3]) * dn2 - h[n - 2] * dn3) / (h[n - 2] + h[n - 3])
            if (sign(mn) != sign(dn2)) mn = 0.0 else if (abs(mn) > 3 * abs(dn2)) mn = 3 * dn2
            m[n - 1] = mn
        }
        a = DoubleArray(n - 1); b = DoubleArray(n - 1); c = DoubleArray(n - 1); d = DoubleArray(n - 1)
        for (i in 0 until n - 1) {
            val y0 = ys[i]; val y1 = ys[i + 1]; val hi = h[i]
            val m0 = m[i]; val m1 = m[i + 1]
            a[i] = y0
            b[i] = m0
            c[i] = (3 * (y1 - y0) - (2 * m0 + m1) * hi) / (hi * hi)
            d[i] = (2 * (y0 - y1) + (m0 + m1) * hi) / (hi * hi * hi)
        }
    }

    fun eval(x: Double): Double {
        val n = xs.size
        var lo = 0
        var hi = n - 2
        if (x <= xs[0]) hi = 0
        else if (x >= xs[n - 1]) lo = n - 2
        else {
            while (lo < hi) {
                val mid = (lo + hi + 1) ushr 1
                if (xs[mid] <= x) lo = mid else hi = mid - 1
            }
            hi = lo
        }
        val i = lo
        val dx = x - xs[i]
        return a[i] + dx * (b[i] + dx * (c[i] + dx * d[i]))
    }
}
