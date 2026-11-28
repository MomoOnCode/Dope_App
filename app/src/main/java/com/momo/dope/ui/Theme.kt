package com.momo.dope.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.momo.dope.R
import com.momo.dope.fmtG

// ---- palette ----------------------------------------------------------------------------
class Palette(
    val dark: Boolean,
    val bg: Color, val panel: Color, val panelAlt: Color, val border: Color, val ink: Color, val muted: Color,
    val accent: Color, val blue: Color, val green: Color, val purple: Color, val warn: Color,
    /** Text/icons on top of an accent-filled control. */
    val onAccent: Color,
    /** Tint for the whole-hundred rows of the card. */
    val rowAlt: Color,
    /** Background of the selected profile. */
    val activeRow: Color,
    /** Selected chip / segmented-button fill. */
    val selected: Color,
    val reticleInk: Color, val reticleScene: Color, val reticleTap: Color,
    val watermark: Color,
)

val DarkPalette = Palette(
    dark = true,
    bg = Color(0xFF0A0C0F), panel = Color(0xFF151A20), panelAlt = Color(0xFF1C2229), border = Color(0xFF262E37),
    ink = Color(0xFFF2F4F6), muted = Color(0xFF8C9BAA),
    accent = Color(0xFFFF7A1A), blue = Color(0xFF4FC3F7), green = Color(0xFF7ED957), purple = Color(0xFFB39DDB), warn = Color(0xFFFF4D4D),
    onAccent = Color.Black, rowAlt = Color(0xFF181E25), activeRow = Color(0xFF2B1A0C), selected = Color(0xFF4A3220),
    reticleInk = Color(0xFFF2F4F6), reticleScene = Color(0xFF1B2127), reticleTap = Color(0xFF4DD0E1),
    watermark = Color(0x16BEC8D2),
)

/** Light mode: darker, more saturated hues so the numbers stay readable on white in daylight. */
val LightPalette = Palette(
    dark = false,
    bg = Color(0xFFE6E9ED), panel = Color(0xFFFFFFFF), panelAlt = Color(0xFFEDF0F3), border = Color(0xFFC6CDD5),
    ink = Color(0xFF14181C), muted = Color(0xFF55616D),
    accent = Color(0xFFC75300), blue = Color(0xFF0B6FB0), green = Color(0xFF2E7D32), purple = Color(0xFF5E35B1), warn = Color(0xFFC62828),
    onAccent = Color.White, rowAlt = Color(0xFFF3F5F7), activeRow = Color(0xFFFFEAD9), selected = Color(0xFFFFDDC2),
    reticleInk = Color(0xFF0E1114), reticleScene = Color(0xFFFAFBFC), reticleTap = Color(0xFF00838F),
    watermark = Color(0x1A3C4650),
)

/** Active palette. Compose state, so every screen and canvas that reads a colour redraws when it changes. */
var palette by mutableStateOf(DarkPalette)
    private set

val Bg: Color get() = palette.bg
val Panel: Color get() = palette.panel
val PanelAlt: Color get() = palette.panelAlt
val Border: Color get() = palette.border
val Ink: Color get() = palette.ink
val Muted: Color get() = palette.muted
val Accent: Color get() = palette.accent
val Blue: Color get() = palette.blue
val Green: Color get() = palette.green
val Purple: Color get() = palette.purple
val Warn: Color get() = palette.warn
val OnAccent: Color get() = palette.onAccent

// ---- type -------------------------------------------------------------------------------
val Barlow = FontFamily(
    Font(R.font.barlow_regular, FontWeight.Normal),
    Font(R.font.barlow_medium, FontWeight.Medium),
    Font(R.font.barlow_semibold, FontWeight.SemiBold),
    Font(R.font.barlow_semibold, FontWeight.Bold),
)
val Condensed = FontFamily(
    Font(R.font.barlow_condensed_medium, FontWeight.Medium),
    Font(R.font.barlow_condensed_semibold, FontWeight.SemiBold),
    Font(R.font.barlow_condensed_semibold, FontWeight.Bold),
)

/** Numbers: condensed, semibold, tight. */
fun numStyle(size: TextUnit, color: Color = Ink) = TextStyle(fontFamily = Condensed, fontWeight = FontWeight.SemiBold, fontSize = size, color = color, lineHeight = size)
/** Small-caps label. */
fun labelStyle(color: Color = Muted, size: TextUnit = 11.sp) = TextStyle(fontFamily = Barlow, fontWeight = FontWeight.SemiBold, fontSize = size, color = color, letterSpacing = 1.2.sp)

