package com.momo.dope.reticle

import android.graphics.Paint
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import com.momo.dope.ui.palette
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import kotlin.math.max
import kotlin.math.min

/** Where to hold on the reticle, in mils (+x right, +y down). */
data class HoldPoint(val x: Double, val y: Double)

val ReticleInk: Color get() = palette.reticleInk
val ReticleAccent: Color get() = palette.accent
val ReticleTap: Color get() = palette.reticleTap
val SceneColor: Color get() = palette.reticleScene

/**
 * Draws the EBR-7C MRAD reticle as seen through the scope at [magnification] (FFP: the reticle scales with
 * the image, so lower magnification shows more field of view with a smaller-looking reticle).
 * Pinch to zoom, drag to pan, tap to read a mil coordinate.
 */
@Composable
fun ReticleView(
    modifier: Modifier = Modifier,
    hold: HoldPoint?,
    magnification: Double,
    tapPoint: HoldPoint? = null,
    onTap: ((HoldPoint) -> Unit)? = null,
    onLongPress: (() -> Unit)? = null,
    showTree: Boolean = true,
    resetKey: Int = 0,
    /** Shifts the resting centre of the reticle (px), e.g. up so panels over the bottom of the view do not cover the tree. */
    centerOffset: Offset = Offset.Zero,
) {
    var zoom by remember { mutableFloatStateOf(1f) }
    var pan by remember { mutableStateOf(Offset.Zero) }
    LaunchedEffect(resetKey) { zoom = 1f; pan = Offset.Zero }
    val density = LocalDensity.current
    val rest by rememberUpdatedState(centerOffset)
    val labelPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER }
    }

    // Field of view across the view, in mils, for this magnification (24 ft @ 100 yd at 5x per Vortex).
    val fovMil = (80.0 * 5.0 / magnification.coerceIn(5.0, 25.0))

    Canvas(
        modifier
            .pointerInput(Unit) {
                detectTransformGestures { centroid, panDelta, zoomDelta, _ ->
                    val newZoom = (zoom * zoomDelta).coerceIn(0.5f, 8f)
                    // keep the point under the fingers fixed while zooming
                    val c = Offset(size.width / 2f, size.height / 2f) + rest
                    pan = (pan + panDelta) + (centroid - c - pan) * (1 - newZoom / zoom)
                    zoom = newZoom
                }
            }
            .pointerInput(onTap, onLongPress) {
                detectTapGestures(
                    onTap = { p ->
                        if (onTap != null) {
                            val pxPerMil = basePxPerMil(size.width.toFloat(), size.height.toFloat(), fovMil) * zoom
                            val c = Offset(size.width / 2f, size.height / 2f) + rest + pan
                            onTap(HoldPoint(((p.x - c.x) / pxPerMil).toDouble(), ((p.y - c.y) / pxPerMil).toDouble()))
                        }
                    },
                    onDoubleTap = { zoom = 1f; pan = Offset.Zero },
                    onLongPress = { onLongPress?.invoke() },
                )
            }
    ) {
        val pxPerMil = basePxPerMil(size.width, size.height, fovMil) * zoom
        val center = Offset(size.width / 2f, size.height / 2f) + rest + pan
        val fovRadius = (fovMil / 2.0 * pxPerMil).toFloat()
        drawCircle(SceneColor, fovRadius, center)
        drawReticle(center, pxPerMil.toFloat(), fovRadius, labelPaint, density.density, showTree)
        drawCircle(Color.Black, fovRadius, center, style = Stroke(width = 2f * density.density))

        tapPoint?.let { drawMarker(center, pxPerMil.toFloat(), it, ReticleTap, density.density, ring = false) }
        hold?.let { drawMarker(center, pxPerMil.toFloat(), it, ReticleAccent, density.density, ring = true) }
    }
}

private fun basePxPerMil(w: Float, h: Float, fovMil: Double): Float = (min(w, h) / fovMil).toFloat()

private fun DrawScope.drawMarker(center: Offset, pxPerMil: Float, p: HoldPoint, color: Color, dp: Float, ring: Boolean) {
    val o = Offset(center.x + (p.x * pxPerMil).toFloat(), center.y + (p.y * pxPerMil).toFloat())
    val dash = PathEffect.dashPathEffect(floatArrayOf(6f * dp, 6f * dp))
    // guide lines back to the axes
    drawLine(color.copy(alpha = 0.6f), Offset(o.x, center.y), o, strokeWidth = 1.5f * dp, pathEffect = dash)
    drawLine(color.copy(alpha = 0.6f), Offset(center.x, o.y), o, strokeWidth = 1.5f * dp, pathEffect = dash)
    if (ring) drawCircle(color, 11f * dp, o, style = Stroke(1.5f * dp))
    drawCircle(color, (if (ring) 2.5f else 4f) * dp, o)
}

