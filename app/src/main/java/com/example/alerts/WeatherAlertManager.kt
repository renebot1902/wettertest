package com.example.alerts

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.model.HazardType
import com.example.data.model.UpcomingHazard
import com.example.data.model.WeatherAlertSettings
import com.example.data.model.WeatherAlertSound
import com.example.data.model.WeatherSnapshot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

object AlertSoundSynthesizer {
    private const val SAMPLE_RATE = 24000

    private data class NoteSpec(
        val freqHz: Double,
        val endFreqHz: Double = freqHz,
        val startSec: Double,
        val durationSec: Double,
        val gain: Double,
        val harmonic: Double = 0.22
    )

    suspend fun play(sound: WeatherAlertSound) = withContext(Dispatchers.Default) {
        val notes = when (sound) {
            WeatherAlertSound.CRYSTAL_RAIN -> listOf(
                NoteSpec(783.99, 1046.5, 0.00, 0.24, 0.42, 0.20),
                NoteSpec(987.77, 1318.5, 0.11, 0.26, 0.38, 0.20),
                NoteSpec(1174.66, 1567.98, 0.22, 0.32, 0.36, 0.24),
                NoteSpec(1567.98, 1760.0, 0.35, 0.46, 0.30, 0.28)
            )
            WeatherAlertSound.ALPINE_SONAR -> listOf(
                NoteSpec(880.0, 932.0, 0.00, 0.40, 0.45, 0.12),
                NoteSpec(1318.5, 1318.5, 0.24, 0.48, 0.34, 0.16),
                NoteSpec(880.0, 840.0, 0.50, 0.52, 0.28, 0.14)
            )
            WeatherAlertSound.FROST_CHIMES -> listOf(
                NoteSpec(1567.98, 1567.98, 0.00, 0.45, 0.36, 0.30),
                NoteSpec(2093.0, 2093.0, 0.12, 0.48, 0.32, 0.30),
                NoteSpec(2637.02, 2637.02, 0.25, 0.54, 0.28, 0.28),
                NoteSpec(3135.96, 3135.96, 0.38, 0.58, 0.22, 0.24)
            )
            WeatherAlertSound.SKY_PULSE -> listOf(
                NoteSpec(329.63, 349.23, 0.00, 0.24, 0.38, 0.42),
                NoteSpec(440.0, 440.0, 0.18, 0.28, 0.44, 0.35),
                NoteSpec(659.25, 622.25, 0.35, 0.52, 0.46, 0.32),
                NoteSpec(220.0, 220.0, 0.35, 0.50, 0.30, 0.25)
            )
            WeatherAlertSound.GENTLE_BREEZE -> listOf(
                NoteSpec(523.25, 523.25, 0.00, 0.46, 0.38, 0.14),
                NoteSpec(659.25, 659.25, 0.18, 0.54, 0.34, 0.14),
                NoteSpec(783.99, 783.99, 0.36, 0.62, 0.28, 0.12)
            )
        }

        val totalSec = (notes.maxOfOrNull { it.startSec + it.durationSec } ?: 1.0) + 0.08
        val sampleCount = (totalSec * SAMPLE_RATE).toInt().coerceAtLeast(1024)
        val buffer = ShortArray(sampleCount)

        for (i in 0 until sampleCount) {
            val t = i.toDouble() / SAMPLE_RATE
            var mixed = 0.0
            for (note in notes) {
                val localT = t - note.startSec
                if (localT >= 0.0 && localT <= note.durationSec) {
                    val frac = localT / note.durationSec
                    val freq = note.freqHz + (note.endFreqHz - note.freqHz) * frac
                    val attack = min(1.0, localT / 0.015)
                    val decay = exp(-4.8 * frac)
                    val env = attack * decay * note.gain
                    val phase = 2.0 * PI * freq * localT
                    val sample = sin(phase) + note.harmonic * sin(phase * 2.0)
                    mixed += sample * env
                }
            }
            val clamped = mixed.coerceIn(-0.92, 0.92)
            buffer[i] = (clamped * Short.MAX_VALUE).roundToInt().toShort()
        }

        runCatching {
            val minBuf = AudioTrack.getMinBufferSize(
                SAMPLE_RATE,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            )
            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_NOTIFICATION_EVENT)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(SAMPLE_RATE)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setTransferMode(AudioTrack.MODE_STATIC)
                .setBufferSizeInBytes(max(minBuf, buffer.size * 2))
                .build()

            track.write(buffer, 0, buffer.size)
            track.play()
            Thread.sleep((totalSec * 1000).toLong() + 80L)
            track.stop()
            track.release()
        }
    }
}

object WeatherHazardEvaluator {

    fun formatEta(minutes: Int): String {
        val rounded = max(15, ((minutes + 7) / 15) * 15)
        if (rounded < 60) return "in ca. $rounded Min."
        val h = rounded / 60
        val rem = rounded % 60
        return if (rem > 0) "in ca. $h Std. $rem Min." else "in ca. $h Std."
    }

