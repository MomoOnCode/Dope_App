package com.momo.dope.ballistics

import org.junit.Test

class WindClockTest {
    @Test
    fun headTailCrossAt55() {
        val atmo = Atmosphere(487.205, 29.359, 46.7, 67.0)
        val base = ShotSpec(Projectile(DragModel.G7, 0.300, 155.0, 0.284, 1.514), 3000.0, 1.95, 9.25, 100.0, atmo, atmo)
        for (clock in listOf(12.0, 6.0, 3.0, 9.0, 1.5)) {
            val s = base.copy(wind = Wind.fromClock(60.0, clock))
            val p6 = Solver.at(s, 432.0)!!; val p10 = Solver.at(s, 1000.0)!!
            println("clock %4.1f  432yd: elev U%.2f wind %+.2f   1000yd: elev U%.2f wind %+.2f".format(clock, p6.dropMil, p6.windMil, p10.dropMil, p10.windMil))
        }
    }
}