private fun DrawScope.drawReticle(center: Offset, pxPerMil: Float, fovRadius: Float, paint: Paint, dp: Float, showTree: Boolean) {
    val ink = ReticleInk
    paint.color = ink.toArgb()
    fun px(m: Double) = (m * pxPerMil).toFloat()
    fun stroke(mil: Double) = max(px(mil), 1.2f * dp)
    val line = stroke(Ebr7c.LINE)
    val cx = center.x
    val cy = center.y

    // centre dot
    drawCircle(ink, max(px(Ebr7c.CENTER_DOT / 2), 2f * dp), center)

    // horizontal stadia + ticks (both sides)
    for (side in intArrayOf(-1, 1)) {
        drawLine(ink, Offset(cx + side * px(Ebr7c.GAP), cy), Offset(cx + side * px(Ebr7c.H_STADIA_END), cy), line)
        for (t in Ebr7c.horizontalTicks) {
            val x = cx + side * px(t.pos)
            drawLine(ink, Offset(x, cy - px(t.before)), Offset(x, cy + px(t.after)), stroke(t.width))
        }
        // heavy post
        drawRect(ink, Offset(if (side < 0) cx - fovRadius - 10f else cx + px(Ebr7c.POST_START), cy - px(Ebr7c.POST_THICK / 2)),
            Size(fovRadius - px(Ebr7c.POST_START) + 10f, px(Ebr7c.POST_THICK)))
    }
    // vertical stadia up
    drawLine(ink, Offset(cx, cy - px(Ebr7c.GAP)), Offset(cx, cy - px(Ebr7c.V_STADIA_END)), line)
    for (t in Ebr7c.upTicks) {
        val y = cy - px(t.pos)
        drawLine(ink, Offset(cx - px(t.before), y), Offset(cx + px(t.after), y), stroke(t.width))
    }
    // thin line above the stadia to the edge
    drawLine(ink, Offset(cx, cy - px(10.5)), Offset(cx, cy - fovRadius - 10f), line)
    // vertical stadia down
    drawLine(ink, Offset(cx, cy + px(Ebr7c.GAP)), Offset(cx, cy + px(Ebr7c.V_STADIA_END)), line)
    for (t in Ebr7c.downTicks) {
        val y = cy + px(t.pos)
        drawLine(ink, Offset(cx - px(t.before), y), Offset(cx + px(t.after), y), stroke(t.width))
    }
    // bottom post
    drawRect(ink, Offset(cx - px(Ebr7c.POST_THICK / 2), cy + px(Ebr7c.BOTTOM_POST_START)), Size(px(Ebr7c.POST_THICK), fovRadius + 10f))

    // tree
    if (showTree) {
        for (row in 1..10) {
            val y = cy + px(row.toDouble())
            for ((x, d) in Ebr7c.rowDots(row)) {
                val r = max(px(d / 2), 1.6f * dp)
                drawCircle(ink, r, Offset(cx + px(x), y))
                drawCircle(ink, r, Offset(cx - px(x), y))
            }
        }
    }

    // numbers (only when there is room to read them)
    val textPx = max(px(0.45), 9f * dp)
    if (pxPerMil > 6f * dp) {
        paint.textSize = textPx
        val c = drawContext.canvas.nativeCanvas
        for (n in Ebr7c.horizontalNumbers) {
            val yText = cy - px(0.6)
            c.drawText(n.toString(), cx + px(n.toDouble()), yText, paint)
            c.drawText(n.toString(), cx - px(n.toDouble()), yText, paint)
        }
        paint.textAlign = Paint.Align.LEFT
        for (n in Ebr7c.upNumbers) c.drawText(n.toString(), cx + px(0.4), cy - px(n.toDouble()) + textPx * 0.35f, paint)
        if (showTree) {
            for (row in 1..10) {
                val half = Ebr7c.rowHalfWidth(row)
                val y = cy + px(row.toDouble()) + textPx * 0.35f
                paint.textAlign = Paint.Align.LEFT
                c.drawText(row.toString(), cx + px(half + 0.25), y, paint)
                paint.textAlign = Paint.Align.RIGHT
                c.drawText(row.toString(), cx - px(half + 0.25), y, paint)
            }
        }
        paint.textAlign = Paint.Align.CENTER
    }
}
