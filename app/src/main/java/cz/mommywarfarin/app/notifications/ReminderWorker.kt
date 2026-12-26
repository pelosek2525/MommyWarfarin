package cz.mommywarfarin.app.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import cz.mommywarfarin.app.MainActivity
import cz.mommywarfarin.app.R
import cz.mommywarfarin.app.data.local.AppDatabase
import cz.mommywarfarin.app.data.local.UserPreferences
import cz.mommywarfarin.app.domain.StabilityCalculator
import java.time.LocalDate

class ReminderWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val prefs = UserPreferences(applicationContext)
        val settings = prefs.getSettings()
        if (!settings.remindersEnabled) {
            return Result.success()
        }

        ensureNotificationChannels(applicationContext)

        val today = LocalDate.now()
        val todayEpoch = today.toEpochDay()
        val db = AppDatabase.getInstance(applicationContext)

        // 1. Check if today's Warfarin was taken
        val warfarinLog = db.warfarinDao().getForDay(todayEpoch)
        if (warfarinLog == null || !warfarinLog.taken) {
            val dose = settings.doseForDate(today)
            val tabletGuide = StabilityCalculator.formatTabletHelper(dose, settings.tabletStrengthMg)
            postNotification(
                context = applicationContext,
                channelId = CHANNEL_WARFARIN,
                notificationId = ID_WARFARIN,
                title = "Čas na Warfarin (${StabilityCalculator.formatMg(dose)})",
                text = "Nezapomeňte si prosím vzít dnešní dávku: $tabletGuide. Po užití ji potvrďte v aplikaci."
            )
        }

        // 2. Check upcoming INR blood draw (tomorrow or today)
        val nextInr = settings.nextInrEpochDay
        if (nextInr != null) {
            val daysUntil = nextInr - todayEpoch
            when (daysUntil) {
                0L -> postNotification(
                    context = applicationContext,
                    channelId = CHANNEL_INR,
                    notificationId = ID_INR,
                    title = "Dnes je kontrola krve (INR)",
                    text = "Nezapomeňte dnes na odběr INR. Výsledek si pak zapište do aplikace."
                )
                1L -> postNotification(
                    context = applicationContext,
                    channelId = CHANNEL_INR,
                    notificationId = ID_INR,
                    title = "Zítra je kontrola krve (INR)",
                    text = "Připomínáme zítřejší odběr INR (${StabilityCalculator.formatDateCz(nextInr)})."
                )
            }
        }

        // Re-schedule next day's check at exact target hour/minute
        ReminderScheduler.scheduleNext(applicationContext, settings)
        return Result.success()
    }

    companion object {
        const val CHANNEL_WARFARIN = "warfarin_reminders"
        const val CHANNEL_INR = "inr_reminders"
        private const val ID_WARFARIN = 1001
        private const val ID_INR = 1002

        fun ensureNotificationChannels(context: Context) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                val warfarinChannel = NotificationChannel(
                    CHANNEL_WARFARIN,
                    "Připomínky Warfarinu",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Denní připomínka užití tablety Warfarinu"
                }
                val inrChannel = NotificationChannel(
                    CHANNEL_INR,
                    "Kontroly krve (INR)",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Připomínka blížícího se odběru krve na INR"
                }
                manager.createNotificationChannel(warfarinChannel)
                manager.createNotificationChannel(inrChannel)
            }
        }

        private fun postNotification(
            context: Context,
            channelId: String,
            notificationId: Int,
            title: String,
            text: String
        ) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val granted = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
                if (!granted) return
            }

            val intent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val pendingIntent = PendingIntent.getActivity(
                context,
                notificationId,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val notification = NotificationCompat.Builder(context, channelId)
                .setSmallIcon(R.drawable.ic_launcher_foreground)
                .setContentTitle(title)
                .setContentText(text)
                .setStyle(NotificationCompat.BigTextStyle().bigText(text))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setContentIntent(pendingIntent)
                .setAutoCancel(true)
                .build()

            NotificationManagerCompat.from(context).notify(notificationId, notification)
        }
    }
}
