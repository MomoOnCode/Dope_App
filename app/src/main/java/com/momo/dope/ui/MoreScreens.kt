package com.momo.dope.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material.icons.filled.TrackChanges
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Icon
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.momo.dope.AppViewModel
import com.momo.dope.ballistics.DragModel
import com.momo.dope.ballistics.Solver
import com.momo.dope.ballistics.Wind
import com.momo.dope.elevStr
import com.momo.dope.fmt0
import com.momo.dope.fmt1
import com.momo.dope.fmt2
import com.momo.dope.fmtG
import com.momo.dope.model.HoldMode
import com.momo.dope.model.Profile
import com.momo.dope.model.ThemeMode
import com.momo.dope.model.TruingKind
import com.momo.dope.model.toShotSpec
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun MoreScreen(vm: AppViewModel) {
    var page by rememberSaveable { mutableStateOf("menu") }
    var editId by rememberSaveable { mutableStateOf<String?>(null) }
    BackHandler(enabled = page != "menu") { if (page == "edit") page = "profiles" else page = "menu" }
    when (page) {
        "menu" -> Column(Modifier.fillMaxSize().padding(horizontal = Gutter), verticalArrangement = Arrangement.spacedBy(Gap)) {
            ScreenHeader("More")
            MenuItem("Rifle profiles", "Loads, zero, scope corrections", Icons.Filled.Bookmarks, Accent) { page = "profiles" }
            MenuItem("Truing", "Calibrate velocity, BC, zero and scope tracking to real hits", Icons.Filled.TrackChanges, Blue) { page = "truing" }
            MenuItem("Tools", "Mil ranging, mils to inches, wind components", Icons.Filled.Straighten, Green) { page = "tools" }
            MenuItem("Settings", "Card step, rounding, screen, magnification", Icons.Filled.Tune, Purple) { page = "settings" }
            Spacer(Modifier.weight(1f))
            Text("Dope · 7mm Rem Mag · EBR-7C MRAD", style = labelStyle(Muted, 10.sp), modifier = Modifier.padding(bottom = 12.dp))
        }
        "profiles" -> Column(Modifier.fillMaxSize().padding(horizontal = Gutter)) { SubHeader("Rifle profiles") { page = "menu" }; ProfilesScreen(vm, onEdit = { editId = it; page = "edit" }) }
        "edit" -> Column(Modifier.fillMaxSize().padding(horizontal = Gutter)) { SubHeader(if (editId == null) "New profile" else "Edit profile") { page = "profiles" }; ProfileEditScreen(vm, editId, onDone = { page = "profiles" }) }
        "truing" -> Column(Modifier.fillMaxSize().padding(horizontal = Gutter)) { SubHeader("Truing") { page = "menu" }; TruingScreen(vm) }
        "tools" -> Column(Modifier.fillMaxSize().padding(horizontal = Gutter)) { SubHeader("Tools") { page = "menu" }; ToolsScreen(vm) }
        "settings" -> Column(Modifier.fillMaxSize().padding(horizontal = Gutter)) { SubHeader("Settings") { page = "menu" }; SettingsScreen(vm) }
    }
}

@Composable
private fun MenuItem(title: String, sub: String, icon: androidx.compose.ui.graphics.vector.ImageVector, color: androidx.compose.ui.graphics.Color, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().background(Panel, RoundedCornerShape(16.dp)).border(1.dp, Border, RoundedCornerShape(16.dp)).clickable(onClick = onClick).padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(42.dp).background(color.copy(alpha = 0.15f), RoundedCornerShape(12.dp)), contentAlignment = Alignment.Center) {
            Icon(icon, title, tint = color, modifier = Modifier.size(24.dp))
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = Ink, fontFamily = Barlow, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
            Text(sub, color = Muted, fontFamily = Barlow, fontSize = 13.sp)
        }
        Text("›", color = Muted, fontSize = 22.sp)
    }
}

