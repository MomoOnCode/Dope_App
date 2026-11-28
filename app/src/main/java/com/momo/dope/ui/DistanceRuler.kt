package com.momo.dope.ui

import androidx.compose.animation.core.animateDecay
import androidx.compose.animation.core.FloatExponentialDecaySpec
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Distance tape: drag it sideways under the fixed centre marker to scrub the distance in 1 yd steps, flick it
 * to travel far, tap the left or right half to nudge by 1 yd.
 */
@Composable
fun DistanceRuler(yd: Double, maxYd: Double, onChange: (Double) -> Unit, modifier: Modifier = Modifier, height: Dp = 56.dp) {
    val density = LocalDensity.current
    val pxPerYd = with(density) { 2.dp.toPx() }
    val cur by rememberUpdatedState(yd)
    val max by rememberUpdatedState(maxYd.toFloat())
    val change by rememberUpdatedState(onChange)

    // Continuous tape position in yards; the reported distance is this rounded to a whole yard.
    var p by remember { mutableFloatStateOf(yd.toFloat()) }
    var busy by remember { mutableStateOf(false) }
    var fling by remember { mutableStateOf<Job?>(null) }
    // Follow outside changes (typed value, buttons, card row) unless a drag or flick is driving it.
    LaunchedEffect(yd) { if (!busy) p = yd.toFloat() }

    fun move(v: Float) {
        p = v.coerceIn(0f, max)
        val r = p.roundToInt().toDouble()
        if (r != cur) change(r)
    }
    val drag = rememberDraggableState { d -> move(p - d / pxPerYd) }
    val measurer = rememberTextMeasurer()
    val majorStyle = numStyle(14.sp, Ink)
    val minorStyle = numStyle(12.sp, Muted)
    val tick = Muted
    val marker = Accent

    Canvas(
        modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(10.dp))
            .background(PanelAlt)
            .draggable(
                drag, Orientation.Horizontal,
                startDragImmediately = busy,   // a touch stops a running flick
                onDragStarted = { fling?.cancel(); busy = true },
                onDragStopped = { v ->
                    fling = launch {
                        animateDecay(p, -v / pxPerYd, FloatExponentialDecaySpec(frictionMultiplier = 1.6f)) { value, _ -> move(value) }
                        p = p.roundToInt().toFloat()
                        busy = false
                    }
                },
            )
            .pointerInput(Unit) {
                detectTapGestures { o -> if (!busy) change(cur + if (o.x < size.width / 2f) -1.0 else 1.0) }
            }
    ) {
        val dp = density.density
        val cx = size.width / 2f
        val half = cx / pxPerYd
        var t = (floor((p - half) / 5f).toInt() * 5).coerceAtLeast(0)
        val last = min(ceil(p + half), max).toInt()
        while (t <= last) {
            val x = cx + (t - p) * pxPerYd
            val hundred = t % 100 == 0
            val fifty = t % 50 == 0
            val h = (if (hundred) 22f else if (fifty) 16f else if (t % 10 == 0) 10f else 5f) * dp
            drawLine(if (hundred) Ink else tick.copy(alpha = if (fifty) 1f else 0.55f), Offset(x, size.height - h), Offset(x, size.height), (if (fifty) 1.8f else 1.1f) * dp)
            if (fifty) {
                val l = measurer.measure(t.toString(), if (hundred) majorStyle else minorStyle)
                drawText(l, topLeft = Offset(x - l.size.width / 2f, 6f * dp))
            }
            t += 5
        }
        // fixed centre marker
        drawLine(marker, Offset(cx, 0f), Offset(cx, size.height), 2f * dp)
        drawPath(Path().apply { moveTo(cx - 6f * dp, 0f); lineTo(cx + 6f * dp, 0f); lineTo(cx, 7f * dp); close() }, marker)
    }
}
