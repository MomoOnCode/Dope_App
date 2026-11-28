package com.momo.dope

import android.app.Application
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.momo.dope.ballistics.ShotSpec
import com.momo.dope.ballistics.Solution
import com.momo.dope.ballistics.Solver
import com.momo.dope.ballistics.TrajPoint
import com.momo.dope.ballistics.Wind
import com.momo.dope.data.CardRow
import com.momo.dope.data.DopeStore
import com.momo.dope.data.WeatherReading
import com.momo.dope.data.WeatherService
import com.momo.dope.model.AppData
import com.momo.dope.model.Conditions
import com.momo.dope.model.HoldMode
import com.momo.dope.model.Profile
import com.momo.dope.model.Settings
import com.momo.dope.model.TruingKind
import com.momo.dope.model.TruingRecord
import com.momo.dope.model.toShotSpec
import com.momo.dope.reticle.HoldPoint
import com.momo.dope.sensors.Sensors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

/** Everything the shooter needs for one distance, already corrected for zero offset and scope tracking. */
data class Hold(
    val point: TrajPoint,
    /** True elevation correction in mils, + = up. */
    val elevMil: Double,
    /** What to dial on the turret (tracking-corrected, click-rounded). */
    val dialElevMil: Double,
    /** Wind + spin deflection in mils; + = bullet goes RIGHT, so hold LEFT. */
    val driftMil: Double,
    val dialWindMil: Double,
    val reticle: HoldPoint,
    val mode: HoldMode,
) {
    val transonic: Boolean get() = point.mach < 1.2
    val subsonic: Boolean get() = point.mach < 1.0
}

class AppViewModel(app: Application) : AndroidViewModel(app) {
    private val store = DopeStore(app)
    val sensors = Sensors(app)

    var data by mutableStateOf(store.load())
        private set

    var weatherStatus by mutableStateOf("")
        private set

    init {
        // Poll the weather model while the app is alive; the last good reading is kept across drops.
        viewModelScope.launch {
            while (true) {
                if (settings.autoWeather) refreshWeather()
                delay(15 * 60 * 1000L)
            }
        }
    }

    /** Fetch Open-Meteo for the current position (GPS if known, else the stored lat/lon). Keeps the last reading on failure. */
    fun refreshWeather(apply: Boolean = settings.autoWeather) {
        viewModelScope.launch {
            var lat = conditions.latitudeDeg
            var lon = conditions.longitudeDeg
            if (lat == null || lon == null) {
                val loc = runCatching { sensors.readLocation() }.getOrNull()
                if (loc != null) { lat = loc.latitude; lon = loc.longitude; setConditions(conditions.copy(latitudeDeg = lat, longitudeDeg = lon)) }
            }
            if (lat == null || lon == null) { weatherStatus = "No position for weather (read sensors or enter latitude/longitude)"; return@launch }
            weatherStatus = "Fetching weather…"
            val r = runCatching { WeatherService.fetch(lat, lon) }
            r.onSuccess { w ->
                update { it.copy(weather = w) }
                if (apply) applyWeather(w)
                if (apply && settings.autoWeatherWind) applyWeatherWind(w)
                weatherStatus = "Weather updated"
            }.onFailure { e ->
                weatherStatus = "Weather fetch failed (${e.javaClass.simpleName}); keeping last reading"
            }
        }
    }

    /** Model wind as a clock position relative to the shot azimuth, or null without an azimuth. */
    fun weatherWindClock(w: WeatherReading): Double? {
        val az = conditions.azimuthDeg ?: return null
        val rel = ((w.windFromDeg - az) % 360.0 + 360.0) % 360.0
        val c = kotlin.math.round(rel / 30.0 * 4.0) / 4.0
        return if (c == 0.0) 12.0 else c
    }

    /** Set wind speed and clock from the model (needs azimuth). */
    fun applyWeatherWind(w: WeatherReading): Boolean {
        val clock = weatherWindClock(w) ?: return false
        setWind(mph = kotlin.math.round(w.windMph), clock = clock)
        return true
    }

    /** Copy temperature and humidity from a reading into the conditions (pressure stays with the barometer / manual). */
    fun applyWeather(w: WeatherReading) {
        setConditions(conditions.copy(atmo = conditions.atmo.copy(tempF = w.tempF, humidityPct = w.humidityPct)))
    }

