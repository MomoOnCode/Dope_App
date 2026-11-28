package com.momo.dope.ballistics

import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sqrt

/**
 * Shooting-site atmosphere. Station pressure is what a barometer reads at the site (not
 * altimeter / sea-level corrected). Density follows CIPM-2007, same as py-ballisticcalc.
 */
data class Atmosphere(
    val altitudeFt: Double,
    val pressureInHg: Double,
    val tempF: Double,
    val humidityPct: Double = 0.0,
) {
    val tempC: Double get() = (tempF - 32.0) * 5.0 / 9.0
    val pressureHpa: Double get() = pressureInHg * INHG_TO_HPA

    /** rho / rho_standard at the site. */
    val densityRatio: Double = airDensityKgM3(tempC, pressureHpa, humidityPct) / STD_DENSITY_METRIC

    /** Speed of sound at the site, fps. */
    val machFps: Double = machF(tempF)

    /** Density altitude (ft): the ICAO altitude whose standard density equals ours. */
    val densityAltitudeFt: Double get() = 145442.16 * (1.0 - densityRatio.pow(0.234969))

    /**
     * Density ratio and Mach speed (fps) at [heightFt] above the site, following the
     * standard lapse rate from site conditions. Fast path within 30 ft, like py-ballisticcalc.
     */
    fun densityAndMach(heightFt: Double): Pair<Double, Double> {
        if (heightFt > -30.0 && heightFt < 30.0) return densityRatio to machFps
        val t0K = tempC + C_TO_K
        var tC = heightFt * LAPSE_K_PER_FT + tempC
        if (tC < LOWEST_TEMP_C) tC = LOWEST_TEMP_C
        val tK = tC + C_TO_K
        val p = pressureHpa * (1.0 + LAPSE_K_PER_FT * heightFt / t0K).pow(PRESSURE_EXPONENT)
        val delta = (t0K * p) / (pressureHpa * tK)
        return (densityRatio * delta) to (sqrt(tK) * SPEED_OF_SOUND_METRIC * MPS_TO_FPS)
    }

    companion object {
        const val INHG_TO_HPA = 33.86388666667
        const val STD_DENSITY_METRIC = 1.2250
        const val STD_PRESSURE_INHG = 29.92
        const val STD_TEMP_F = 59.0
        const val C_TO_K = 273.15
        const val LAPSE_K_PER_FT = -0.0019812
        const val LAPSE_F_PER_FT = -3.56616e-3
        const val PRESSURE_EXPONENT = 5.255876
        const val SPEED_OF_SOUND_METRIC = 20.0467
        const val SPEED_OF_SOUND_IMPERIAL = 49.0223
        const val MPS_TO_FPS = 3.280839895013123
        const val LOWEST_TEMP_C = -90.0

        fun machF(tempF: Double): Double = sqrt(tempF + 459.67) * SPEED_OF_SOUND_IMPERIAL

        fun standardTempF(altitudeFt: Double) = STD_TEMP_F + altitudeFt * LAPSE_F_PER_FT

        fun standardPressureInHg(altitudeFt: Double): Double {
            val altM = altitudeFt * 0.3048
            val hpa = 1013.25 * (1.0 + (-6.5e-3) * altM / (15.0 + C_TO_K)).pow(PRESSURE_EXPONENT)
            return hpa / INHG_TO_HPA
        }

        /** ICAO standard atmosphere at an altitude, optionally with a non-standard temperature. */
        fun icao(altitudeFt: Double, tempF: Double = standardTempF(altitudeFt), humidityPct: Double = 0.0) =
            Atmosphere(altitudeFt, standardPressureInHg(altitudeFt), tempF, humidityPct)

        /** CIPM-2007 moist-air density, kg/m^3. t in C, p in hPa, humidity in % (or fraction). */
        fun airDensityKgM3(tC: Double, pHpa: Double, humidity: Double): Double {
            val r = 8.314472
            val ma = 28.96546e-3
            val mv = 18.01528e-3
            var rh = humidity
            if (rh > 1.0) rh /= 100.0
            rh = rh.coerceIn(0.0, 1.0)
            val tK = tC + C_TO_K
            val p = pHpa * 100.0
            val psv = exp(1.2378847e-5 * tK * tK - 1.9121316e-2 * tK + 33.93711047 - 6.3431645e3 / tK)
            val f = 1.00062 + 3.14e-8 * p + 5.6e-7 * tC * tC
            val pv = rh * f * psv
            val xv = pv / p
            val tl = tK - C_TO_K
            val z = 1.0 - (p / tK) * (1.58123e-6 + -2.9331e-8 * tl + 1.1043e-10 * tl * tl +
                    (5.707e-6 + -2.051e-8 * tl) * xv + (1.9898e-4 + -2.376e-6 * tl) * xv * xv) +
                    (p / tK) * (p / tK) * (1.83e-11 + -0.765e-8 * xv * xv)
            return (p * ma) / (z * r * tK) * (1.0 - xv * (1.0 - mv / ma))
        }
    }
}
