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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CenterFocusWeak
import androidx.compose.ui.unit.sp
import com.momo.dope.AppViewModel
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
    val overlay = Modifier
        .fillMaxWidth()
        .padding(horizontal = 10.dp, vertical = 8.dp)
        .background(Color(0xD90A0C0F), RoundedCornerShape(14.dp))
        .border(1.dp, Border, RoundedCornerShape(14.dp))
        .padding(10.dp)

    Box(Modifier.fillMaxSize()) {
        ReticleView(Modifier.fillMaxSize(), hold = hold?.reticle, magnification = st.magnification, tapPoint = tap, onTap = { tap = it }, onLongPress = { tap = null }, resetKey = resetKey)

        Column(Modifier.align(Alignment.TopCenter).then(overlay)) {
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

        Column(Modifier.align(Alignment.BottomCenter).then(overlay)) {
            BumpRow(10.0, 50.0, { vm.bumpDistance(it) })
            Spacer(Modifier.height(6.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("MPH", style = labelStyle(Green, 10.sp), modifier = Modifier.width(40.dp))
                Column(Modifier.weight(1f)) { BumpRow(1.0, 5.0, { vm.setWind(mph = vm.conditions.windMph + it) }) }
            }
            Spacer(Modifier.height(6.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("FROM", style = labelStyle(Green, 10.sp), modifier = Modifier.width(40.dp))
                SmallButton("−¼h") { vm.setWind(clock = vm.conditions.windClock - 0.25) }
                SmallButton("+¼h") { vm.setWind(clock = vm.conditions.windClock + 0.25) }
                Spacer(Modifier.weight(1f))
                if (hold != null && abs(hold.reticle.y) > 10.5) { Text("OFF TREE", style = labelStyle(Warn)); Spacer(Modifier.width(8.dp)) }
                androidx.compose.material3.IconButton(onClick = { resetKey++ }, modifier = Modifier.size(44.dp).background(PanelAlt, RoundedCornerShape(10.dp))) {
                    androidx.compose.material3.Icon(Icons.Filled.CenterFocusWeak, "Recenter", tint = Ink)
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

@Composable
private fun SmallButton(label: String, onClick: () -> Unit) {
    androidx.compose.material3.Button(
        onClick = onClick, modifier = Modifier.height(44.dp).width(58.dp), shape = RoundedCornerShape(10.dp),
        colors = androidx.compose.material3.ButtonDefaults.buttonColors(containerColor = PanelAlt, contentColor = Ink),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp),
    ) { Text(label, style = numStyle(18.sp)) }
}