    private var saveJob: Job? = null
    fun update(f: (AppData) -> AppData) {
        data = f(data)
        saveJob?.cancel()
        saveJob = viewModelScope.launch(Dispatchers.IO) {
            delay(400)
            runCatching { store.save(data) }
        }
    }

    val profile: Profile? get() = data.activeProfile
    val conditions: Conditions get() = data.conditions
    val settings: Settings get() = data.settings

    val spec: ShotSpec? by derivedStateOf { profile?.toShotSpec(data.conditions) }
    val zeroRad: Double? by derivedStateOf { spec?.let { Solver.zeroElevationRad(it) } }
    val stability: Double by derivedStateOf { spec?.let { Solver.stability(it) } ?: 0.0 }

    /** Current-distance solution. */
    val current: TrajPoint? by derivedStateOf {
        val s = spec ?: return@derivedStateOf null
        Solver.at(s, data.distanceYd, zeroRad!!)
    }
    val hold: Hold? by derivedStateOf { current?.let { makeHold(it, profile!!, settings) } }

    /** Dope card at the configured step with the current wind. */
    val card: Solution? by derivedStateOf {
        val s = spec ?: return@derivedStateOf null
        Solver.solve(s, settings.maxYd, settings.cardStepYd, settings.cardStartYd)
    }
    /** Same distances, 10 mph full-value wind from the left, no spin: per-10-mph wind column. */
    val cardWind10: Solution? by derivedStateOf {
        val s = spec ?: return@derivedStateOf null
        Solver.solve(s.copy(wind = Wind.fromClock(10.0, 9.0), latitudeDeg = null, azimuthDeg = null), settings.maxYd, settings.cardStepYd, settings.cardStartYd)
    }

    /** Rows of the current card, with holds applied, for export. */
    fun cardRows(): List<CardRow> {
        val prof = profile ?: return emptyList()
        val c = card ?: return emptyList()
        val w10 = cardWind10
        return c.points.map { p ->
            val h = makeHold(p, prof, settings)
            CardRow(p.yd, h.dialElevMil, h.elevMil, h.driftMil, w10?.points?.firstOrNull { it.yd == p.yd }?.let { it.windMil - it.spinMil }, p)
        }
    }

    fun makeHold(p: TrajPoint, prof: Profile, st: Settings): Hold {
        val elev = p.dropMil - prof.zeroOffsetMil
        val dialElev = roundClick(elev / prof.scopeTrackingFactor, st)
        val drift = p.windMil
        val dialWind = roundClick(drift / prof.scopeTrackingFactor, st)
        val reticle = when (st.holdMode) {
            HoldMode.DIAL_ELEV_HOLD_WIND -> HoldPoint(-drift, 0.0)
            HoldMode.HOLD_BOTH -> HoldPoint(-drift, elev)
            HoldMode.DIAL_BOTH -> HoldPoint(0.0, 0.0)
        }
        return Hold(p, elev, dialElev, drift, dialWind, reticle, st.holdMode)
    }

    private fun roundClick(v: Double, st: Settings): Double =
        if (st.roundToClick && st.clickMil > 0) (v / st.clickMil).roundToInt() * st.clickMil else v

    // ---- actions -------------------------------------------------------------------------
    fun setDistance(yd: Double) = update { it.copy(distanceYd = yd.coerceIn(0.0, it.settings.maxYd)) }
    fun bumpDistance(d: Double) = setDistance(data.distanceYd + d)
    fun setConditions(c: Conditions) = update { it.copy(conditions = c) }
    fun setWind(mph: Double = conditions.windMph, clock: Double = conditions.windClock) =
        setConditions(conditions.copy(windMph = mph.coerceIn(0.0, 60.0), windClock = ((clock - 0.5) % 12 + 12) % 12 + 0.5))
    fun setSettings(s: Settings) = update { it.copy(settings = s, distanceYd = it.distanceYd.coerceAtMost(s.maxYd)) }
    fun selectProfile(id: String) = update { it.copy(activeProfileId = id) }
    fun upsertProfile(p: Profile) = update { d ->
        val exists = d.profiles.any { it.id == p.id }
        d.copy(profiles = if (exists) d.profiles.map { if (it.id == p.id) p else it } else d.profiles + p, activeProfileId = p.id)
    }
    fun deleteProfile(id: String) = update { d ->
        val rest = d.profiles.filter { it.id != id }
        d.copy(profiles = rest, activeProfileId = if (d.activeProfileId == id) rest.firstOrNull()?.id else d.activeProfileId)
    }

