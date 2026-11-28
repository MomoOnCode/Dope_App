package com.momo.dope.ui

import android.graphics.Paint
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Clock-face wind dial. 12 is downrange (the target), you are in the centre. Drag or tap anywhere on the
 * face to set the clock position the wind is blowing FROM; the arrow shows the wind blowing in from the rim.
 * Snaps to quarter hours.
 */
@Composable
fun WindDial(clock: Double, speedMph: Double, onClock: (Double) -> Unit, modifier: Modifier = Modifier, size: Dp = 150.dp) {
    val density = LocalDensity.current
    val labelPaint = remember { Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER } }
    val accent = Green

    fun toClock(p: Offset, w: Float, h: Float): Double {
        val dx = p.x - w / 2f
        val dy = p.y - h / 2f
        var deg = atan2(dx.toDouble(), -dy.toDouble()) * 180.0 / PI
        if (deg < 0) deg += 360.0
        val c = (deg / 30.0 * 4).roundToInt() / 4.0
        return if (c == 0.0) 12.0 else c
    }

    Canvas(
        modifier
            .size(size)
            .pointerInput(Unit) { detectDragGestures { change, _ -> change.consume(); onClock(toClock(change.position, this.size.width.toFloat(), this.size.height.toFloat())) } }
            .pointerInput(Unit) { detectTapGestures { p -> onClock(toClock(p, this.size.width.toFloat(), this.size.height.toFloat())) } }
    ) {
        val cx = this.size.width / 2f
        val cy = this.size.height / 2f
        val dp = density.density
        val r = this.size.minDimension / 2f - 8f * dp

        drawCircle(PanelAlt, r, Offset(cx, cy))
        drawCircle(Border, r, Offset(cx, cy), style = Stroke(1.5f * dp))
        labelPaint.textSize = 11f * dp
        labelPaint.color = Muted.toArgb()
        for (h in 1..12) {
            val a = (h * 30.0) * PI / 180.0
            val major = h % 3 == 0
            val inner = r - (if (major) 9f else 4f) * dp
            drawLine(if (major) Muted else Border, Offset(cx + (inner * sin(a)).toFloat(), cy - (inner * cos(a)).toFloat()), Offset(cx + (r * sin(a)).toFloat(), cy - (r * cos(a)).toFloat()), (if (major) 2f else 1.2f) * dp)
            if (major) {
                val lr = r - 19f * dp
                drawContext.canvas.nativeCanvas.drawText(h.toString(), cx + (lr * sin(a)).toFloat(), cy - (lr * cos(a)).toFloat() + 4f * dp, labelPaint)
            }
        }
        // target marker: small triangle outside the rim at 12
        val tri = Path().apply {
            moveTo(cx, cy - r - 1f * dp)
            lineTo(cx - 5f * dp, cy - r - 8f * dp)
            lineTo(cx + 5f * dp, cy - r - 8f * dp)
            close()
        }
        drawPath(tri, Ink)
        drawCircle(Ink, 3f * dp, Offset(cx, cy))

        // wind arrow: from the rim at the clock position, pointing in toward the shooter
        val a = (clock * 30.0) * PI / 180.0
        val tail = Offset(cx + (r * 0.92f * sin(a)).toFloat(), cy - (r * 0.92f * cos(a)).toFloat())
        val head = Offset(cx + (r * 0.28f * sin(a)).toFloat(), cy - (r * 0.28f * cos(a)).toFloat())
        val w = (2f + (speedMph / 6.0).coerceAtMost(4.0).toFloat()) * dp
        drawLine(accent, tail, head, w)
        val dirx = head.x - tail.x; val diry = head.y - tail.y
        val len = sqrt(dirx * dirx + diry * diry).coerceAtLeast(1f)
        val ux = dirx / len; val uy = diry / len
        val hs = 9f * dp
        val path = Path().apply {
            moveTo(head.x, head.y)
            lineTo(head.x - ux * hs - uy * hs * 0.6f, head.y - uy * hs + ux * hs * 0.6f)
            lineTo(head.x - ux * hs + uy * hs * 0.6f, head.y - uy * hs - ux * hs * 0.6f)
            close()
        }
        drawPath(path, accent)
        drawCircle(accent, 6f * dp, tail)
    }
}
