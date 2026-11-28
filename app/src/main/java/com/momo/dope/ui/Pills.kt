package com.momo.dope.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.momo.dope.AppViewModel
import com.momo.dope.Hold
import com.momo.dope.clockStr
import com.momo.dope.elevStr
import com.momo.dope.fmt0
import com.momo.dope.fmt1
import com.momo.dope.fmt2
import com.momo.dope.model.HoldMode
import com.momo.dope.windHoldStr

/** One colour per kind of information so the eye can find it fast. */
object PillColors {
    val Distance get() = Ink
    val Elev get() = Accent
    val WindHold get() = Blue
    val WindCond get() = Green
    val Atmo get() = Purple
    val Load get() = Muted
    val Warn get() = com.momo.dope.ui.Warn
}

/** Small label + value token with a coloured frame. */
@Composable
fun Pill(label: String, value: String, color: Color, modifier: Modifier = Modifier, onClick: (() -> Unit)? = null, big: Boolean = false) {
    var m = modifier
        .background(color.copy(alpha = 0.12f), RoundedCornerShape(8.dp))
        .border(1.dp, color.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
    if (onClick != null) m = m.clickable(onClick = onClick)
    Row(m.padding(horizontal = 9.dp, vertical = if (big) 5.dp else 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = labelStyle(color, if (big) 11.sp else 10.sp))
        if (value.isNotEmpty()) {
            Spacer(Modifier.width(6.dp))
            Text(value, style = numStyle(if (big) 22.sp else 17.sp), maxLines = 1, softWrap = false)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PillRow(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    FlowRow(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) { content() }
}

/** The solution for the current distance: distance, elevation, wind hold (+ Mach warning). */
@Composable
fun SolutionPills(vm: AppViewModel, hold: Hold?, big: Boolean = true) {
    PillRow {
        Pill("YD", fmt0(vm.data.distanceYd), PillColors.Distance, big = big)
        if (hold != null) {
            when (hold.mode) {
                HoldMode.DIAL_ELEV_HOLD_WIND -> { Pill("DIAL", elevStr(hold.dialElevMil), PillColors.Elev, big = big); Pill("HOLD", windHoldStr(hold.driftMil), PillColors.WindHold, big = big) }
                HoldMode.HOLD_BOTH -> { Pill("HOLD", elevStr(hold.elevMil), PillColors.Elev, big = big); Pill("HOLD", windHoldStr(hold.driftMil), PillColors.WindHold, big = big) }
                HoldMode.DIAL_BOTH -> { Pill("DIAL", elevStr(hold.dialElevMil), PillColors.Elev, big = big); Pill("DIAL", windHoldStr(hold.dialWindMil), PillColors.WindHold, big = big) }
            }
            if (hold.subsonic) Pill("SUBSONIC", "M" + fmt2(hold.point.mach), PillColors.Warn, big = big)
            else if (hold.transonic) Pill("TRANSONIC", "M" + fmt2(hold.point.mach), PillColors.Warn, big = big)
        } else Pill("OUT OF RANGE", "", PillColors.Warn, big = big)
    }
}

/** Conditions: wind + atmosphere. Tapping opens the Env tab. */
@Composable
fun ConditionPills(vm: AppViewModel, onClick: (() -> Unit)? = null, showAtmo: Boolean = true) {
    val c = vm.conditions
    val a = c.atmo
    PillRow {
        Pill("WIND", "${fmt0(c.windMph)} mph", PillColors.WindCond, onClick = onClick)
        Pill("FROM", clockStr(c.windClock), PillColors.WindCond, onClick = onClick)
        if (showAtmo) {
            Pill("DA", "${fmt0(a.toAtmosphere().densityAltitudeFt)} ft", PillColors.Atmo, onClick = onClick)
            Pill("TEMP", "${fmt0(a.tempF)}°F", PillColors.Atmo, onClick = onClick)
            Pill("PRESS", fmt2(a.pressureInHg), PillColors.Atmo, onClick = onClick)
        }
        if (c.inclineDeg != 0.0) Pill("INCLINE", "${fmt0(c.inclineDeg)}°", PillColors.Atmo, onClick = onClick)
        if (c.useCoriolis) Pill("CORIOLIS", c.azimuthDeg?.let { "${fmt0(it)}°" } ?: "on", PillColors.Atmo, onClick = onClick)
    }
}

/** Rifle/load facts. */
@Composable
fun LoadPills(vm: AppViewModel) {
    val p = vm.profile ?: return
    PillRow {
        Pill("MV", "${fmt0(p.effectiveMv)}${if (p.truedMvFps != null) "*" else ""}", PillColors.Load)
        Pill(p.dragModel.name, fmt2(p.bc * p.bcFactor) + (if (p.bcFactor != 1.0) "*" else ""), PillColors.Load)
        Pill("ZERO", "${fmt0(p.zeroYd)} yd", PillColors.Load)
        if (p.zeroOffsetMil != 0.0) Pill("Z-OFF", fmt1(p.zeroOffsetMil), PillColors.Load)
        if (p.scopeTrackingFactor != 1.0) Pill("TRACK", fmt2(p.scopeTrackingFactor), PillColors.Load)
    }
}
