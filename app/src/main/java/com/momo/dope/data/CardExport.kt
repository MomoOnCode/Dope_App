package com.momo.dope.data

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import androidx.print.PrintHelper
import com.momo.dope.R
import com.momo.dope.ballistics.TrajPoint
import com.momo.dope.clockStr
import com.momo.dope.elevStr
import com.momo.dope.fmt0
import com.momo.dope.fmt1
import com.momo.dope.fmt2
import com.momo.dope.model.Conditions
import com.momo.dope.model.Profile
import com.momo.dope.model.Settings
import com.momo.dope.windHoldStr
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

/** One printable row of the card. */
data class CardRow(val yd: Double, val dialElev: Double, val elev: Double, val drift: Double, val wind10: Double?, val p: TrajPoint)

/** Inches at the target that [mil] milliradians cover at [yd] yards. */
fun milToInches(mil: Double, yd: Double): Double = mil * yd * 0.036
private fun inchStr(v: Double): String = if (abs(v) >= 99.95) fmt0(v) else fmt1(v)

// Card cell text, in MRAD or in inches at the target.
/** MRAD: the turret dial. Inches: how far the bullet lands below the point of aim (negative = above). */
fun cardElevStr(dialElevMil: Double, elevMil: Double, yd: Double, inches: Boolean): String =
    if (inches) inchStr(milToInches(elevMil, yd)) else elevStr(dialElevMil)
/** L/R is the hold direction in both units. */
fun cardWindStr(driftMil: Double, yd: Double, inches: Boolean): String =
    if (inches) (if (driftMil > 0) "L" else "R") + inchStr(abs(milToInches(driftMil, yd))) else windHoldStr(driftMil)
fun cardW10Str(w10Mil: Double?, yd: Double, inches: Boolean): String =
    if (w10Mil == null) "" else if (inches) inchStr(abs(milToInches(w10Mil, yd))) else fmt1(abs(w10Mil))

/** Renders the dope card to a paper-style PNG and hands it to Android share / print. */
object CardExport {
    private const val W = 1400

    fun render(ctx: Context, prof: Profile, c: Conditions, st: Settings, rows: List<CardRow>): Bitmap {
        val cond = ResourcesCompat.getFont(ctx, R.font.barlow_condensed_semibold) ?: Typeface.DEFAULT_BOLD
        val text = ResourcesCompat.getFont(ctx, R.font.barlow_regular) ?: Typeface.DEFAULT
        val textBold = ResourcesCompat.getFont(ctx, R.font.barlow_semibold) ?: Typeface.DEFAULT_BOLD
        val orange = Color.rgb(230, 100, 10)
        val blue = Color.rgb(20, 120, 180)
        val grey = Color.rgb(110, 120, 130)
        val ink = Color.rgb(20, 24, 28)

        val rowH = 54
        val headerH = 290
        val h = headerH + 56 + rows.size * rowH + 70
        val bmp = Bitmap.createBitmap(W, h, Bitmap.Config.ARGB_8888)
        val cv = Canvas(bmp)
        cv.drawColor(Color.WHITE)

        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        fun txt(s: String, x: Float, y: Float, size: Float, tf: Typeface, color: Int, align: Paint.Align = Paint.Align.LEFT) {
            p.typeface = tf; p.textSize = size; p.color = color; p.textAlign = align; p.style = Paint.Style.FILL
            cv.drawText(s, x, y, p)
        }

        // header
        txt("DOPE", 60f, 90f, 64f, cond, orange)
        txt(prof.name.uppercase(), 215f, 90f, 44f, cond, ink)
        txt(SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date()), W - 60f, 90f, 28f, text, grey, Paint.Align.RIGHT)
        val a = c.atmo.toAtmosphere()
        val line1 = "${prof.rifle} · ${prof.bullet}"
        val line2 = "MV ${fmt0(prof.effectiveMv)} fps${if (prof.truedMvFps != null) " (trued)" else ""} · ${prof.dragModel} ${fmt2(prof.bc * prof.bcFactor)}${if (prof.bcFactor != 1.0) " (trued)" else ""} · " +
            "zero ${fmt0(prof.zeroYd)} yd · twist 1:${com.momo.dope.fmtG(prof.twistIn)} · sight ${fmt2(prof.sightHeightIn)}\"" +
            (if (prof.zeroOffsetMil != 0.0) " · zero offset ${fmt2(prof.zeroOffsetMil)}" else "") + (if (prof.scopeTrackingFactor != 1.0) " · tracking ${fmt2(prof.scopeTrackingFactor)}" else "")
        val line3 = "${fmt0(c.atmo.tempF)}°F · ${fmt2(c.atmo.pressureInHg)} inHg · ${fmt0(c.atmo.humidityPct)}% RH · ${fmt0(c.atmo.altitudeFt)} ft · DA ${fmt0(a.densityAltitudeFt)} ft" +
            (if (c.inclineDeg != 0.0) " · incline ${fmt0(c.inclineDeg)}°" else "") + (if (c.useCoriolis) " · Coriolis on" else "")
        val line4 = "WIND column: ${fmt0(c.windMph)} mph from ${clockStr(c.windClock)} (incl. spin drift) · W/10: full-value 10 mph, per 10 mph · " +
            (if (st.cardInches) "DROP is inches below the point of aim" else "ELEV is the turret dial") + " · L/R = hold direction"
        txt(line1, 60f, 140f, 28f, text, ink)
        txt(line2, 60f, 180f, 28f, text, ink)
        txt(line3, 60f, 220f, 28f, text, ink)
        txt(line4, 60f, 258f, 24f, text, grey)
        p.color = ink; p.strokeWidth = 3f; cv.drawLine(60f, headerH - 6f, W - 60f, headerH - 6f, p)

