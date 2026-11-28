package com.momo.dope.ballistics

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

enum class DragModel { G1, G7 }

data class Projectile(
    val model: DragModel,
    val bc: Double,
    val weightGr: Double,
    val diameterIn: Double,
    val lengthIn: Double,
)

/**
 * Wind as py-ballisticcalc defines it: [fromDeg] 0 = blowing from behind the shooter (tailwind),
 * 90 = from the shooter's left pushing the bullet right, 180 = headwind, 270 = from the right.
 */
data class Wind(val speedMph: Double, val fromDeg: Double) {
    val fps: Double get() = speedMph * MPH_TO_FPS
    val rangeFps: Double get() = fps * cos(fromDeg * DEG)
    val crossFps: Double get() = fps * sin(fromDeg * DEG)

    companion object {
        const val MPH_TO_FPS = 1.4666666666666666
        /** Clock-face direction the wind blows FROM (12 = headwind, 3 = from the right, 9 = from the left). */
        fun fromClock(speedMph: Double, clock: Double) = Wind(speedMph, ((clock * 30.0 + 180.0) % 360.0 + 360.0) % 360.0)
        val NONE = Wind(0.0, 0.0)
    }
}

data class ShotSpec(
    val projectile: Projectile,
    val mvFps: Double,
    val sightHeightIn: Double,
    val twistIn: Double,
    val zeroYd: Double,
    val zeroAtmo: Atmosphere,
    val atmo: Atmosphere,
    val bcFactor: Double = 1.0,
    val wind: Wind = Wind.NONE,
    val lookAngleDeg: Double = 0.0,
    val latitudeDeg: Double? = null,
    val azimuthDeg: Double? = null,
)

/** One point of the trajectory. Angles in mils (milliradians); positive drop = dial/hold UP; positive windage = bullet pushed RIGHT. */
data class TrajPoint(
    val yd: Double,
    val dropMil: Double,
    val windMil: Double,
    val spinMil: Double,
    val heightIn: Double,
    val windageIn: Double,
    val fps: Double,
    val mach: Double,
    val timeS: Double,
    val energyFtLb: Double,
)

data class Solution(
    val points: List<TrajPoint>,
    val zeroElevationMil: Double,
    val stability: Double,
)

private const val DEG = PI / 180.0
private const val G = 32.17405
private const val OMEGA = 7.2921159e-5
private const val DT = 0.0025
private const val MIN_VELOCITY = 50.0
private const val MAX_DROP_FT = -10000.0
const val MIL = 1000.0

/** Point-mass (3-DOF) RK4 trajectory solver, numerically matching py-ballisticcalc's RK4 engine. */
object Solver {
    private val g1 = Pchip(DragTables.G1_MACH, DragTables.G1_CD)
    private val g7 = Pchip(DragTables.G7_MACH, DragTables.G7_CD)

    private class Sample(val t: Double, val x: Double, val y: Double, val z: Double, val vx: Double, val vy: Double, val vz: Double)

    /** Miller stability factor at the shooting-site atmosphere. */
    fun stability(spec: ShotSpec): Double {
        val p = spec.projectile
        if (spec.twistIn == 0.0 || p.lengthIn == 0.0 || p.diameterIn == 0.0) return 0.0
        val twist = abs(spec.twistIn) / p.diameterIn
        val len = p.lengthIn / p.diameterIn
        val sd = 30.0 * p.weightGr / (twist * twist * p.diameterIn.pow(3) * len * (1 + len * len))
        val fv = (spec.mvFps / 2800.0).pow(1.0 / 3.0)
        val ftp = ((spec.atmo.tempF + 460.0) / (59.0 + 460.0)) * (29.92 / spec.atmo.pressureInHg)
        return sd * fv * ftp
    }