    /** Predicted elevation (zero-offset corrected) at a distance under current conditions, for the truing screen. */
    fun predictedElev(yd: Double): Double? = spec?.let { s -> Solver.at(s, yd, zeroRad!!)?.let { it.dropMil - profile!!.zeroOffsetMil } }

    /** Solve a truing input without applying it: returns (before, after). */
    fun previewTruing(kind: TruingKind, yd: Double, observedMil: Double): Pair<Double, Double>? {
        val prof = profile ?: return null
        val s = spec ?: return null
        return when (kind) {
            TruingKind.MUZZLE_VELOCITY -> prof.effectiveMv to Solver.trueMuzzleVelocity(s.copy(mvFps = prof.mvFps), yd, observedMil + prof.zeroOffsetMil)
            TruingKind.BC_FACTOR -> prof.bcFactor to Solver.trueBcFactor(s, yd, observedMil + prof.zeroOffsetMil)
            TruingKind.ZERO_OFFSET -> prof.zeroOffsetMil to observedMil
            TruingKind.SCOPE_TRACKING -> prof.scopeTrackingFactor to observedMil
        }
    }

    /** True when a truing result sits on the solver's clamp, i.e. the inputs could not be matched. */
    fun truingAtLimit(kind: TruingKind, after: Double): Boolean {
        val prof = profile ?: return false
        return when (kind) {
            TruingKind.MUZZLE_VELOCITY -> after <= prof.mvFps * 0.751 || after >= prof.mvFps * 1.249
            TruingKind.BC_FACTOR -> after <= 0.401 || after >= 2.499
            else -> false
        }
    }

    fun applyTruing(kind: TruingKind, yd: Double, predicted: Double, observedMil: Double, before: Double, after: Double, note: String = "") {
        val prof = profile ?: return
        val rec = TruingRecord(System.currentTimeMillis(), kind, yd, predicted, observedMil, before, after, note)
        val updated = when (kind) {
            TruingKind.MUZZLE_VELOCITY -> prof.copy(truedMvFps = after)
            TruingKind.BC_FACTOR -> prof.copy(bcFactor = after)
            TruingKind.ZERO_OFFSET -> prof.copy(zeroOffsetMil = after)
            TruingKind.SCOPE_TRACKING -> prof.copy(scopeTrackingFactor = after)
        }.let { it.copy(truingHistory = it.truingHistory + rec) }
        upsertProfile(updated)
    }

    fun revertTruing() {
        val prof = profile ?: return
        upsertProfile(prof.copy(truedMvFps = null, bcFactor = 1.0, zeroOffsetMil = 0.0, scopeTrackingFactor = 1.0))
    }

    fun saveCurrentAtmoAsZero() {
        val prof = profile ?: return
        upsertProfile(prof.copy(zeroAtmo = conditions.atmo))
    }
}

fun fmt1(v: Double): String = String.format(java.util.Locale.US, "%.1f", v)
fun fmt2(v: Double): String = String.format(java.util.Locale.US, "%.2f", v)
fun fmt0(v: Double): String = String.format(java.util.Locale.US, "%.0f", v)
fun fmtG(v: Double): String = if (abs(v - v.roundToInt()) < 1e-9) v.roundToInt().toString() else String.format(java.util.Locale.US, "%.3f", v).trimEnd('0').trimEnd('.')

/** "U4.3" / "D0.2" */
fun elevStr(mil: Double): String = (if (mil >= 0) "U" else "D") + fmt1(abs(mil))
/** drift: + means bullet pushed right, hold LEFT */
fun windHoldStr(driftMil: Double): String = (if (driftMil > 0) "L" else "R") + fmt1(abs(driftMil))
fun clockStr(clock: Double): String {
    val h = clock.toInt().let { if (it == 0) 12 else it }
    val q = ((clock - clock.toInt()) * 4).roundToInt().coerceIn(0, 3)
    return "$h:" + listOf("00", "15", "30", "45")[q]
}
