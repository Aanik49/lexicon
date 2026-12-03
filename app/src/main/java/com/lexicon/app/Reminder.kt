package com.lexicon.app

import android.Manifest
import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import com.lexicon.app.data.Prefs
import com.lexicon.app.data.Repo
import kotlinx.coroutines.runBlocking
import java.util.Calendar

/** Daily Word of the Day notification at 9:00. Inexact alarm: no exact-alarm permission needed. */
object Reminder {
    private const val CHANNEL = "wotd"
    private const val HOUR = 9

    fun schedule(ctx: Context) {
        val at = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, HOUR); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= System.currentTimeMillis()) add(Calendar.DAY_OF_YEAR, 1)
        }.timeInMillis
        ctx.getSystemService(AlarmManager::class.java).setAndAllowWhileIdle(AlarmManager.RTC, at, alarmIntent(ctx))
    }

    fun cancel(ctx: Context) = ctx.getSystemService(AlarmManager::class.java).cancel(alarmIntent(ctx))

    private fun alarmIntent(ctx: Context) = PendingIntent.getBroadcast(
        ctx, 1, Intent(ctx, ReminderReceiver::class.java), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)

    fun show(ctx: Context) {
        if (Build.VERSION.SDK_INT >= 33 &&
            ctx.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return
        val repo = Repo(ctx)
        val e = runBlocking { repo.wordOfDay(repo.allEntries()) } ?: return
        val subject = repo.subjects.firstOrNull { it.id == e.subjectId }?.name.orEmpty()
        val nm = ctx.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel(CHANNEL, "Word of the Day", NotificationManager.IMPORTANCE_DEFAULT))
        val open = PendingIntent.getActivity(ctx, 2, Intent(ctx, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        nm.notify(1, Notification.Builder(ctx, CHANNEL)
            .setSmallIcon(R.drawable.ic_notif)
            .setContentTitle("Word of the Day · ${e.term}")
            .setContentText(e.meaning)
            .setSubText(subject)
            .setStyle(Notification.BigTextStyle().bigText(e.meaning))
            .setContentIntent(open).setAutoCancel(true).build())
    }
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        if (!Prefs(ctx).notify) return
        Reminder.schedule(ctx) // chain the next day; also restores the alarm after reboot
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) return
        val pending = goAsync()
        Thread { try { Reminder.show(ctx.applicationContext) } finally { pending.finish() } }.start()
    }
}
