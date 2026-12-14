package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import com.example.data.model.WeatherAtmosphere
import com.example.data.model.WeatherSnapshot
import com.example.data.model.formatTemperature
import java.io.File
import java.io.FileOutputStream

object WeatherShareCardGenerator {

    fun shareWeatherQuoteCard(
        context: Context,
        snapshot: WeatherSnapshot,
        quote: ActiveHeroQuote,
        useFahrenheit: Boolean
    ) {
        val bitmap = renderCardBitmap(snapshot, quote, useFahrenheit)
        val outDir = File(context.cacheDir, "shared_cards").apply { mkdirs() }
        val file = File(outDir, "wetterblick_spruch.png")
        FileOutputStream(file).use { stream ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 95, stream)
        }
        bitmap.recycle()

        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val tempStr = formatTemperature(snapshot.currentTempC, useFahrenheit)
        val caption = "${snapshot.location.name} ($tempStr · ${snapshot.conditionLabel}): „${quote.quoteText}“ — WetterBlick"
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, caption)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(intent, "Wetter-Spruch teilen").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }

    private fun renderCardBitmap(
        snapshot: WeatherSnapshot,
        quote: ActiveHeroQuote,
        useFahrenheit: Boolean
    ): Bitmap {
        val w = 1080
        val h = 1350
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        val (topCol, midCol, botCol, accentCol) = when (snapshot.atmosphere) {
            WeatherAtmosphere.SUNNY -> listOf(0xFF0A244D.toInt(), 0xFF15497F.toInt(), 0xFF0A172B.toInt(), 0xFFFFB547.toInt())
            WeatherAtmosphere.RAIN_STORM -> listOf(0xFF07111F.toInt(), 0xFF10243E.toInt(), 0xFF060C18.toInt(), 0xFF38BDF8.toInt())
            WeatherAtmosphere.SNOW -> listOf(0xFF0C1A32.toInt(), 0xFF1B3358.toInt(), 0xFF081020.toInt(), 0xFF7DD3FC.toInt())
            WeatherAtmosphere.CLEAR_NIGHT -> listOf(0xFF050B18.toInt(), 0xFF111E3A.toInt(), 0xFF040812.toInt(), 0xFFA78BFA.toInt())
            else -> listOf(0xFF0A1629.toInt(), 0xFF162C4A.toInt(), 0xFF08101E.toInt(), 0xFF34D399.toInt())
        }

        // Rich atmospheric gradient background
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, w.toFloat(), h.toFloat(),
                intArrayOf(topCol, midCol, botCol),
                floatArrayOf(0f, 0.52f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), bgPaint)

        // Atmospheric radial glow orb
        val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                w * 0.78f, h * 0.22f, 440f,
                intArrayOf((accentCol and 0x00FFFFFF) or 0x55000000, Color.TRANSPARENT),
                null,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawCircle(w * 0.78f, h * 0.22f, 440f, glowPaint)

        // Outer glass frame
        val frameRect = RectF(56f, 56f, w - 56f, h - 56f)
        val frameFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x22050D1C }
        val frameBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 3f
            color = 0x45FFFFFF
        }
        canvas.drawRoundRect(frameRect, 54f, 54f, frameFill)
        canvas.drawRoundRect(frameRect, 54f, 54f, frameBorder)

        // Top brand + location pills
        val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0x99061022.toInt()
        }
        val pillRect = RectF(104f, 108f, w - 104f, 188f)
        canvas.drawRoundRect(pillRect, 40f, 40f, badgePaint)
        canvas.drawRoundRect(pillRect, 40f, 40f, frameBorder)

        val locPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 36f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText(snapshot.location.name.take(28), 140f, 160f, locPaint)

        val condPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentCol
            textSize = 32f
            textAlign = Paint.Align.RIGHT
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText(snapshot.conditionLabel, w - 140f, 159f, condPaint)

        // Frosted Quote Box prominently above temperature
        val quoteBox = RectF(104f, 240f, w - 104f, 750f)
        val qFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xB8060F22.toInt() }
        val qBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 3.5f
            color = (accentCol and 0x00FFFFFF) or 0x88000000.toInt()
        }
        canvas.drawRoundRect(quoteBox, 44f, 44f, qFill)
        canvas.drawRoundRect(quoteBox, 44f, 44f, qBorder)

        val catPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentCol
            textSize = 32f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText("${quote.emoji}  ${quote.badgeTitle}", 146f, 308f, catPaint)

        val quoteTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 46f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val quoted = "„${quote.quoteText}“"
        val layout = StaticLayout.Builder
            .obtain(quoted, 0, quoted.length, quoteTextPaint, w - 292)
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setLineSpacing(12f, 1.0f)
            .setMaxLines(7)
            .build()
        canvas.save()
        canvas.translate(146f, 354f)
        layout.draw(canvas)
        canvas.restore()

        // Giant Temperature + High/Low
        val tempPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 220f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText(formatTemperature(snapshot.currentTempC, useFahrenheit), 104f, 1000f, tempPaint)

        val hiLoPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 44f
            textAlign = Paint.Align.RIGHT
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val hiLoStr = "H ${formatTemperature(snapshot.todayHighC, useFahrenheit)} · T ${formatTemperature(snapshot.todayLowC, useFahrenheit)}"
        canvas.drawText(hiLoStr, w - 104f, 920f, hiLoPaint)

        val feelsPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFB8CCE6.toInt()
            textSize = 36f
            textAlign = Paint.Align.RIGHT
        }
        canvas.drawText("Gefühlt ${formatTemperature(snapshot.feelsLikeC, useFahrenheit)}", w - 104f, 976f, feelsPaint)

        // Summary strip
        val trendPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFD4E4F7.toInt()
            textSize = 34f
        }
        canvas.drawText(quote.summaryText, 104f, 1085f, trendPaint)

        // Footer watermark
        val footPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF7DD3FC.toInt()
            textSize = 32f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText("WetterBlick · Privat für Freunde", 104f, h - 110f, footPaint)

        val datePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF9EB6D4.toInt()
            textSize = 30f
            textAlign = Paint.Align.RIGHT
        }
        canvas.drawText("Regen ${snapshot.currentRainChance}% · Wind ${snapshot.windSpeedKmh} km/h", w - 104f, h - 110f, datePaint)

        return bmp
    }
}