    fun evaluate(snapshot: WeatherSnapshot, settings: WeatherAlertSettings): UpcomingHazard? {
        if (!settings.anyEnabled) return null
        val leadMin = settings.leadMinutes.coerceIn(30, 360)
        val threshold = settings.thresholdPercent.coerceIn(15, 90)

        // 1. GeoSphere Austria 1x1 km 15-minute INCA Nowcast (ultra-high precision for Austria)
        if (snapshot.isGeoSphereActive && snapshot.geoSphereSteps.isNotEmpty()) {
            for (step in snapshot.geoSphereSteps) {
                if (step.minutesAhead < 10 || step.minutesAhead > leadMin) continue
                if (step.precipMm >= 0.12) {
                    val tempStr = String.format(Locale.GERMAN, "%.1f°C", step.tempC)
                    val mmStr = String.format(Locale.GERMAN, "%.1f mm", step.precipMm)
                    if (settings.blackIceEnabled && step.tempC in -4.5..1.2) {
                        return UpcomingHazard(
                            type = HazardType.BLACK_ICE,
                            title = "Glatteis- & Frostwarnung (GeoSphere 1×1 km)",
                            message = "Niederschlag bei $tempStr ${formatEta(step.minutesAhead)} erwartet – Rutschgefahr!",
                            etaMinutes = step.minutesAhead
                        )
                    }
                    if (settings.snowEnabled && step.tempC <= 1.0) {
                        return UpcomingHazard(
                            type = HazardType.SNOW,
                            title = "Schnee-Vorwarnung (GeoSphere 1×1 km)",
                            message = "Schneefall ($mmStr) ${formatEta(step.minutesAhead)} an deinem Standort.",
                            etaMinutes = step.minutesAhead
                        )
                    }
                    if (settings.rainEnabled && step.tempC > 1.0) {
                        return UpcomingHazard(
                            type = HazardType.RAIN,
                            title = "Regen-Vorwarnung (GeoSphere 1×1 km)",
                            message = "Regen zieht ${formatEta(step.minutesAhead)} auf ($mmStr / 15 Min.).",
                            etaMinutes = step.minutesAhead
                        )
                    }
                }
            }
        }

        // 2. Open-Meteo hourly forecast across full lead window (up to 6 hours)
        val maxHours = max(1, (leadMin + 59) / 60)
        for (i in 1..min(maxHours, snapshot.hourlyForecast.lastIndex)) {
            val pt = snapshot.hourlyForecast[i]
            val eta = i * 60
            val code = pt.weatherCode
            val isFreezing = code in listOf(56, 57, 66, 67)
            val isSnow = code in listOf(71, 73, 75, 77, 85, 86)
            val isRain = code in 51..65 || code in 80..82
            val isStorm = code in listOf(95, 96, 99)

            if (settings.blackIceEnabled && (isFreezing || (pt.precipitationChance >= threshold && pt.temperatureC <= 1.5))) {
                return UpcomingHazard(
                    type = HazardType.BLACK_ICE,
                    title = "Glatteis-Vorwarnung",
                    message = "Gefrierende Nässe bei ${pt.temperatureC.roundToInt()}°C ${formatEta(eta)} (${pt.hourLabel} Uhr) möglich.",
                    etaMinutes = eta
                )
            }
            if (settings.snowEnabled && (isSnow || (pt.precipitationChance >= threshold && pt.temperatureC <= 0.8))) {
                return UpcomingHazard(
                    type = HazardType.SNOW,
                    title = "Schnee-Vorwarnung",
                    message = "Schneefall (${pt.precipitationChance}% Risiko) ${formatEta(eta)} ab ${pt.hourLabel} Uhr erwartet.",
                    etaMinutes = eta
                )
            }
            if (settings.rainEnabled && !isSnow && !isFreezing && (pt.precipitationChance >= threshold || (isRain && pt.precipitationChance >= 25))) {
                return UpcomingHazard(
                    type = HazardType.RAIN,
                    title = "Regen-Vorwarnung",
                    message = "Regen (${pt.precipitationChance}% Risiko) ${formatEta(eta)} ab ${pt.hourLabel} Uhr im Anmarsch.",
                    etaMinutes = eta
                )
            }
            if (settings.stormEnabled && (isStorm || (snapshot.windGustsKmh >= 55 && i == 1))) {
                val detail = if (isStorm) {
                    "Gewitter ${formatEta(eta)} an deinem Standort."
                } else {
                    "Starke Windböen (${snapshot.windGustsKmh} km/h) an deinem Standort."
                }
                return UpcomingHazard(
                    type = HazardType.STORM,
                    title = "Sturm- & Gewitterwarnung",
                    message = detail,
                    etaMinutes = eta
                )
            }
        }

        return null
    }

    fun isQuietHoursNow(calendar: java.util.Calendar = java.util.Calendar.getInstance()): Boolean {
        val hour = calendar.get(java.util.Calendar.HOUR_OF_DAY)
        return hour >= 22 || hour < 7
    }