    /** Litz spin drift in feet (positive right for a right-hand twist). */
    private fun spinDriftFt(sg: Double, twistIn: Double, t: Double): Double {
        if (sg == 0.0 || twistIn == 0.0) return 0.0
        val sign = if (twistIn > 0) 1.0 else -1.0
        return sign * (1.25 * (sg + 1.2) * t.pow(1.83)) / 12.0
    }

    /**
     * Integrate from the muzzle until horizontal distance [maxXFt] is passed (or the bullet dies).
     * Frame: x downrange, y up, z to the shooter's right. Origin is the scope; muzzle sits at y = -sightHeight.
     */
    private fun integrate(spec: ShotSpec, atmo: Atmosphere, barrelElevRad: Double, wind: Wind, coriolis: Boolean, maxXFt: Double): List<Sample> {
        val drag = if (spec.projectile.model == DragModel.G7) g7 else g1
        val bc = spec.projectile.bc * spec.bcFactor
        val dragK = 2.08551e-04 / bc
        val wx = wind.rangeFps
        val wz = wind.crossFps

        // Coriolis (full 3D needs latitude + azimuth)
        val lat = spec.latitudeDeg
        val az = spec.azimuthDeg
        val full3d = coriolis && lat != null && az != null
        val sinLat = if (lat != null) sin(lat * DEG) else 0.0
        val cosLat = if (lat != null) cos(lat * DEG) else 0.0
        val rangeE = if (az != null) sin(az * DEG) else 0.0
        val rangeN = if (az != null) cos(az * DEG) else 0.0
        val crossE = rangeN
        val crossN = -rangeE

        var t = 0.0
        var x = 0.0
        var y = -spec.sightHeightIn / 12.0
        var z = 0.0
        var vx = cos(barrelElevRad) * spec.mvFps
        var vy = sin(barrelElevRad) * spec.mvFps
        var vz = 0.0
        val out = ArrayList<Sample>(1200)
        out.add(Sample(t, x, y, z, vx, vy, vz))

        var ax = 0.0; var ay = 0.0; var az3 = 0.0
        fun accel(gvx: Double, gvy: Double, gvz: Double, km: Double) {
            val rx = gvx - wx; val ry = gvy; val rz = gvz - wz
            val rmag = sqrt(rx * rx + ry * ry + rz * rz)
            var cx = 0.0; var cy = 0.0; var cz = 0.0
            if (full3d) {
                val vE = gvx * rangeE + gvz * crossE
                val vN = gvx * rangeN + gvz * crossN
                val f = -2.0 * OMEGA
                val aE = f * (cosLat * gvy - sinLat * vN)
                val aN = f * (sinLat * vE)
                val aU = f * (-cosLat * vE)
                cx = aE * rangeE + aN * rangeN
                cy = aU
                cz = aE * crossE + aN * crossN
            }
            ax = cx - km * rx * rmag
            ay = -G + cy - km * ry * rmag
            az3 = cz - km * rz * rmag
        }

        var steps = 0
        while (x <= maxXFt || steps < 3) {
            steps++
            val (density, machFps) = atmo.densityAndMach(y)
            val rx = vx - wx; val rz = vz - wz
            val relSpeed = sqrt(rx * rx + vy * vy + rz * rz)
            val km = density * drag.eval(relSpeed / machFps) * dragK

            // RK4 on velocity; position advanced with the velocity stages
            val v1x = vx; val v1y = vy; val v1z = vz
            accel(v1x, v1y, v1z, km); val a1x = ax; val a1y = ay; val a1z = az3
            val v2x = vx + 0.5 * DT * a1x; val v2y = vy + 0.5 * DT * a1y; val v2z = vz + 0.5 * DT * a1z
            accel(v2x, v2y, v2z, km); val a2x = ax; val a2y = ay; val a2z = az3
            val v3x = vx + 0.5 * DT * a2x; val v3y = vy + 0.5 * DT * a2y; val v3z = vz + 0.5 * DT * a2z
            accel(v3x, v3y, v3z, km); val a3x = ax; val a3y = ay; val a3z = az3
            val v4x = vx + DT * a3x; val v4y = vy + DT * a3y; val v4z = vz + DT * a3z
            accel(v4x, v4y, v4z, km); val a4x = ax; val a4y = ay; val a4z = az3
            vx += (a1x + 2 * a2x + 2 * a3x + a4x) * (DT / 6.0)
            vy += (a1y + 2 * a2y + 2 * a3y + a4y) * (DT / 6.0)
            vz += (a1z + 2 * a2z + 2 * a3z + a4z) * (DT / 6.0)
            x += (v1x + 2 * v2x + 2 * v3x + v4x) * (DT / 6.0)
            y += (v1y + 2 * v2y + 2 * v3y + v4y) * (DT / 6.0)
            z += (v1z + 2 * v2z + 2 * v3z + v4z) * (DT / 6.0)
            t += DT
            out.add(Sample(t, x, y, z, vx, vy, vz))
            val speed = sqrt(vx * vx + vy * vy + vz * vz)
            if (speed < MIN_VELOCITY || (vy <= 0 && y < MAX_DROP_FT) || steps > 400_000) break
        }
        return out
    }

