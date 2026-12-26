package com.example.prayer

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.AppPreferences
import com.example.data.PrayerTimeItem
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import java.util.Calendar

object AdzanAlarmHelper {
    const val CHANNEL_ID = "adzan_channel_v1"
    const val EXTRA_PRAYER_ID = "extra_prayer_id"
    const val EXTRA_PRAYER_NAME = "extra_prayer_name"
    const val EXTRA_PRAYER_TIME = "extra_prayer_time"

    private val requestCodeMap = mapOf(
        "imsak" to 4001,
        "subuh" to 4002,
        "dzuhur" to 4003,
        "ashar" to 4004,
        "maghrib" to 4005,
        "isya" to 4006
    )

    fun ensureNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val soundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            val attrs = AudioAttributes.Builder()
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                .build()
            val channel = NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.adzan_channel_name),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = context.getString(R.string.adzan_channel_desc)
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 400, 200, 400)
                setSound(soundUri, attrs)
            }
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.createNotificationChannel(channel)
        }
    }

    fun syncAlarms(
        context: Context,
        schedule: List<PrayerTimeItem>,
        enabledMap: Map<String, Boolean>
    ) {
        ensureNotificationChannel(context)
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val now = Calendar.getInstance()

        schedule.filter { it.reminderCapable }.forEach { item ->
            val requestCode = requestCodeMap[item.id] ?: return@forEach
            val isEnabled = enabledMap[item.id] == true
            val intent = Intent(context, AdzanAlarmReceiver::class.java).apply {
                putExtra(EXTRA_PRAYER_ID, item.id)
                putExtra(EXTRA_PRAYER_NAME, item.name)
                putExtra(EXTRA_PRAYER_TIME, item.formattedTime)
            }
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                requestCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            if (!isEnabled) {
                alarmManager.cancel(pendingIntent)
            } else {
                val triggerCal = (now.clone() as Calendar).apply {
                    set(Calendar.HOUR_OF_DAY, item.hour)
                    set(Calendar.MINUTE, item.minute)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                    if (timeInMillis <= now.timeInMillis + 5_000L) {
                        add(Calendar.DAY_OF_YEAR, 1)
                    }
                }
                scheduleTrigger(alarmManager, triggerCal.timeInMillis, pendingIntent)
            }
        }
    }

    private fun scheduleTrigger(
        alarmManager: AlarmManager,
        triggerAtMillis: Long,
        pendingIntent: PendingIntent
    ) {
        try {
            val canExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                alarmManager.canScheduleExactAlarms()
            } else {
                true
            }
            if (canExact) {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent
                )
            } else {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent
                )
            }
        } catch (_: SecurityException) {
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAtMillis,
                pendingIntent
            )
        }
    }

    fun showAdzanNotification(
        context: Context,
        prayerName: String,
        prayerTime: String,
        isTest: Boolean = false
    ) {
        ensureNotificationChannel(context)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                context,
                android.Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPending = PendingIntent.getActivity(
            context,
            900,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title = when {
            isTest -> "Tes Pengingat Adzan · $prayerName"
            prayerName.equals("Imsak", ignoreCase = true) -> "Waktu Imsak ($prayerTime)"
            else -> "Saatnya Sholat $prayerName ($prayerTime)"
        }
        val body = when {
            isTest -> "Notifikasi pengingat adzan Masjid Al-Falah Pertani aktif dan berfungsi baik."
            prayerName.equals("Imsak", ignoreCase = true) -> "Persiapkan diri menjelang fajar. Semoga puasa hari ini berkah."
            else -> "Hayya 'alash sholah. Mari menuju Masjid Al-Falah Pertani untuk sholat berjamaah."
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(contentPending)
            .build()

        NotificationManagerCompat.from(context).notify(
            if (isTest) 4999 else (prayerName.hashCode() and 0x7FFF),
            notification
        )
    }
}

class AdzanAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val prayerName = intent.getStringExtra(AdzanAlarmHelper.EXTRA_PRAYER_NAME) ?: "Sholat"
        val prayerTime = intent.getStringExtra(AdzanAlarmHelper.EXTRA_PRAYER_TIME) ?: "--:--"
        AdzanAlarmHelper.showAdzanNotification(context, prayerName, prayerTime, isTest = false)

        // Reschedule for the following day
        runBlocking {
            val prefs = AppPreferences(context).prefsFlow.first()
            val schedule = PrayerCalculator.calculateDailySchedule(prefs.latitude, prefs.longitude)
            AdzanAlarmHelper.syncAlarms(context, schedule, prefs.adzanEnabledMap)
        }
    }
}

class AdzanBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            runBlocking {
                val prefs = AppPreferences(context).prefsFlow.first()
                val schedule = PrayerCalculator.calculateDailySchedule(prefs.latitude, prefs.longitude)
                AdzanAlarmHelper.syncAlarms(context, schedule, prefs.adzanEnabledMap)
            }
        }
    }
}