private fun scheme(p: Palette) = if (p.dark) darkColorScheme(
    primary = p.accent, onPrimary = p.onAccent, secondary = p.blue, background = p.bg, onBackground = p.ink,
    surface = p.panel, onSurface = p.ink, surfaceVariant = p.panelAlt, onSurfaceVariant = p.muted, outline = p.border, error = p.warn,
    surfaceContainer = p.panel, surfaceContainerHigh = p.panelAlt, surfaceContainerHighest = p.panelAlt,
) else lightColorScheme(
    primary = p.accent, onPrimary = p.onAccent, secondary = p.blue, background = p.bg, onBackground = p.ink,
    surface = p.panel, onSurface = p.ink, surfaceVariant = p.panelAlt, onSurfaceVariant = p.muted, outline = p.border, outlineVariant = p.border, error = p.warn,
    surfaceContainerLowest = p.panel, surfaceContainerLow = p.panel, surfaceContainer = p.panel, surfaceContainerHigh = p.panelAlt, surfaceContainerHighest = p.panelAlt,
    secondaryContainer = p.selected, onSecondaryContainer = p.ink, primaryContainer = p.selected, onPrimaryContainer = p.ink,
)

@Composable
fun DopeTheme(dark: Boolean = true, content: @Composable () -> Unit) {
    val pal = if (dark) DarkPalette else LightPalette
    if (palette !== pal) palette = pal
    val scheme = remember(pal) { scheme(pal) }
    val base = Typography()
    val t = Typography(
        bodyLarge = base.bodyLarge.copy(fontFamily = Barlow), bodyMedium = base.bodyMedium.copy(fontFamily = Barlow), bodySmall = base.bodySmall.copy(fontFamily = Barlow),
        labelLarge = base.labelLarge.copy(fontFamily = Barlow, fontWeight = FontWeight.SemiBold), labelMedium = base.labelMedium.copy(fontFamily = Barlow), labelSmall = base.labelSmall.copy(fontFamily = Barlow),
        titleLarge = base.titleLarge.copy(fontFamily = Barlow), titleMedium = base.titleMedium.copy(fontFamily = Barlow), titleSmall = base.titleSmall.copy(fontFamily = Barlow),
    )
    MaterialTheme(colorScheme = scheme, typography = t, content = content)
}

// ---- layout pieces ------------------------------------------------------------------------
val Gutter = 16.dp
val Gap = 10.dp

/** Page header: wordmark + screen title, optional trailing slot. */
@Composable
fun ScreenHeader(title: String, trailing: (@Composable () -> Unit)? = null) {
    Row(Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Text("DOPE", style = TextStyle(fontFamily = Condensed, fontWeight = FontWeight.SemiBold, fontSize = 22.sp, color = Accent, letterSpacing = 3.sp))
        Box(Modifier.padding(horizontal = 10.dp).size(4.dp).background(Muted, RoundedCornerShape(2.dp)))
        Text(title.uppercase(), style = labelStyle(Ink, 13.sp), maxLines = 1, softWrap = false)
        Spacer(Modifier.weight(1f))
        trailing?.invoke()
    }
}

/** Sub-page header with a back affordance. */
@Composable
fun SubHeader(title: String, onBack: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(top = 2.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        TextButton(onClick = onBack, contentPadding = PaddingValues(horizontal = 4.dp)) { Text("‹  More", color = Accent, fontFamily = Barlow, fontSize = 15.sp) }
        Spacer(Modifier.width(6.dp))
        Text(title.uppercase(), style = labelStyle(Ink, 13.sp))
    }
}

/** Card container with an optional titled rail. */
@Composable
fun DopeCard(modifier: Modifier = Modifier, title: String? = null, accent: Color = Accent, trailing: (@Composable () -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier
            .fillMaxWidth()
            .background(Panel, RoundedCornerShape(16.dp))
            .border(1.dp, Border, RoundedCornerShape(16.dp))
            .padding(14.dp)
    ) {
        if (title != null) {
            Row(Modifier.fillMaxWidth().padding(bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.width(3.dp).height(14.dp).background(accent, RoundedCornerShape(2.dp)))
                Spacer(Modifier.width(8.dp))
                Text(title.uppercase(), style = labelStyle(Muted), modifier = Modifier.weight(1f))
                trailing?.invoke()
            }
        }
        content()
    }
}

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(text.uppercase(), modifier.padding(top = 12.dp, bottom = 4.dp), style = labelStyle())
}