    /** Cubic-Hermite interpolation of the path at horizontal distance [xFt]; null if the bullet never got there. */
    private fun sampleAt(path: List<Sample>, xFt: Double): Sample? {
        if (xFt <= 0.0) return path[0]
        var i = 0
        while (i < path.size - 1 && path[i + 1].x < xFt) i++
        if (i >= path.size - 1) return null
        val p0 = path[i]; val p1 = path[i + 1]
        val s = ((xFt - p0.x) / (p1.x - p0.x)).coerceIn(0.0, 1.0)
        val h = p1.t - p0.t
        fun herm(y0: Double, m0: Double, y1: Double, m1: Double): Double {
            val s2 = s * s; val s3 = s2 * s
            return (2 * s3 - 3 * s2 + 1) * y0 + (s3 - 2 * s2 + s) * h * m0 + (-2 * s3 + 3 * s2) * y1 + (s3 - s2) * h * m1
        }
        return Sample(
            p0.t + s * h, xFt,
            herm(p0.y, p0.vy, p1.y, p1.vy), herm(p0.z, p0.vz, p1.z, p1.vz),
            p0.vx + s * (p1.vx - p0.vx), p0.vy + s * (p1.vy - p0.vy), p0.vz + s * (p1.vz - p0.vz),
        )
    }

    /** Barrel elevation (radians above the line of sight) that zeroes the rifle at [ShotSpec.zeroYd] in the zero atmosphere. */
    fun zeroElevationRad(spec: ShotSpec): Double {
        val xZero = spec.zeroYd * 3.0
        fun heightAt(elev: Double): Double {
            val path = integrate(spec, spec.zeroAtmo, elev, Wind.NONE, coriolis = false, maxXFt = xZero + 1.0)
            return sampleAt(path, xZero)?.y ?: -1e9
        }
        var e0 = 0.0
        var f0 = heightAt(e0)
        var e1 = 0.002
        var f1 = heightAt(e1)
        for (iter in 0 until 30) {
            if (abs(f1) < 5e-6) return e1
            val denom = f1 - f0
            if (denom == 0.0) break
            val e2 = e1 - f1 * (e1 - e0) / denom
            e0 = e1; f0 = f1
            e1 = e2; f1 = heightAt(e1)
        }
        return e1
    }

