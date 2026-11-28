package com.momo.dope.sensors

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.location.Location
import android.location.LocationManager
import androidx.core.content.ContextCompat
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

data class SensorReading(
    val pressureInHg: Double? = null,
    val altitudeFt: Double? = null,
    val latitudeDeg: Double? = null,
    val longitudeDeg: Double? = null,
    val headingDeg: Double? = null,
    val notes: List<String> = emptyList(),
)

/** Reads the Z Flip's barometer (station pressure), GPS (altitude + latitude) and compass (shot azimuth). */
class Sensors(private val context: Context) {
    private val sm = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val lm = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager

    fun hasLocationPermission(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED

    /** Average a second of barometer samples. Returns inHg, or null if there is no barometer. */
    suspend fun readPressureInHg(): Double? {
        val sensor = sm.getDefaultSensor(Sensor.TYPE_PRESSURE) ?: return null
        return withTimeoutOrNull(3000) {
            suspendCancellableCoroutine { cont ->
                val samples = ArrayList<Float>()
                val listener = object : SensorEventListener {
                    override fun onSensorChanged(e: SensorEvent) {
                        samples.add(e.values[0])
                        if (samples.size >= 8) {
                            sm.unregisterListener(this)
                            if (cont.isActive) cont.resume(samples.average() / 33.86388666667)
                        }
                    }
                    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
                }
                sm.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_UI)
                cont.invokeOnCancellation { sm.unregisterListener(listener) }
            }
        }
    }

    /** Current location (GPS preferred, network fallback, last-known as a final fallback). */
    suspend fun readLocation(): Location? {
        if (!hasLocationPermission()) return null
        val providers = listOf(LocationManager.GPS_PROVIDER, LocationManager.FUSED_PROVIDER, LocationManager.NETWORK_PROVIDER)
            .filter { runCatching { lm.isProviderEnabled(it) }.getOrDefault(false) }
        for (p in providers) {
            val loc = withTimeoutOrNull(8000) {
                suspendCancellableCoroutine<Location?> { cont ->
                    try {
                        @Suppress("MissingPermission")
                        lm.getCurrentLocation(p, null, context.mainExecutor) { if (cont.isActive) cont.resume(it) }
                    } catch (e: Exception) {
                        if (cont.isActive) cont.resume(null)
                    }
                }
            }
            if (loc != null) return loc
        }
        @Suppress("MissingPermission")
        return providers.firstNotNullOfOrNull { runCatching { lm.getLastKnownLocation(it) }.getOrNull() }
    }

    /** Average compass heading over ~1 s, degrees true-ish (magnetic; good enough for Coriolis). */
    suspend fun readHeadingDeg(): Double? {
        val sensor = sm.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR) ?: return null
        return withTimeoutOrNull(3000) {
            suspendCancellableCoroutine { cont ->
                var sx = 0.0; var sy = 0.0; var n = 0
                val rot = FloatArray(9)
                val orient = FloatArray(3)
                val listener = object : SensorEventListener {
                    override fun onSensorChanged(e: SensorEvent) {
                        SensorManager.getRotationMatrixFromVector(rot, e.values)
                        SensorManager.getOrientation(rot, orient)
                        val az = orient[0].toDouble()
                        sx += cos(az); sy += sin(az); n++
                        if (n >= 15) {
                            sm.unregisterListener(this)
                            val deg = (atan2(sy, sx) * 180.0 / PI + 360.0) % 360.0
                            if (cont.isActive) cont.resume(deg)
                        }
                    }
                    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
                }
                sm.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_UI)
                cont.invokeOnCancellation { sm.unregisterListener(listener) }
            }
        }
    }

    suspend fun readAll(includeHeading: Boolean): SensorReading {
        val notes = ArrayList<String>()
        val p = readPressureInHg()
        if (p == null) notes.add("No barometer reading")
        val loc = readLocation()
        if (loc == null) notes.add(if (hasLocationPermission()) "No GPS fix" else "Location permission not granted")
        val h = if (includeHeading) readHeadingDeg() else null
        return SensorReading(
            pressureInHg = p,
            altitudeFt = loc?.takeIf { it.hasAltitude() }?.altitude?.times(3.280839895),
            latitudeDeg = loc?.latitude,
            longitudeDeg = loc?.longitude,
            headingDeg = h,
            notes = notes,
        )
    }
}
