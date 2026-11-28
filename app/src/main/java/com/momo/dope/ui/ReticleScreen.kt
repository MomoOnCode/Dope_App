package com.momo.dope.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CenterFocusWeak
import androidx.compose.ui.unit.sp
import com.momo.dope.AppViewModel
import com.momo.dope.clockStr
import com.momo.dope.fmt0
import com.momo.dope.fmt1
import com.momo.dope.reticle.Ebr7c
import com.momo.dope.reticle.HoldPoint
import com.momo.dope.reticle.ReticleTap
import com.momo.dope.reticle.ReticleView
import kotlin.math.abs
import kotlin.math.roundToInt

/** Full-screen reticle with the hold marker. Tap anywhere to read mils (for calling a miss). */
@Composable
fun ReticleScreen(vm: AppViewModel) {
    val hold = vm.hold
    val st = vm.settings
    var tap by remember { mutableStateOf<HoldPoint?>(null) }
    var resetKey by remember { mutableStateOf(0) }
    // Heights of the top and bottom panels, so the reticle rests in the middle of the gap between them.
    var topH by remember { mutableStateOf(0) }
    var bottomH by remember { mutableStateOf(0) }
    val overlay = Modifier
        .fillMaxWidth()
        .padding(horizontal = 10.dp, vertical = 8.dp)
        .background(Bg.copy(alpha = 0.85f), RoundedCornerShape(14.dp))
        .border(1.dp, Border, RoundedCornerShape(14.dp))
        .padding(10.dp)

    Box(Modifier.fillMaxSize()) {
        ReticleView(Modifier.fillMaxSize(), hold = hold?.reticle, magnification = st.magnification, tapPoint = tap, onTap = { tap = it }, onLongPress = { tap = null }, resetKey = resetKey, centerOffset = Offset(0f, (topH - bottomH) / 2f))

        Column(Modifier.align(Alignment.TopCenter).onSizeChanged { topH = it.height }.then(overlay)) {
            SolutionPills(vm, hold, big = true)
            Spacer(Modifier.height(6.dp))
            ConditionPills(vm, showAtmo = false)
            if (hold != null) {
                Spacer(Modifier.height(4.dp))
                Text(Ebr7c.describe(hold.reticle.x, hold.reticle.y), color = Ink, fontFamily = Barlow, fontSize = 13.sp)
            }
            tap?.let {
                val v = if (it.y >= 0) "${fmt1(it.y)} low" else "${fmt1(-it.y)} high"
                val h = if (it.x >= 0) "${fmt1(it.x)} right" else "${fmt1(-it.x)} left"
                Text("TAP  $v, $h  ·  ${Ebr7c.describe(it.x, it.y)}  ·  long-press clears", color = ReticleTap, fontFamily = Barlow, fontSize = 12.sp)
            }
        }

        Column(Modifier.align(Alignment.BottomCenter).onSizeChanged { bottomH = it.height }.then(overlay)) {
            DistanceRuler(vm.data.distanceYd, st.maxYd, { vm.setDistance(it) }, height = 48.dp)
            Spacer(Modifier.height(6.dp))
            // Wind: drag the dial to where it blows from (12 = the target), bump the speed beside it.
            val c = vm.conditions
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                WindDial(c.windClock, c.windMph, { vm.setWind(clock = it) }, size = 112.dp)
                Column(Modifier.weight(1f)) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(fmt0(c.windMph), style = numStyle(30.sp))
                        Spacer(Modifier.width(4.dp))
                        Text("MPH", style = labelStyle(Muted, 10.sp))
                        Spacer(Modifier.width(10.dp))
                        Text("FROM", style = labelStyle(Green, 10.sp))
                        Spacer(Modifier.width(4.dp))
                        Text(clockStr(c.windClock), style = numStyle(30.sp, Green))
                        Spacer(Modifier.weight(1f))
                        if (hold != null && abs(hold.reticle.y) > 10.5) { Text("OFF TREE", style = labelStyle(Warn)); Spacer(Modifier.width(8.dp)) }
                        androidx.compose.material3.IconButton(onClick = { resetKey++ }, modifier = Modifier.size(44.dp).background(PanelAlt, RoundedCornerShape(10.dp))) {
                            androidx.compose.material3.Icon(Icons.Filled.CenterFocusWeak, "Recenter", tint = Ink)
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    BumpRow(1.0, 5.0, { vm.setWind(mph = c.windMph + it) })
                }
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("${fmt0(st.magnification)}×", style = numStyle(20.sp, Muted), modifier = Modifier.width(40.dp))
                Slider(
                    value = st.magnification.toFloat(), onValueChange = { vm.setSettings(st.copy(magnification = it.roundToInt().toDouble())) }, valueRange = 5f..25f,
                    modifier = Modifier.weight(1f),
                    colors = SliderDefaults.colors(thumbColor = Muted, activeTrackColor = Muted, inactiveTrackColor = PanelAlt),
                )
            }
        }
    }
}