    /**
     * Full solution at the given slant distances (yards). Incline is handled by launching the barrel at
     * zero elevation + look angle and reporting the angle between the line of sight and the bullet.
     */
    fun trajectory(spec: ShotSpec, distancesYd: List<Double>, zeroElevRad: Double = zeroElevationRad(spec), coriolis: Boolean = true): Solution {
        val look = spec.lookAngleDeg * DEG
        val cosLook = cos(look)
        val maxX = (distancesYd.maxOrNull() ?: 0.0) * 3.0 * cosLook
        val path = integrate(spec, spec.atmo, zeroElevRad + look, spec.wind, coriolis, maxX + 1.0)
        val sg = stability(spec)
        val flatFireCoriolis = coriolis && spec.latitudeDeg != null && spec.azimuthDeg == null
        val sinLat = if (spec.latitudeDeg != null) sin(spec.latitudeDeg * DEG) else 0.0
        val points = ArrayList<TrajPoint>(distancesYd.size)
        for (yd in distancesYd) {
            val xFt = yd * 3.0 * cosLook
            val s = sampleAt(path, xFt) ?: break
            val spin = spinDriftFt(sg, spec.twistIn, s.t)
            var zc = s.z
            if (flatFireCoriolis) zc += OMEGA * xFt * sinLat * s.t
            val windage = zc + spin
            val dropAngle = if (xFt > 0) atan2(s.y, xFt) - look else 0.0
            val windAngle = if (xFt > 0) atan2(windage, xFt) else 0.0
            val spinAngle = if (xFt > 0) atan2(spin, xFt) else 0.0
            val speed = sqrt(s.vx * s.vx + s.vy * s.vy + s.vz * s.vz)
            val (_, machFps) = spec.atmo.densityAndMach(s.y)
            points.add(
                TrajPoint(
                    yd = yd,
                    dropMil = -dropAngle * MIL,
                    windMil = windAngle * MIL,
                    spinMil = spinAngle * MIL,
                    heightIn = s.y * 12.0,
                    windageIn = windage * 12.0,
                    fps = speed,
                    mach = speed / machFps,
                    timeS = s.t,
                    energyFtLb = spec.projectile.weightGr * speed * speed / 450400.0,
                )
            )
        }
        return Solution(points, zeroElevRad * MIL, sg)
    }

    fun solve(spec: ShotSpec, maxYd: Double, stepYd: Double, startYd: Double = stepYd): Solution {
        val ds = ArrayList<Double>()
        var d = startYd
        while (d <= maxYd + 1e-9) { ds.add(d); d += stepYd }
        return trajectory(spec, ds)
    }

    fun at(spec: ShotSpec, yd: Double, zeroElevRad: Double = zeroElevationRad(spec)): TrajPoint? =
        trajectory(spec, listOf(yd), zeroElevRad).points.firstOrNull()

    /** Secant search for the parameter value that makes the predicted drop at [yd] equal [observedDropMil]. */
    private fun solveFor(yd: Double, observedDropMil: Double, p0: Double, p1: Double, lo: Double, hi: Double, make: (Double) -> ShotSpec): Double {
        fun f(p: Double): Double = (at(make(p), yd)?.dropMil ?: 1e6) - observedDropMil
        var a = p0; var fa = f(a)
        var b = p1; var fb = f(b)
        for (i in 0 until 40) {
            if (abs(fb) < 1e-4) return b
            val denom = fb - fa
            if (denom == 0.0) break
            val c = (b - fb * (b - a) / denom).coerceIn(lo, hi)
            a = b; fa = fb
            b = c; fb = f(b)
        }
        return b
    }

    /** Muzzle velocity (fps) that reproduces an observed elevation at a (mid-range, supersonic) distance. */
    fun trueMuzzleVelocity(spec: ShotSpec, yd: Double, observedDropMil: Double): Double =
        solveFor(yd, observedDropMil, spec.mvFps, spec.mvFps * 1.03, spec.mvFps * 0.75, spec.mvFps * 1.25) { spec.copy(mvFps = it) }

    /** BC multiplier that reproduces an observed elevation at long range (apply after velocity truing). */
    fun trueBcFactor(spec: ShotSpec, yd: Double, observedDropMil: Double): Double =
        solveFor(yd, observedDropMil, spec.bcFactor, spec.bcFactor * 1.05, 0.4, 2.5) { spec.copy(bcFactor = it) }
}