        // table
        val inches = st.cardInches
        val cols = listOf("YD" to 0.9f, (if (inches) "DROP IN" else "ELEV") to 1.1f, (if (inches) "WIND IN" else "WIND") to 1.0f, (if (inches) "W/10 IN" else "W/10") to 0.9f, "FPS" to 0.9f, "MACH" to 0.8f, "TOF" to 0.8f, "ENERGY" to 1.0f)
        val total = cols.sumOf { it.second.toDouble() }.toFloat()
        val tableW = W - 120f
        var x = 60f
        val colX = ArrayList<Pair<Float, Float>>()
        for ((_, wgt) in cols) { val cw = tableW * wgt / total; colX.add(x to cw); x += cw }
        val hy = headerH + 36f
        cols.forEachIndexed { i, (name, _) ->
            val (cx, cw) = colX[i]
            txt(name, cx + cw / 2, hy, 26f, textBold, if (i == 1) orange else if (i == 2) blue else grey, Paint.Align.CENTER)
        }
        var y = headerH + 56f
        rows.forEachIndexed { idx, r ->
            val whole = r.yd % 100.0 == 0.0
            if (whole) { p.color = Color.rgb(242, 244, 246); p.style = Paint.Style.FILL; cv.drawRect(60f, y, W - 60f, y + rowH, p) }
            val by = y + rowH * 0.72f
            val vals = listOf(
                fmt0(r.yd), cardElevStr(r.dialElev, r.elev, r.yd, inches), cardWindStr(r.drift, r.yd, inches), cardW10Str(r.wind10, r.yd, inches),
                fmt0(r.p.fps), fmt2(r.p.mach), fmt2(r.p.timeS), fmt0(r.p.energyFtLb),
            )
            vals.forEachIndexed { i, v ->
                val (cx, cw) = colX[i]
                val color = when (i) { 1 -> orange; 2 -> blue; 5 -> if (r.p.mach < 1.2) Color.RED else ink; else -> ink }
                txt(v, cx + cw / 2, by, if (i <= 2) 40f else 34f, cond, color, Paint.Align.CENTER)
            }
            p.color = Color.rgb(220, 224, 228); p.strokeWidth = 1f; cv.drawLine(60f, y + rowH, W - 60f, y + rowH, p)
            y += rowH
        }
        txt(if (inches) "Generated by Dope · INCHES" else "Generated by Dope · MRAD", 60f, y + 44f, 22f, text, grey)
        return bmp
    }

    /** Plain-text version for notes apps. */
    fun text(prof: Profile, c: Conditions, rows: List<CardRow>, inches: Boolean = false): String = buildString {
        appendLine("${prof.name} · MV ${fmt0(prof.effectiveMv)} · ${prof.dragModel} ${fmt2(prof.bc * prof.bcFactor)} · zero ${fmt0(prof.zeroYd)}")
        appendLine("${fmt0(c.atmo.tempF)}F ${fmt2(c.atmo.pressureInHg)}inHg DA ${fmt0(c.atmo.toAtmosphere().densityAltitudeFt)}ft · wind ${fmt0(c.windMph)} from ${clockStr(c.windClock)}")
        appendLine(String.format(Locale.US, "%5s %6s %6s %5s %5s %5s", "yd", if (inches) "drop" else "elev", "wind", "w/10", "fps", "mach"))
        appendLine(if (inches) "drop / wind / w/10 in inches" else "elev / wind / w/10 in MRAD")
        for (r in rows) appendLine(String.format(Locale.US, "%5.0f %6s %6s %5s %5.0f %5.2f", r.yd, cardElevStr(r.dialElev, r.elev, r.yd, inches), cardWindStr(r.drift, r.yd, inches), cardW10Str(r.wind10, r.yd, inches), r.p.fps, r.p.mach))
    }

    private fun saveToCache(ctx: Context, bmp: Bitmap): File {
        val dir = File(ctx.cacheDir, "cards").apply { mkdirs() }
        val f = File(dir, "dope-card.png")
        f.outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        return f
    }

    /** Saves the card to Pictures/Dope on the phone (shows up in Gallery). Returns the path shown to the user, or null on failure. */
    fun saveToPictures(ctx: Context, bmp: Bitmap, profileName: String): String? {
        val safe = profileName.replace(Regex("[^A-Za-z0-9]+"), "-").trim('-').ifEmpty { "card" }
        val name = "dope-$safe-${SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(Date())}.png"
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, name)
            put(MediaStore.Images.Media.MIME_TYPE, "image/png")
            put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/Dope")
            put(MediaStore.Images.Media.IS_PENDING, 1)
        }
        val res = ctx.contentResolver
        val uri = res.insert(MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY), values) ?: return null
        return try {
            (res.openOutputStream(uri) ?: error("no stream")).use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
            values.clear(); values.put(MediaStore.Images.Media.IS_PENDING, 0)
            res.update(uri, values, null, null)
            "Pictures/Dope/$name"
        } catch (e: Exception) {
            runCatching { res.delete(uri, null, null) }
            null
        }
    }

    fun share(ctx: Context, bmp: Bitmap, title: String) {
        val uri = FileProvider.getUriForFile(ctx, "${ctx.packageName}.fileprovider", saveToCache(ctx, bmp))
        val i = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, title)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        ctx.startActivity(Intent.createChooser(i, "Share dope card").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    fun shareText(ctx: Context, body: String, title: String) {
        val i = Intent(Intent.ACTION_SEND).apply { type = "text/plain"; putExtra(Intent.EXTRA_TEXT, body); putExtra(Intent.EXTRA_SUBJECT, title) }
        ctx.startActivity(Intent.createChooser(i, "Share dope card as text").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    fun print(ctx: Context, bmp: Bitmap, title: String) {
        PrintHelper(ctx).apply {
            scaleMode = PrintHelper.SCALE_MODE_FIT
            colorMode = PrintHelper.COLOR_MODE_COLOR
            orientation = PrintHelper.ORIENTATION_PORTRAIT
        }.printBitmap(title, bmp)
    }
}
