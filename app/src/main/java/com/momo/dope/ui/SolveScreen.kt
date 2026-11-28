package com.momo.dope.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.momo.dope.AppViewModel
import com.momo.dope.clockStr
import com.momo.dope.elevStr
import com.momo.dope.fmt0
import com.momo.dope.fmt1
import com.momo.dope.fmt2
import com.momo.dope.model.HoldMode
import com.momo.dope.reticle.Ebr7c
import com.momo.dope.reticle.ReticleView
import com.momo.dope.windHoldStr
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun SolveScreen(vm: AppViewModel, reticleOnTop: Boolean, onOpenEnv: () -> Unit, onOpenReticle: () -> Unit) {
    val hold = vm.hold
    val settings = vm.settings
    Column(Modifier.fillMaxSize()) {
        if (reticleOnTop) {
            ReticleView(Modifier.weight(1f).fillMaxWidth(), hold?.reticle, settings.magnification)
        }
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Gutter)
        ) {
            ScreenHeader("Solve") { ProfilePicker(vm) }
            ConditionPills(vm, onClick = onOpenEnv)
            Spacer(Modifier.height(Gap))
            DistanceCard(vm)
            Spacer(Modifier.height(Gap))
            if (hold != null) {
                SolutionCard(vm, onOpenReticle)
                Spacer(Modifier.height(Gap))
                WindCard(vm)
                Spacer(Modifier.height(Gap))
                StatsCard(vm)
                Spacer(Modifier.height(Gap))
                HoldModeSelector(vm)
            } else {
                DopeCard(title = "Solution", accent = Warn) { Text("Bullet does not reach ${fmt0(vm.data.distanceYd)} yd", color = Warn, fontFamily = Barlow) }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
fun ProfilePicker(vm: AppViewModel) {
    var menu by remember { mutableStateOf(false) }
    Box {
        Row(
            Modifier
                .background(PanelAlt, RoundedCornerShape(10.dp))
                .border(1.dp, Border, RoundedCornerShape(10.dp))
                .clickable { menu = true }
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(vm.profile?.name ?: "No profile", color = Ink, fontFamily = Barlow, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis, modifier = Modifier.widthIn(max = 190.dp))
            Spacer(Modifier.width(6.dp))
            Text("▾", color = Accent, fontSize = 14.sp)
        }
        DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
            for (p in vm.data.profiles) {
                DropdownMenuItem(text = { Text(p.name, fontFamily = Barlow) }, onClick = { vm.selectProfile(p.id); menu = false })
            }
        }
    }
}

@Composable
fun DistanceCard(vm: AppViewModel) {
    val d = vm.data.distanceYd
    val max = vm.settings.maxYd
    DopeCard(title = "Distance", accent = Ink) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            BigNumber(fmt0(d), size = 64.sp)
            Spacer(Modifier.width(8.dp))
            Text("YD", style = labelStyle(Muted, 14.sp), modifier = Modifier.padding(top = 18.dp))
            Spacer(Modifier.weight(1f))
            NumField("Set", d, { vm.setDistance(it) }, Modifier.width(112.dp))
        }
        Slider(
            value = d.toFloat(),
            onValueChange = { vm.setDistance((it / 5f).roundToInt() * 5.0) },
            valueRange = 0f..max.toFloat(),
            colors = SliderDefaults.colors(thumbColor = Accent, activeTrackColor = Accent, inactiveTrackColor = PanelAlt),
        )
        BumpRow(10.0, 50.0, { vm.bumpDistance(it) })
    }
}

