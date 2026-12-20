package com.example.alerts

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.data.local.WeatherPreferences
import com.example.data.location.LocationTracker
import com.example.data.model.AnalyticsConsent
import com.example.data.model.WeatherAlertSettings
import com.example.data.repository.TelemetryKeys
import com.example.data.repository.WeatherRepository
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

class WeatherBackgroundWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val preferences = WeatherPreferences(applicationContext)
        val dispatcher = WeatherNotificationDispatcher(applicationContext)
        if (!dispatcher.hasNotificationPermission()) {
            return Result.success()
        }

        val userSettings = preferences.getSettings()
        var alertSettings = userSettings.alertSettings
        if (!alertSettings.backgroundCheckEnabled || !alertSettings.anyEnabled) {
            return Result.success()
        }

        val targetLocation = userSettings.manualLocation
            ?: userSettings.lastKnownGpsLocation
            ?: return Result.success()

        val repository = WeatherRepository(
            locationTracker = LocationTracker(applicationContext),
            preferences = preferences
        )

        val snapshot = runCatching {
            repository.fetchWeather(targetLocation)
        }.getOrElse {
            return Result.retry()
        }

        val nowMs = System.currentTimeMillis()
        alertSettings = alertSettings.copy(lastBackgroundCheckEpochMs = nowMs)

        // 1. Evaluate acute hazards (Rain, Snow, Black Ice, Storm)
        val hazard = WeatherHazardEvaluator.evaluate(snapshot, alertSettings)
        if (hazard != null && !WeatherHazardEvaluator.shouldSuppressForQuietHours(hazard, alertSettings)) {
            val eventKey = WeatherHazardEvaluator.buildDedupeKey(hazard, snapshot.location.name)
            if (alertSettings.lastNotifiedKey != eventKey) {
                alertSettings = alertSettings.copy(lastNotifiedKey = eventKey)
                dispatcher.sendHazardNotification(
                    title = hazard.title,
                    body = hazard.message,
                    sound = alertSettings.sound,
                    notificationId = 4001,
                    playCustomSynthSound = false
                )
                if (userSettings.analyticsConsent == AnalyticsConsent.ACCEPTED && !userSettings.isAdminOwner) {
                    runCatching { repository.recordTelemetryHit(TelemetryKeys.ALERTS) }
                }
            }
        }

        // 2. Daily Morning Briefing + Eiskratz frost check (between 06:30 and 09:30 local time)
        if (alertSettings.morningBriefingEnabled) {
            val cal = Calendar.getInstance()
            val minutesOfDay = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
            val todayIso = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(nowMs))
            if (minutesOfDay in (6 * 60 + 30)..(9 * 60 + 30) && alertSettings.lastMorningBriefingDate != todayIso) {
                val (title, body) = WeatherHazardEvaluator.buildMorningBriefing(
                    snapshot = snapshot,
                    useFahrenheit = userSettings.useFahrenheit
                )
                alertSettings = alertSettings.copy(lastMorningBriefingDate = todayIso)
                dispatcher.sendMorningBriefingNotification(
                    title = title,
                    body = body,
                    notificationId = 4002
                )
            }
        }

        preferences.saveAlertSettings(alertSettings)
        return Result.success()
    }
}

object WeatherBackgroundScheduler {
    private const val PERIODIC_WORK_NAME = "wetterblick_bg_weather_alerts"
    private const val IMMEDIATE_WORK_NAME = "wetterblick_bg_weather_now"

    fun syncSchedule(
        context: Context,
        settings: WeatherAlertSettings,
        hasNotificationPermission: Boolean
    ) {
        val workManager = WorkManager.getInstance(context)
        if (!settings.backgroundCheckEnabled || !settings.anyEnabled || !hasNotificationPermission) {
            workManager.cancelUniqueWork(PERIODIC_WORK_NAME)
            return
        }

        val intervalMin = settings.checkIntervalMinutes.coerceIn(15, 60).toLong()
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        val request = PeriodicWorkRequestBuilder<WeatherBackgroundWorker>(
            intervalMin,
            TimeUnit.MINUTES
        )
            .setConstraints(constraints)
            .build()

        workManager.enqueueUniquePeriodicWork(
            PERIODIC_WORK_NAME,
            ExistingPeriodicWorkPolicy.UPDATE,
            request
        )
    }

    fun runImmediateCheck(context: Context) {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()
        val request = OneTimeWorkRequestBuilder<WeatherBackgroundWorker>()
            .setConstraints(constraints)
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(
            IMMEDIATE_WORK_NAME,
            ExistingWorkPolicy.REPLACE,
            request
        )
    }
}