// ---------------------------------------------------------------- profiles
@Composable
fun ProfilesScreen(vm: AppViewModel, onEdit: (String?) -> Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        for (p in vm.data.profiles) {
            val active = p.id == vm.profile?.id
            Column(
                Modifier.fillMaxWidth().background(if (active) palette.activeRow else Panel, RoundedCornerShape(12.dp))
                    .clickable { vm.selectProfile(p.id) }.padding(14.dp)
            ) {
                Text(p.name, color = if (active) Accent else Ink, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                Text("${fmtG(p.weightGr)} gr · ${p.dragModel} ${fmtG(p.bc)}${if (p.bcFactor != 1.0) " ×${fmt2(p.bcFactor)}" else ""} · ${fmt0(p.effectiveMv)} fps${if (p.truedMvFps != null) " trued" else ""} · zero ${fmt0(p.zeroYd)}", color = Muted, fontSize = 12.sp)
                Text("1:${fmtG(p.twistIn)} twist · sight ${fmtG(p.sightHeightIn)}\"${if (p.zeroOffsetMil != 0.0) " · zero offset ${fmt1(p.zeroOffsetMil)}" else ""}${if (p.scopeTrackingFactor != 1.0) " · tracking ${fmt2(p.scopeTrackingFactor)}" else ""}", color = Muted, fontSize = 12.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(onClick = { onEdit(p.id) }) { Text("Edit") }
                    TextButton(onClick = { vm.upsertProfile(p.copy(id = java.util.UUID.randomUUID().toString(), name = p.name + " copy", truingHistory = emptyList())) }) { Text("Duplicate") }
                    if (vm.data.profiles.size > 1) TextButton(onClick = { vm.deleteProfile(p.id) }) { Text("Delete", color = Warn) }
                }
            }
        }
        Button(onClick = { onEdit(null) }, Modifier.fillMaxWidth()) { Text("New profile") }
    }
}

@Composable
fun ProfileEditScreen(vm: AppViewModel, id: String?, onDone: () -> Unit) {
    val base = remember(id) { vm.data.profiles.firstOrNull { it.id == id } ?: Profile(name = "New load", bullet = "", bc = 0.3, weightGr = 160.0, lengthIn = 1.4, mvFps = 2900.0) }
    var p by remember(id) { mutableStateOf(base) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        TextFieldRow("Profile name", p.name, { p = p.copy(name = it) })
        TextFieldRow("Rifle", p.rifle, { p = p.copy(rifle = it) })
        TextFieldRow("Bullet / load", p.bullet, { p = p.copy(bullet = it) })
        SectionTitle("Bullet")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            SingleChoiceSegmentedButtonRow(Modifier.weight(1f)) {
                DragModel.entries.forEachIndexed { i, m ->
                    SegmentedButton(selected = p.dragModel == m, onClick = { p = p.copy(dragModel = m) }, shape = SegmentedButtonDefaults.itemShape(i, 2)) { Text(m.name) }
                }
            }
            NumField("BC", p.bc, { p = p.copy(bc = it) }, Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NumField("Weight", p.weightGr, { p = p.copy(weightGr = it) }, Modifier.weight(1f), "gr")
            NumField("Diameter", p.diameterIn, { p = p.copy(diameterIn = it) }, Modifier.weight(1f), "in")
            NumField("Length", p.lengthIn, { p = p.copy(lengthIn = it) }, Modifier.weight(1f), "in")
        }
        SectionTitle("Rifle")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NumField("Muzzle velocity", p.mvFps, { p = p.copy(mvFps = it) }, Modifier.weight(1f), "fps")
            NumField("Twist 1:", p.twistIn, { p = p.copy(twistIn = it) }, Modifier.weight(1f), "in")
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NumField("Sight height", p.sightHeightIn, { p = p.copy(sightHeightIn = it) }, Modifier.weight(1f), "in")
            NumField("Zero range", p.zeroYd, { p = p.copy(zeroYd = it) }, Modifier.weight(1f), "yd")
        }
        SectionTitle("Zero conditions")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NumField("Temp", p.zeroAtmo.tempF, { p = p.copy(zeroAtmo = p.zeroAtmo.copy(tempF = it)) }, Modifier.weight(1f), "°F")
            NumField("Pressure", p.zeroAtmo.pressureInHg, { p = p.copy(zeroAtmo = p.zeroAtmo.copy(pressureInHg = it)) }, Modifier.weight(1f), "inHg")
            NumField("Altitude", p.zeroAtmo.altitudeFt, { p = p.copy(zeroAtmo = p.zeroAtmo.copy(altitudeFt = it)) }, Modifier.weight(1f), "ft")
        }
        SectionTitle("Corrections (normally set by truing)")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NumField("Trued MV (0 = none)", p.truedMvFps ?: 0.0, { p = p.copy(truedMvFps = if (it > 0) it else null) }, Modifier.weight(1f), "fps")
            NumField("BC factor", p.bcFactor, { p = p.copy(bcFactor = it) }, Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NumField("Zero offset (+high)", p.zeroOffsetMil, { p = p.copy(zeroOffsetMil = it) }, Modifier.weight(1f), "mil", allowNegative = true)
            NumField("Scope tracking", p.scopeTrackingFactor, { p = p.copy(scopeTrackingFactor = it) }, Modifier.weight(1f))
        }
        TextFieldRow("Notes", p.notes, { p = p.copy(notes = it) })
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = onDone, Modifier.weight(1f)) { Text("Cancel") }
            Button(onClick = { vm.upsertProfile(p); onDone() }, Modifier.weight(1f)) { Text("Save") }
        }
        Spacer(Modifier.height(24.dp))
    }
}

