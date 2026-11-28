package com.momo.dope.ui

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.momo.dope.AppViewModel
import com.momo.dope.ballistics.Atmosphere
import com.momo.dope.clockStr
import com.momo.dope.fmt0
import com.momo.dope.fmt1
import com.momo.dope.fmt2
import kotlinx.coroutines.launch

@Composable
fun EnvScreen(vm: AppViewModel) {
    val c = vm.conditions
    val a = c.atmo
    val atmo = a.toAtmosphere()
    val scope = rememberCoroutineScope()
    var status by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var compassBusy by remember { mutableStateOf(false) }

    fun readSensors() {
        busy = true
        status = "Reading barometer, GPS, compass…"
        scope.launch {
            val r = vm.sensors.readAll(includeHeading = true)
            var atmoNew = vm.conditions.atmo
            var condNew = vm.conditions
            r.pressureInHg?.let { atmoNew = atmoNew.copy(pressureInHg = it) }
            r.altitudeFt?.let { atmoNew = atmoNew.copy(altitudeFt = it) }
            r.latitudeDeg?.let { condNew = condNew.copy(latitudeDeg = it) }
            r.longitudeDeg?.let { condNew = condNew.copy(longitudeDeg = it) }
            r.headingDeg?.let { condNew = condNew.copy(azimuthDeg = it) }
            vm.setConditions(condNew.copy(atmo = atmoNew))
            status = buildString {
                r.pressureInHg?.let { append("Pressure ${fmt2(it)} inHg. ") }
                r.altitudeFt?.let { append("GPS altitude ${fmt0(it)} ft. ") }
                r.latitudeDeg?.let { append("Lat ${fmt1(it)}. ") }
                r.headingDeg?.let { append("Heading ${fmt0(it)}°. ") }
                r.notes.forEach { append(it).append(". ") }
                append("Temperature is not sensed: enter it or fetch weather.")
            }
            busy = false
        }
    }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { readSensors() }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = Gutter)) {
        ScreenHeader("Environment")

        // ---- now
        DopeCard(title = "Density altitude", accent = Purple) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.Bottom) {
                        BigNumber(fmt0(atmo.densityAltitudeFt), color = Purple, size = 56.sp)
                        Spacer(Modifier.width(6.dp))
                        Text("FT", style = labelStyle(Muted, 13.sp), modifier = Modifier.padding(bottom = 10.dp))
                    }
                    Hint("air density ${fmt1(atmo.densityRatio * 100)} % of standard · Mach 1 = ${fmt0(atmo.machFps)} fps")
                }
                Button(
                    onClick = {
                        if (vm.sensors.hasLocationPermission()) readSensors()
                        else permission.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
                    },
                    enabled = !busy, shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Accent, contentColor = androidx.compose.ui.graphics.Color.Black),
                ) { Text(if (busy) "Reading…" else "Read sensors", fontFamily = Barlow, fontSize = 15.sp) }
            }
            if (status.isNotEmpty()) { Spacer(Modifier.height(6.dp)); Hint(status) }
        }
        Spacer(Modifier.height(Gap))

        // ---- weather
        val w = vm.data.weather
        DopeCard(title = "Weather model · Open-Meteo", accent = Purple, trailing = {
            OutlinedButton(onClick = { vm.refreshWeather(apply = false) }, contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp, vertical = 0.dp), modifier = Modifier.height(32.dp)) {
                Text("Fetch", fontFamily = Barlow, fontSize = 13.sp)
            }
        }) {
            if (w != null) {
                val ageMin = (System.currentTimeMillis() - w.timestampMs) / 60000
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Stat("°F", fmt0(w.tempF))
                    Stat("% RH", fmt0(w.humidityPct))
                    Stat("inHg", fmt2(w.pressureInHg))
                    Stat("mph", fmt0(w.windMph))
                    Stat("from °", fmt0(w.windFromDeg))
                }
                Spacer(Modifier.height(4.dp))
                Hint("$ageMin min old, at ${fmt2(w.lat)}, ${fmt2(w.lon)}. Model wind is a reference: read the wind where you shoot.")
                Spacer(Modifier.height(8.dp))
                val wc = vm.weatherWindClock(w)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { vm.applyWeather(w) }, Modifier.weight(1f)) { Text("Apply temp + RH", fontFamily = Barlow, fontSize = 13.sp) }
                    OutlinedButton(onClick = { vm.applyWeatherWind(w) }, Modifier.weight(1f), enabled = wc != null) {
                        Text(if (wc != null) "Wind ${fmt0(w.windMph)} from ${clockStr(wc)}" else "Wind needs azimuth", fontFamily = Barlow, fontSize = 13.sp)
                    }
                }
                Spacer(Modifier.height(4.dp))
            } else Hint("No reading yet. Needs a position (read sensors) and a data connection.")
            SwitchRow("Auto temp + humidity", vm.settings.autoWeather, { on -> vm.setSettings(vm.settings.copy(autoWeather = on)); if (on) vm.refreshWeather(apply = true) }, sub = "Polls every 15 min while the app is open")
            SwitchRow("Auto wind too", vm.settings.autoWeatherWind, { vm.setSettings(vm.settings.copy(autoWeatherWind = it)) }, sub = "Needs the shot azimuth. Overrides the dial on every poll")
            if (vm.weatherStatus.isNotEmpty()) Hint(vm.weatherStatus)
        }
        Spacer(Modifier.height(Gap))

        // ---- atmosphere
        DopeCard(title = "Atmosphere", accent = Purple) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumField("Temp", a.tempF, { vm.setConditions(c.copy(atmo = a.copy(tempF = it))) }, Modifier.weight(1f), "°F", allowNegative = true)
                NumField("Station pressure", a.pressureInHg, { vm.setConditions(c.copy(atmo = a.copy(pressureInHg = it))) }, Modifier.weight(1f), "inHg")
            }
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumField("Humidity", a.humidityPct, { vm.setConditions(c.copy(atmo = a.copy(humidityPct = it.coerceIn(0.0, 100.0)))) }, Modifier.weight(1f), "%")
                NumField("Altitude", a.altitudeFt, { vm.setConditions(c.copy(atmo = a.copy(altitudeFt = it))) }, Modifier.weight(1f), "ft")
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { vm.setConditions(c.copy(atmo = a.copy(pressureInHg = Atmosphere.standardPressureInHg(a.altitudeFt)))) }, Modifier.weight(1f)) { Text("Pressure from altitude", fontFamily = Barlow, fontSize = 13.sp) }
                OutlinedButton(onClick = { vm.saveCurrentAtmoAsZero() }, Modifier.weight(1f)) { Text("Save as zero conditions", fontFamily = Barlow, fontSize = 13.sp) }
            }
            vm.profile?.let { p ->
                Spacer(Modifier.height(4.dp))
                Hint("Zero conditions on file: ${fmt0(p.zeroAtmo.tempF)}°F, ${fmt2(p.zeroAtmo.pressureInHg)} inHg, ${fmt0(p.zeroAtmo.altitudeFt)} ft")
            }
        }
        Spacer(Modifier.height(Gap))

        // ---- wind
        DopeCard(title = "Wind", accent = Green) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumField("Speed", c.windMph, { vm.setWind(mph = it) }, Modifier.weight(1f), "mph")
                NumField("From (clock)", c.windClock, { vm.setWind(clock = it) }, Modifier.weight(1f), "h")
            }
            Spacer(Modifier.height(4.dp))
            Hint("12 = headwind, 3 = from your right, 6 = tailwind, 9 = from your left. Quarter hours allowed (2.25 = 2:15). The dial on Solve is quicker.")
        }
        Spacer(Modifier.height(Gap))

        // ---- geometry
        DopeCard(title = "Shot geometry", accent = Blue) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumField("Incline (+ up)", c.inclineDeg, { vm.setConditions(c.copy(inclineDeg = it.coerceIn(-80.0, 80.0))) }, Modifier.weight(1f), "°", allowNegative = true)
                NumField("Azimuth", c.azimuthDeg ?: 0.0, { vm.setConditions(c.copy(azimuthDeg = it)) }, Modifier.weight(1f), "°")
            }
            Spacer(Modifier.height(6.dp))
            OutlinedButton(
                onClick = {
                    compassBusy = true
                    scope.launch {
                        val h = vm.sensors.readHeadingDeg()
                        status = if (h != null) { vm.setConditions(vm.conditions.copy(azimuthDeg = Math.round(h).toDouble())); "Azimuth set from compass: ${fmt0(h)}°" } else "No compass reading"
                        compassBusy = false
                    }
                },
                Modifier.fillMaxWidth(), enabled = !compassBusy,
            ) { Text(if (compassBusy) "Reading compass…" else "Set azimuth from compass  (top of phone toward target)", fontFamily = Barlow, fontSize = 13.sp) }
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                NumField("Latitude", c.latitudeDeg ?: 0.0, { vm.setConditions(c.copy(latitudeDeg = it)) }, Modifier.weight(1f), "°", allowNegative = true)
                NumField("Longitude", c.longitudeDeg ?: 0.0, { vm.setConditions(c.copy(longitudeDeg = it)) }, Modifier.weight(1f), "°", allowNegative = true)
            }
            Spacer(Modifier.height(4.dp))
            SwitchRow("Coriolis", c.useCoriolis, { vm.setConditions(c.copy(useCoriolis = it)) }, sub = "Needs latitude and azimuth. About 0.1 mil at 1000 yd")
        }
        Spacer(Modifier.height(24.dp))
    }
}