@Composable
fun BigNumber(text: String, color: Color = Ink, size: TextUnit = 64.sp, modifier: Modifier = Modifier) {
    Text(text, modifier, style = numStyle(size, color), maxLines = 1, softWrap = false)
}

@Composable
fun Stat(label: String, value: String, modifier: Modifier = Modifier, color: Color = Ink, big: Boolean = false) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = numStyle(if (big) 56.sp else 24.sp, color), maxLines = 1, softWrap = false)
        Text(label, style = labelStyle(size = 10.sp))
    }
}

/** Numeric field that commits on focus loss or Done. [allowNegative] adds a ± button (Samsung's decimal keypad has no minus). */
@Composable
fun NumField(label: String, value: Double, onChange: (Double) -> Unit, modifier: Modifier = Modifier, suffix: String? = null, allowNegative: Boolean = false) {
    var text by remember { mutableStateOf(fmtG(value)) }
    val focus = LocalFocusManager.current
    fun commit() { text.trim().toDoubleOrNull()?.let { if (it != value) onChange(it) } }
    // Resync from outside (dial, sensors, weather) unless the text already means this value or is mid-edit ("-", ".", "").
    LaunchedEffect(value) {
        val parsed = text.trim().toDoubleOrNull()
        val midEdit = text.trim() in listOf("", "-", ".", "-.")
        if (parsed != value && !(parsed == null && midEdit)) text = fmtG(value)
    }
    OutlinedTextField(
        value = text,
        onValueChange = { text = it; commit() },
        label = { Text(label, fontFamily = Barlow) },
        suffix = suffix?.let { { Text(it, color = Muted, fontFamily = Barlow) } },
        leadingIcon = if (!allowNegative) null else {
            {
                TextButton(onClick = {
                    val t = text.trim()
                    text = if (t.startsWith("-")) t.drop(1) else if (t.isEmpty() || t == "0") "-" else "-$t"
                    text.toDoubleOrNull()?.let { if (it != value) onChange(it) }
                }, contentPadding = PaddingValues(0.dp)) { Text("±", color = Accent, fontSize = 18.sp, fontWeight = FontWeight.Bold) }
            }
        },
        singleLine = true,
        textStyle = TextStyle(fontFamily = Condensed, fontWeight = FontWeight.Medium, fontSize = 20.sp, color = Ink),
        colors = OutlinedTextFieldDefaults.colors(unfocusedBorderColor = Border, focusedBorderColor = Accent, unfocusedContainerColor = PanelAlt, focusedContainerColor = PanelAlt),
        shape = RoundedCornerShape(10.dp),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { commit(); focus.clearFocus() }),
        modifier = modifier.onFocusChanged { if (!it.isFocused) commit() },
    )
}

@Composable
fun TextFieldRow(label: String, value: String, onChange: (String) -> Unit, modifier: Modifier = Modifier) {
    OutlinedTextField(
        value = value, onValueChange = onChange, label = { Text(label, fontFamily = Barlow) }, singleLine = true,
        textStyle = TextStyle(fontFamily = Barlow, fontSize = 16.sp, color = Ink), shape = RoundedCornerShape(10.dp),
        colors = OutlinedTextFieldDefaults.colors(unfocusedBorderColor = Border, focusedBorderColor = Accent, unfocusedContainerColor = PanelAlt, focusedContainerColor = PanelAlt),
        modifier = modifier.fillMaxWidth(),
    )
}

/** Row of bump buttons: -b2 -b1 +b1 +b2 */
@Composable
fun BumpRow(step1: Double, step2: Double, onBump: (Double) -> Unit, format: (Double) -> String = { (if (it > 0) "+" else "−") + fmtG(kotlin.math.abs(it)) }) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        for (d in listOf(-step2, -step1, step1, step2)) {
            Button(
                onClick = { onBump(d) },
                modifier = Modifier.weight(1f).height(44.dp),
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(containerColor = PanelAlt, contentColor = Ink),
                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp),
            ) { Text(format(d), style = numStyle(20.sp)) }
        }
    }
}

@Composable
fun SwitchRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit, sub: String? = null) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(label, color = Ink, fontFamily = Barlow, fontSize = 15.sp)
            if (sub != null) Text(sub, color = Muted, fontFamily = Barlow, fontSize = 12.sp)
        }
        Switch(checked = checked, onCheckedChange = onChange, colors = SwitchDefaults.colors(checkedTrackColor = Accent, checkedThumbColor = OnAccent))
    }
}

@Composable
fun Hint(text: String) {
    Text(text, color = Muted, fontFamily = Barlow, fontSize = 12.sp, lineHeight = 16.sp)
}