// ---------------------------------------------------------------- truing
@Composable
fun TruingScreen(vm: AppViewModel) {
    val prof = vm.profile ?: return
    var kind by rememberSaveable { mutableStateOf(TruingKind.MUZZLE_VELOCITY) }
    var yd by rememberSaveable { mutableStateOf(600.0) }
    var dialed by rememberSaveable { mutableStateOf(0.0) }
    var impact by rememberSaveable { mutableStateOf(0.0) }
    var measured by rememberSaveable { mutableStateOf(10.0) }
    var result by remember { mutableStateOf<Pair<Double, Double>?>(null) }

    val predicted = vm.predictedElev(yd)
    val observed = dialed - impact
    val focus = LocalFocusManager.current

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(prof.name, color = Ink, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            for ((k, label) in listOf(TruingKind.ZERO_OFFSET to "Zero", TruingKind.MUZZLE_VELOCITY to "Velocity", TruingKind.BC_FACTOR to "BC", TruingKind.SCOPE_TRACKING to "Tracking")) {
                FilterChip(selected = kind == k, onClick = { kind = k; result = null }, label = { Text(label) })
            }
        }
        when (kind) {
            TruingKind.ZERO_OFFSET -> {
                Text("Shoot a group at ${fmt0(prof.zeroYd)} yd aiming at the centre. Enter where the group centre landed, in mils, + = high.", color = Muted, fontSize = 13.sp)
                NumField("Group centre (+ high / − low)", impact, { impact = it }, Modifier.fillMaxWidth(), "mil", allowNegative = true)
                Text("Current zero offset ${fmt2(prof.zeroOffsetMil)} → new ${fmt2(impact)}. Holds will be reduced by this amount.", color = Ink, fontSize = 13.sp)
                Button(onClick = { vm.applyTruing(kind, prof.zeroYd, 0.0, impact, prof.zeroOffsetMil, impact) }, Modifier.fillMaxWidth()) { Text("Apply zero offset") }
            }
            TruingKind.SCOPE_TRACKING -> {
                Text("Tall-target test: dial a large value, shoot, and measure how far the group actually moved (inches ÷ (yards × 0.036) = mils).", color = Muted, fontSize = 13.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NumField("Dialed", dialed.takeIf { it != 0.0 } ?: 10.0, { dialed = it }, Modifier.weight(1f), "mil")
                    NumField("Measured", measured, { measured = it }, Modifier.weight(1f), "mil")
                }
                val d = if (dialed != 0.0) dialed else 10.0
                val factor = if (d > 0) measured / d else 1.0
                Text("Tracking factor ${fmt2(prof.scopeTrackingFactor)} → ${fmt2(factor)}. Dial values are divided by this.", color = Ink, fontSize = 13.sp)
                Button(onClick = { vm.applyTruing(kind, 0.0, d, measured, prof.scopeTrackingFactor, factor) }, Modifier.fillMaxWidth(), enabled = factor in 0.9..1.1) { Text("Apply tracking factor") }
                if (factor !in 0.9..1.1) Text("Factor outside 0.90–1.10: check the numbers.", color = Warn, fontSize = 12.sp)
            }
            else -> {
                val hint = if (kind == TruingKind.MUZZLE_VELOCITY)
                    "Shoot at a mid-range target (500–700 yd, well supersonic) under the CURRENT conditions on the Env tab. Enter what you dialed (or held) and where the group centre landed."
                else
                    "Only after velocity is trued. Shoot at 900–1200 yd (bullet still supersonic). Enter what you dialed and where the group landed."
                Text(hint, color = Muted, fontSize = 13.sp)
                NumField("Distance", yd, { yd = it; result = null }, Modifier.fillMaxWidth(), "yd")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NumField("Elevation used", dialed, { dialed = it; result = null }, Modifier.weight(1f), "mil", allowNegative = true)
                    NumField("Impact (+high / −low)", impact, { impact = it; result = null }, Modifier.weight(1f), "mil", allowNegative = true)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Predicted ${predicted?.let { elevStr(it) } ?: "—"} · actual needed ${elevStr(observed)}" +
                        (predicted?.let { " · error ${fmt2(observed - it)} mil" } ?: ""), color = Ink, fontSize = 14.sp, modifier = Modifier.weight(1f))
                    if (predicted != null && dialed != predicted) TextButton(onClick = { dialed = predicted; result = null }) { Text("Use predicted", color = Accent, fontSize = 13.sp) }
                }
                Text("Hit low? Enter a negative impact. Low means more elevation was needed, so velocity or BC goes DOWN.", color = Muted, fontSize = 12.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { focus.clearFocus(); result = vm.previewTruing(kind, yd, observed) }, Modifier.weight(1f)) { Text("Solve") }
                    Button(onClick = {
                        focus.clearFocus()
                        val r = result ?: vm.previewTruing(kind, yd, observed)
                        if (r != null) { vm.applyTruing(kind, yd, predicted ?: 0.0, observed, r.first, r.second); result = null }
                    }, Modifier.weight(1f), enabled = predicted != null) { Text("Apply") }
                }
                result?.let { (before, after) ->
                    val spec = prof.toShotSpec(vm.conditions)
                    val specAfter = if (kind == TruingKind.MUZZLE_VELOCITY) spec.copy(mvFps = after) else spec.copy(bcFactor = after)
                    val b1000 = Solver.at(spec, 1000.0)?.dropMil
                    val a1000 = Solver.at(specAfter, 1000.0)?.dropMil
                    val label = if (kind == TruingKind.MUZZLE_VELOCITY) "Velocity ${fmt0(before)} → ${fmt0(after)} fps" else "BC factor ${fmt2(before)} → ${fmt2(after)} (BC ${fmt2(prof.bc * after)})"
                    Column(Modifier.fillMaxWidth().background(Panel, RoundedCornerShape(12.dp)).padding(12.dp)) {
                        Text(label, color = Accent, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        if (b1000 != null && a1000 != null) Text("At 1000 yd: ${elevStr(b1000 - prof.zeroOffsetMil)} → ${elevStr(a1000 - prof.zeroOffsetMil)}", color = Ink, fontSize = 14.sp)
                        if (vm.truingAtLimit(kind, after)) Text("Solver hit its limit: it could not match these numbers. Check the elevation used, the distance, and the sign of the impact.", color = Warn, fontSize = 12.sp)
                        else if (kind == TruingKind.MUZZLE_VELOCITY && abs(after - prof.mvFps) > 150) Text("More than 150 fps from the box value: double-check the zero, sight height and the shot.", color = Warn, fontSize = 12.sp)
                    }
                }
            }
        }
        SectionTitle("Applied corrections")
        Text("MV ${fmt0(prof.effectiveMv)} fps${if (prof.truedMvFps != null) " (trued from ${fmt0(prof.mvFps)})" else " (box)"} · BC factor ${fmt2(prof.bcFactor)} · zero offset ${fmt2(prof.zeroOffsetMil)} · tracking ${fmt2(prof.scopeTrackingFactor)}", color = Ink, fontSize = 13.sp)
        OutlinedButton(onClick = { vm.revertTruing() }, Modifier.fillMaxWidth()) { Text("Revert all to box values") }
        if (prof.truingHistory.isNotEmpty()) {
            SectionTitle("History")
            val df = remember { SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US) }
            for (r in prof.truingHistory.reversed()) {
                Text("${df.format(Date(r.timestampMs))} · ${r.kind.name.lowercase().replace('_', ' ')} @ ${fmt0(r.yd)} yd: ${fmtG(r.before)} → ${fmtG(r.after)} (observed ${fmt2(r.observedMil)}, predicted ${fmt2(r.predictedMil)})", color = Muted, fontSize = 12.sp)
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

// ---------------------------------------------------------------- tools
@Composable
fun ToolsScreen(vm: AppViewModel) {
    var sizeIn by rememberSaveable { mutableStateOf(18.0) }
    var mils by rememberSaveable { mutableStateOf(1.0) }
    var yd by rememberSaveable { mutableStateOf(vm.data.distanceYd) }
    var mil2 by rememberSaveable { mutableStateOf(1.0) }
    var wMph by rememberSaveable { mutableStateOf(10.0) }
    var wClock by rememberSaveable { mutableStateOf(2.0) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // ---- quick reference at one range: what a mil is worth, and the wind factor for the active load
        val spec = vm.spec
        val zeroRad = vm.zeroRad
        // Wind-only drift for a 10 mph full-value crosswind (no spin, no Coriolis), same as the card's W/10 column.
        val w10 = remember(spec, zeroRad, yd) {
            if (spec == null || zeroRad == null || yd <= 0) null
            else Solver.at(spec.copy(wind = Wind.fromClock(10.0, 9.0), latitudeDeg = null, azimuthDeg = null), yd, zeroRad)?.let { abs(it.windMil - it.spinMil) }
        }
        val inPerMil = yd * 0.036
        DopeCard(title = "At ${fmt0(yd)} yd", accent = Green, trailing = {
            if (yd != vm.data.distanceYd) TextButton(onClick = { yd = vm.data.distanceYd }, contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 6.dp), modifier = Modifier.height(28.dp)) {
                Text("Use solve distance (${fmt0(vm.data.distanceYd)})", color = Accent, fontFamily = Barlow, fontSize = 12.sp)
            }
        }) {
            NumField("Distance", yd, { yd = it }, Modifier.fillMaxWidth(), "yd")
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Stat("in per mil", fmt1(inPerMil), color = Accent)
                Stat("in per click", fmt2(inPerMil * vm.settings.clickMil))
                Stat("W/10 mil", w10?.let { fmt2(it) } ?: "—", color = Blue)
                Stat("W/10 in", w10?.let { fmt1(it * inPerMil) } ?: "—")
            }
            Spacer(Modifier.height(8.dp))
            Hint("W/10 is the wind hold for a 10 mph full-value crosswind with ${vm.profile?.name ?: "no profile"} in the current conditions. Scale it: 5 mph is half, 15 mph is 1.5×." +
                (w10?.let { " Per 1 mph: ${fmt2(it / 10)} mil." } ?: " The bullet does not reach this distance."))
        }

        SectionTitle("Mil ranging")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NumField("Target size", sizeIn, { sizeIn = it }, Modifier.weight(1f), "in")
            NumField("Reads", mils, { mils = it }, Modifier.weight(1f), "mil")
        }
        Text(if (mils > 0) "Range ≈ ${fmt0(sizeIn * 27.78 / mils)} yd" else "—", color = Accent, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        Text("An ${fmtG(sizeIn)}\" target at ${fmt0(yd)} yd subtends ${fmt2(sizeIn / (yd * 0.036))} mil", color = Muted, fontSize = 13.sp)

        SectionTitle("Mils ↔ inches")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NumField("Distance", yd, { yd = it }, Modifier.weight(1f), "yd")
            NumField("Mils", mil2, { mil2 = it }, Modifier.weight(1f), "mil")
        }
        Text("${fmtG(mil2)} mil at ${fmt0(yd)} yd = ${fmt1(mil2 * yd * 0.036)} in · 1 click (0.1) = ${fmt2(yd * 0.0036)} in", color = Accent, fontSize = 18.sp, fontWeight = FontWeight.Bold)

        SectionTitle("Wind components")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NumField("Speed", wMph, { wMph = it }, Modifier.weight(1f), "mph")
            NumField("From (clock)", wClock, { wClock = it }, Modifier.weight(1f), "h")
        }
        val cross = wMph * abs(sin(wClock * 30 * Math.PI / 180))
        val head = wMph * cos(wClock * 30 * Math.PI / 180)
        Text("Crosswind ${fmt1(cross)} mph (${fmt0(abs(sin(wClock * 30 * Math.PI / 180)) * 100)} % value) · ${if (head >= 0) "headwind" else "tailwind"} ${fmt1(abs(head))} mph", color = Accent, fontSize = 16.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(24.dp))
    }
}

