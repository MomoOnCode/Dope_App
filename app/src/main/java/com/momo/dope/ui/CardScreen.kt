package com.momo.dope.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.momo.dope.AppViewModel
import android.widget.Toast
import androidx.compose.material.icons.filled.SaveAlt
import com.momo.dope.data.CardExport
import com.momo.dope.data.cardElevStr
import com.momo.dope.data.cardW10Str
import com.momo.dope.data.cardWindStr
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Notes
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.layout.size
import com.momo.dope.elevStr
import com.momo.dope.fmt0
import com.momo.dope.fmt1
import com.momo.dope.fmt2
import com.momo.dope.windHoldStr
import kotlin.math.abs

@Composable
fun CardScreen(vm: AppViewModel, onPick: () -> Unit) {
    val prof = vm.profile ?: return
    val card = vm.card ?: return
    val w10 = vm.cardWind10
    val st = vm.settings
    Column(Modifier.fillMaxSize().padding(horizontal = Gutter)) {
        val ctx = LocalContext.current
        ScreenHeader("Dope card") {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { CardExport.shareText(ctx, CardExport.text(prof, vm.conditions, vm.cardRows(), st.cardInches), "Dope card · ${prof.name}") }, modifier = Modifier.size(36.dp)) { Icon(Icons.Filled.Notes, "Share as text", tint = Muted) }
                IconButton(onClick = {
                    val path = CardExport.saveToPictures(ctx, CardExport.render(ctx, prof, vm.conditions, st, vm.cardRows()), prof.name)
                    Toast.makeText(ctx, if (path != null) "Saved to $path" else "Could not save the card", Toast.LENGTH_LONG).show()
                }, modifier = Modifier.size(36.dp)) { Icon(Icons.Filled.SaveAlt, "Save to phone", tint = Accent) }
                IconButton(onClick = { CardExport.share(ctx, CardExport.render(ctx, prof, vm.conditions, st, vm.cardRows()), "Dope card · ${prof.name}") }, modifier = Modifier.size(36.dp)) { Icon(Icons.Filled.Share, "Share image", tint = Accent) }
                IconButton(onClick = { CardExport.print(ctx, CardExport.render(ctx, prof, vm.conditions, st, vm.cardRows()), "Dope card · ${prof.name}") }, modifier = Modifier.size(36.dp)) { Icon(Icons.Filled.Print, "Print", tint = Accent) }
            }
        }
        LoadPills(vm)
        Spacer(Modifier.height(6.dp))
        ConditionPills(vm)
        Spacer(Modifier.height(Gap))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("STEP", style = labelStyle(), modifier = Modifier.padding(end = 4.dp))
            for (s in listOf(25.0, 50.0, 100.0)) {
                FilterChip(
                    selected = st.cardStepYd == s, onClick = { vm.setSettings(st.copy(cardStepYd = s)) },
                    label = { Text("${fmt0(s)}", fontFamily = Condensed, fontSize = 16.sp) },
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = Accent.copy(alpha = 0.22f), selectedLabelColor = Ink, containerColor = Panel, labelColor = Muted),
                    border = FilterChipDefaults.filterChipBorder(enabled = true, selected = st.cardStepYd == s, borderColor = Border, selectedBorderColor = Accent.copy(alpha = 0.6f)),
                )
            }
            Spacer(Modifier.weight(1f))
            FilterChip(
                selected = st.cardInches, onClick = { vm.setSettings(st.copy(cardInches = !st.cardInches)) },
                label = { Text(if (st.cardInches) "INCHES" else "MRAD", fontFamily = Condensed, fontSize = 16.sp) },
                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = Accent.copy(alpha = 0.22f), selectedLabelColor = Ink, containerColor = Panel, labelColor = Ink),
                border = FilterChipDefaults.filterChipBorder(enabled = true, selected = st.cardInches, borderColor = Border, selectedBorderColor = Accent.copy(alpha = 0.6f)),
            )
        }
        Spacer(Modifier.height(Gap))
        Column(
            Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(16.dp))
                .background(Panel)
                .border(1.dp, Border, RoundedCornerShape(16.dp))
        ) {
            Row(Modifier.fillMaxWidth().background(PanelAlt).padding(vertical = 8.dp)) {
                val inch = st.cardInches
                Head("YD", 1f); Head(if (inch) "DROP IN" else "ELEV", 1.1f, Accent); Head(if (inch) "WIND IN" else "WIND", 1f, Blue); Head(if (inch) "W/10 IN" else "W/10", 1f); Head("FPS", 0.9f); Head("MACH", 0.8f)
            }
            LazyColumn(Modifier.fillMaxSize()) {
                items(card.points) { p ->
                    val h = vm.makeHold(p, prof, st)
                    val w10mil = w10?.points?.firstOrNull { it.yd == p.yd }?.let { it.windMil - it.spinMil }
                    val selected = p.yd == vm.data.distanceYd
                    val whole = p.yd % 100.0 == 0.0
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .background(if (selected) Accent.copy(alpha = 0.18f) else if (whole) palette.rowAlt else Color.Transparent)
                            .clickable { vm.setDistance(p.yd); onPick() }
                            .padding(vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Cell(fmt0(p.yd), 1f, if (whole) Ink else Muted)
                        Cell(cardElevStr(h.dialElevMil, h.elevMil, p.yd, st.cardInches), 1.1f, Accent)
                        Cell(cardWindStr(h.driftMil, p.yd, st.cardInches), 1f, Blue)
                        Cell(cardW10Str(w10mil, p.yd, st.cardInches), 1f, Muted)
                        Cell(fmt0(p.fps), 0.9f, Muted)
                        Cell(fmt2(p.mach), 0.8f, if (p.mach < 1.2) Warn else Muted)
                    }
                }
            }
        }
        Text("tap a row to solve it · tap MRAD / INCHES to switch units", style = labelStyle(Muted, 10.sp), modifier = Modifier.padding(vertical = 6.dp))
    }
}

@Composable
private fun RowScope.Head(text: String, weight: Float, color: Color = Muted) {
    Text(text, Modifier.weight(weight), style = labelStyle(color, 10.sp), textAlign = TextAlign.Center)
}

@Composable
private fun RowScope.Cell(text: String, weight: Float, color: Color) {
    Text(text, Modifier.weight(weight), style = numStyle(21.sp, color), textAlign = TextAlign.Center, maxLines = 1, softWrap = false)
}
