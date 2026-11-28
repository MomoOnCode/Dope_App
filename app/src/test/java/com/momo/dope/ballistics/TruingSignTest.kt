package com.momo.dope.ballistics

import org.junit.Assert.assertTrue
import org.junit.Test

class TruingSignTest {
    private val atmo = Atmosphere(487.0, 29.36, 47.0, 66.0)
    private val spec = ShotSpec(Projectile(DragModel.G7, 0.300, 155.0, 0.284, 1.514), 3000.0, 1.95, 9.25, 100.0, atmo, atmo)

    @Test
    fun hitLowMeansSlowerBullet() {
        val predicted = Solver.at(spec, 600.0)!!.dropMil           // what the app says to dial
        val dialed = predicted
        val impact = -0.3                                          // group centre 0.3 mil LOW
        val observed = dialed - impact                             // = predicted + 0.3: needed more up
        val mv = Solver.trueMuzzleVelocity(spec, 600.0, observed)
        println("predicted U%.2f, hit %.1f -> needed U%.2f -> MV %.0f (was 3000)".format(predicted, impact, observed, mv))
        assertTrue("hit low must lower MV, got $mv", mv < 3000.0)

        val impactHigh = +0.3
        val mvHigh = Solver.trueMuzzleVelocity(spec, 600.0, dialed - impactHigh)
        println("hit +0.3 high -> MV %.0f".format(mvHigh))
        assertTrue(mvHigh > 3000.0)
    }
}