// ---------------------------------------------------------------- settings
@Composable
fun SettingsScreen(vm: AppViewModel) {
    val s = vm.settings
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionTitle("Card")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NumField("Start", s.cardStartYd, { vm.setSettings(s.copy(cardStartYd = it)) }, Modifier.weight(1f), "yd")
            NumField("Step", s.cardStepYd, { vm.setSettings(s.copy(cardStepYd = it.coerceAtLeast(5.0))) }, Modifier.weight(1f), "yd")
            NumField("Max", s.maxYd, { vm.setSettings(s.copy(maxYd = it.coerceIn(200.0, 3000.0))) }, Modifier.weight(1f), "yd")
        }
        SectionTitle("Scope")
        Text("${s.scopeName} · ${s.reticleName}", color = Ink, fontSize = 14.sp)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NumField("Click", s.clickMil, { vm.setSettings(s.copy(clickMil = it)) }, Modifier.weight(1f), "mil")
            NumField("Magnification", s.magnification, { vm.setSettings(s.copy(magnification = it.coerceIn(5.0, 25.0))) }, Modifier.weight(1f), "×")
        }
        SwitchRow("Round dial values to clicks", s.roundToClick, { vm.setSettings(s.copy(roundToClick = it)) })
        SwitchRow("Keep screen on", s.keepScreenOn, { vm.setSettings(s.copy(keepScreenOn = it)) })
        SectionTitle("Appearance")
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            val modes = listOf(ThemeMode.DARK to "Dark", ThemeMode.LIGHT to "Light", ThemeMode.SYSTEM to "Follow phone")
            modes.forEachIndexed { i, (m, label) ->
                SegmentedButton(selected = s.themeMode == m, onClick = { vm.setSettings(s.copy(themeMode = m)) }, shape = SegmentedButtonDefaults.itemShape(i, modes.size)) { Text(label, fontSize = 12.sp) }
            }
        }
        SectionTitle("Default hold mode")
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            val modes = listOf(HoldMode.DIAL_ELEV_HOLD_WIND to "Dial E / hold W", HoldMode.HOLD_BOTH to "Hold both", HoldMode.DIAL_BOTH to "Dial both")
            modes.forEachIndexed { i, (m, label) ->
                SegmentedButton(selected = s.holdMode == m, onClick = { vm.setSettings(s.copy(holdMode = m)) }, shape = SegmentedButtonDefaults.itemShape(i, modes.size)) { Text(label, fontSize = 12.sp) }
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}


