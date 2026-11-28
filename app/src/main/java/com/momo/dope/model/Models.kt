package com.momo.dope.model

import com.momo.dope.ballistics.Atmosphere
import com.momo.dope.ballistics.DragModel
import com.momo.dope.ballistics.Projectile
import com.momo.dope.ballistics.ShotSpec
import com.momo.dope.ballistics.Wind
import com.momo.dope.data.WeatherReading
import kotlinx.serialization.Serializable
import java.util.UUID

@Serializable
data class AtmoState(
    val altitudeFt: Double = 0.0,
    val pressureInHg: Double = 29.92,
    val tempF: Double = 59.0,
    val humidityPct: Double = 0.0,
) {
    fun toAtmosphere() = Atmosphere(altitudeFt, pressureInHg, tempF, humidityPct)
}

enum class TruingKind { ZERO_OFFSET, MUZZLE_VELOCITY, BC_FACTOR, SCOPE_TRACKING }

@Serializable
data class TruingRecord(
    val timestampMs: Long,
    val kind: TruingKind,
    val yd: Double,
    val predictedMil: Double,
    val observedMil: Double,
    val before: Double,
    val after: Double,
    val note: String = "",
)

@Serializable
data class Profile(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val rifle: String = "Remington 700 LH 7mm Rem Mag",
    val bullet: String,
    val dragModel: DragModel = DragModel.G7,
    val bc: Double,
    val weightGr: Double,
    val diameterIn: Double = 0.284,
    val lengthIn: Double,
    /** Box or chronograph velocity. */
    val mvFps: Double,
    /** Velocity solved from observed impacts; overrides [mvFps] when set. */
    val truedMvFps: Double? = null,
    val bcFactor: Double = 1.0,
    val twistIn: Double = 9.25,
    val sightHeightIn: Double = 1.95,
    val zeroYd: Double = 100.0,
    /** Mils the group centre sits ABOVE the aim point at zero range (positive = hitting high). */
    val zeroOffsetMil: Double = 0.0,
    /** Actual scope travel / indicated travel, from a tall-target test. */
    val scopeTrackingFactor: Double = 1.0,
    val zeroAtmo: AtmoState = AtmoState(),
    val notes: String = "",
    val truingHistory: List<TruingRecord> = emptyList(),
) {
    val effectiveMv: Double get() = truedMvFps ?: mvFps
    val projectile: Projectile get() = Projectile(dragModel, bc, weightGr, diameterIn, lengthIn)
}

@Serializable
data class Conditions(
    val atmo: AtmoState = AtmoState(),
    val windMph: Double = 10.0,
    /** Clock direction the wind blows FROM: 12 = headwind, 3 = from the right, 9 = from the left. */
    val windClock: Double = 3.0,
    val inclineDeg: Double = 0.0,
    val latitudeDeg: Double? = null,
    val longitudeDeg: Double? = null,
    val azimuthDeg: Double? = null,
    val useCoriolis: Boolean = false,
)

enum class HoldMode {
    /** Dial elevation on the turret, hold wind on the reticle (most common). */
    DIAL_ELEV_HOLD_WIND,
    /** Hold both on the reticle tree, turret stays at zero. */
    HOLD_BOTH,
    /** Dial both. */
    DIAL_BOTH,
}

enum class ThemeMode { DARK, LIGHT, SYSTEM }

@Serializable
data class Settings(
    val cardStepYd: Double = 50.0,
    val cardStartYd: Double = 100.0,
    val maxYd: Double = 1200.0,
    val holdMode: HoldMode = HoldMode.DIAL_ELEV_HOLD_WIND,
    val roundToClick: Boolean = true,
    val clickMil: Double = 0.1,
    val keepScreenOn: Boolean = true,
    val scopeName: String = "Vortex Strike Eagle 5-25x56 FFP",
    val reticleName: String = "EBR-7C MRAD",
    val magnification: Double = 13.0,
    /** Poll Open-Meteo and apply temperature + humidity automatically. */
    val autoWeather: Boolean = false,
    /** Also apply the model wind (speed + direction relative to the shot azimuth). Off by default: read the wind yourself. */
    val autoWeatherWind: Boolean = false,
    val themeMode: ThemeMode = ThemeMode.DARK,
    /** Card shows drop and drift in inches at the target instead of MRAD. */
    val cardInches: Boolean = false,
)

@Serializable
data class AppData(
    val profiles: List<Profile> = emptyList(),
    val activeProfileId: String? = null,
    val conditions: Conditions = Conditions(),
    val settings: Settings = Settings(),
    val distanceYd: Double = 500.0,
    val weather: WeatherReading? = null,
) {
    val activeProfile: Profile? get() = profiles.firstOrNull { it.id == activeProfileId } ?: profiles.firstOrNull()
}

fun Profile.toShotSpec(c: Conditions): ShotSpec = ShotSpec(
    projectile = projectile,
    mvFps = effectiveMv,
    bcFactor = bcFactor,
    sightHeightIn = sightHeightIn,
    twistIn = twistIn,
    zeroYd = zeroYd,
    zeroAtmo = zeroAtmo.toAtmosphere(),
    atmo = c.atmo.toAtmosphere(),
    wind = if (c.windMph > 0) Wind.fromClock(c.windMph, c.windClock) else Wind.NONE,
    lookAngleDeg = c.inclineDeg,
    latitudeDeg = if (c.useCoriolis) c.latitudeDeg else null,
    azimuthDeg = if (c.useCoriolis) c.azimuthDeg else null,
)