    fun shouldSuppressForQuietHours(hazard: UpcomingHazard, settings: WeatherAlertSettings): Boolean {
        if (!settings.quietHoursEnabled) return false
        if (!isQuietHoursNow()) return false
        return hazard.type != HazardType.STORM && hazard.type != HazardType.BLACK_ICE
    }

    fun buildDedupeKey(hazard: UpcomingHazard, locationName: String): String {
        val cal = java.util.Calendar.getInstance()
        val bucket = cal.get(java.util.Calendar.HOUR_OF_DAY) / 3
        val dayKey = String.format(
            Locale.US,
            "%04d%02d%02d_%d",
            cal.get(java.util.Calendar.YEAR),
            cal.get(java.util.Calendar.MONTH) + 1,
            cal.get(java.util.Calendar.DAY_OF_MONTH),
            bucket
        )
        return "${hazard.type.name}_${locationName}_$dayKey"
    }

    fun buildMorningBriefing(
        snapshot: WeatherSnapshot,
        useFahrenheit: Boolean
    ): Pair<String, String> {
        fun fmt(c: Double): String {
            val v = if (useFahrenheit) (c * 9.0 / 5.0) + 32.0 else c
            return "${v.roundToInt()}°"
        }

        val today = snapshot.dailyForecast.firstOrNull()
        val high = fmt(today?.maxTempC ?: snapshot.todayHighC)
        val low = fmt(today?.minTempC ?: snapshot.todayLowC)
        val rainMax = today?.precipitationChance ?: snapshot.currentRainChance
        val minMorningC = snapshot.hourlyForecast.take(6).minOfOrNull { it.temperatureC }
            ?: snapshot.currentTempC
        val minDewSpread = snapshot.hourlyForecast.take(6).minOfOrNull { it.temperatureC - it.dewPointC }
            ?: 4.0
        val frostRisk = minMorningC <= 1.5 && (minDewSpread <= 2.5 || snapshot.humidityPercent >= 78)

        val title = if (frostRisk) {
            "Guten Morgen · Eiskratz-Warnung (${snapshot.location.name})"
        } else {
            "Morgen-Wetter für ${snapshot.location.name}"
        }
        val frostPart = if (frostRisk) " ❄️ Autoscheiben können vereist sein (5 Min. früher raus)." else ""
        val rainPart = if (rainMax >= 35) " Regenrisiko $rainMax%." else " Meist trocken."
        val body = "Jetzt ${fmt(snapshot.currentTempC)} (${snapshot.conditionLabel}), heute $low bis $high.$rainPart$frostPart"
        return title to body
    }
}

class WeatherNotificationDispatcher(private val context: Context) {

    companion object {
        private const val CHANNEL_ID = "wetterblick_hazards_v1"
        private const val CHANNEL_NAME = "WetterBlick Vorwarnungen"
        private const val BRIEFING_CHANNEL_ID = "wetterblick_briefing_v1"
        private const val BRIEFING_CHANNEL_NAME = "WetterBlick Morgen-Update"
    }

    fun hasNotificationPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    private fun ensureChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                ?: return
            if (manager.getNotificationChannel(CHANNEL_ID) == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    CHANNEL_NAME,
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Akustische Vorwarnungen vor Regen, Schnee, Glatteis und Sturm"
                    enableVibration(true)
                    vibrationPattern = longArrayOf(0, 220, 110, 220, 110, 320)
                }
                manager.createNotificationChannel(channel)
            }
            if (manager.getNotificationChannel(BRIEFING_CHANNEL_ID) == null) {
                val briefing = NotificationChannel(
                    BRIEFING_CHANNEL_ID,
                    BRIEFING_CHANNEL_NAME,
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    description = "Tägliches Morgen-Wetter & Auto-Eiskratz-Hinweis"
                }
                manager.createNotificationChannel(briefing)
            }
        }
    }

    suspend fun sendHazardNotification(
        title: String,
        body: String,
        sound: WeatherAlertSound,
        notificationId: Int = 4001,
        playCustomSynthSound: Boolean = true
    ) {
        ensureChannels()
        if (hasNotificationPermission()) {
            val openIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val pendingIntent = PendingIntent.getActivity(
                context,
                notificationId,
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val notification = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(NotificationCompat.BigTextStyle().bigText(body))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .setContentIntent(pendingIntent)
                .setVibrate(longArrayOf(0, 220, 110, 220, 110, 320))
                .build()

            runCatching {
                NotificationManagerCompat.from(context).notify(notificationId, notification)
            }
        }
        if (playCustomSynthSound) {
            AlertSoundSynthesizer.play(sound)
        }
    }

    fun sendMorningBriefingNotification(
        title: String,
        body: String,
        notificationId: Int = 4002
    ) {
        ensureChannels()
        if (!hasNotificationPermission()) return
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, BRIEFING_CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(notificationId, notification)
        }
    }
}
