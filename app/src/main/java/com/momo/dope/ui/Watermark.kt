package com.momo.dope.ui

import android.graphics.Paint
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.core.content.res.ResourcesCompat
import com.momo.dope.R

/** Faint tilted text tiled across the base background. Cards are opaque, so it only shows in the gaps. */
fun Modifier.watermark(text: String): Modifier = composed {
    val ctx = LocalContext.current
    val dp = LocalDensity.current.density
    val paint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = ResourcesCompat.getFont(ctx, R.font.barlow_condensed_semibold)
            textSize = 15f * dp
            letterSpacing = 0.12f
        }
    }
    drawBehind {
        paint.color = palette.watermark.toArgb()   // barely there
        val w = paint.measureText(text)
        val stepX = w + 48f * dp
        val stepY = 56f * dp
        val c = drawContext.canvas.nativeCanvas
        c.save()
        c.rotate(-18f, size.width / 2f, size.height / 2f)
        var row = 0
        var y = -size.height * 0.4f
        while (y < size.height * 1.4f) {
            var x = -size.width * 0.4f + (if (row % 2 == 0) 0f else stepX / 2f)
            while (x < size.width * 1.4f) { c.drawText(text, x, y, paint); x += stepX }
            y += stepY; row++
        }
        c.restore()
    }
}