@Composable
fun SolutionCard(vm: AppViewModel, onOpenReticle: () -> Unit = {}) {
    val h = vm.hold ?: return
    val p = h.point
    val (elevLabel, elevVal) = when (h.mode) {
        HoldMode.HOLD_BOTH -> "Hold elev" to h.elevMil
        else -> "Dial elev" to h.dialElevMil
    }
    val (windLabel, windVal) = when (h.mode) {
        HoldMode.DIAL_BOTH -> "Dial wind" to h.dialWindMil
        else -> "Hold wind" to h.driftMil
    }
    DopeCard(title = "Solution", accent = Accent, trailing = {
        if (h.subsonic) Text("SUBSONIC", style = labelStyle(Warn)) else if (h.transonic) Text("TRANSONIC", style = labelStyle(Warn))
    }) {
        Row(Modifier.fillMaxWidth()) {
            Column(Modifier.weight(1f)) {
                Text(elevLabel.uppercase(), style = labelStyle(Accent))
                BigNumber(elevStr(elevVal), color = Accent, size = 76.sp)
                val revs = abs(h.dialElevMil) / 10.0
                Hint(if (h.mode == HoldMode.HOLD_BOTH) "turret at zero" else if (abs(h.dialElevMil) >= 10) "${revs.toInt()} rev + ${fmt1(abs(h.dialElevMil) % 10)} on the turret" else "${(abs(h.dialElevMil) / vm.settings.clickMil).roundToInt()} clicks")
            }
            Column(Modifier.weight(1f)) {
                Text(windLabel.uppercase(), style = labelStyle(Blue))
                BigNumber(windHoldStr(windVal), color = Blue, size = 76.sp)
                Hint("incl. spin ${fmt2(p.spinMil)}")
            }
        }
        Spacer(Modifier.height(8.dp))
        if (h.mode == HoldMode.DIAL_BOTH) {
            Row(Modifier.fillMaxWidth().background(PanelAlt, RoundedCornerShape(10.dp)).padding(horizontal = 10.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("RETICLE", style = labelStyle(Muted, 10.sp))
                Spacer(Modifier.width(10.dp))
                Text("dial both, hold the centre dot", color = Ink, fontFamily = Barlow, fontSize = 14.sp)
            }
        } else {
            Row(
                Modifier.fillMaxWidth()
                    .background(Accent.copy(alpha = 0.14f), RoundedCornerShape(10.dp))
                    .border(1.dp, Accent.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                    .clickable(onClick = onOpenReticle)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text("SEE RETICLE", style = labelStyle(Accent, 11.sp))
                    Text(Ebr7c.describe(h.reticle.x, h.reticle.y), color = Ink, fontFamily = Barlow, fontSize = 14.sp)
                }
                Text("›", color = Accent, fontSize = 24.sp)
            }
        }
        if (h.transonic) {
            Spacer(Modifier.height(6.dp))
            Hint(if (h.subsonic) "Subsonic at Mach ${fmt2(p.mach)}: the solution is unreliable here." else "Mach ${fmt2(p.mach)}: expect the real drop to drift from the prediction.")
        }
    }
}

@Composable
fun WindCard(vm: AppViewModel) {
    val c = vm.conditions
    val cross = c.windMph * abs(sin(c.windClock * 30 * Math.PI / 180))
    val head = c.windMph * cos(c.windClock * 30 * Math.PI / 180)
    DopeCard(title = "Wind", accent = Green, trailing = {
        Text("${fmt1(cross)} cross · ${fmt1(abs(head))} ${if (head >= 0) "head" else "tail"}", style = labelStyle(Muted, 11.sp))
    }) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
            WindDial(c.windClock, c.windMph, { vm.setWind(clock = it) }, size = 136.dp)
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.Bottom) {
                    BigNumber(fmt0(c.windMph), size = 48.sp)
                    Spacer(Modifier.width(6.dp))
                    Text("MPH", style = labelStyle(Muted, 12.sp), modifier = Modifier.padding(bottom = 9.dp))
                }
                Row(verticalAlignment = Alignment.Bottom) {
                    Text("FROM", style = labelStyle(Green, 11.sp), modifier = Modifier.padding(bottom = 6.dp, end = 8.dp))
                    BigNumber(clockStr(c.windClock), color = Green, size = 32.sp)
                }
                Slider(
                    value = c.windMph.toFloat(), onValueChange = { vm.setWind(mph = it.roundToInt().toDouble()) }, valueRange = 0f..40f,
                    colors = SliderDefaults.colors(thumbColor = Green, activeTrackColor = Green, inactiveTrackColor = PanelAlt),
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        BumpRow(1.0, 5.0, { vm.setWind(mph = c.windMph + it) })
        Spacer(Modifier.height(8.dp))
        Hint("Drag the dial to where the wind is coming from. The marker at 12 is the target.")
    }
}

@Composable
fun StatsCard(vm: AppViewModel) {
    val p = vm.hold?.point ?: return
    DopeCard(title = "Bullet at ${fmt0(p.yd)} yd", accent = Muted) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Stat("fps", fmt0(p.fps))
            Stat("Mach", fmt2(p.mach), color = if (p.mach < 1.2) Warn else Ink)
            Stat("ft·lb", fmt0(p.energyFtLb))
            Stat("TOF s", fmt2(p.timeS))
            Stat("drop in", fmt0(abs(p.heightIn)))
            Stat("SG", fmt2(vm.stability))
        }
    }
}

@Composable
fun HoldModeSelector(vm: AppViewModel) {
    val modes = listOf(HoldMode.DIAL_ELEV_HOLD_WIND to "Dial E · hold W", HoldMode.HOLD_BOTH to "Hold both", HoldMode.DIAL_BOTH to "Dial both")
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
        modes.forEachIndexed { i, (m, label) ->
            SegmentedButton(
                selected = vm.settings.holdMode == m,
                onClick = { vm.setSettings(vm.settings.copy(holdMode = m)) },
                shape = SegmentedButtonDefaults.itemShape(i, modes.size),
                colors = SegmentedButtonDefaults.colors(activeContainerColor = Accent.copy(alpha = 0.2f), activeContentColor = Ink, inactiveContainerColor = Panel, inactiveContentColor = Muted, activeBorderColor = Border, inactiveBorderColor = Border),
            ) { Text(label, fontFamily = Barlow, fontSize = 13.sp) }
        }
    }
}
