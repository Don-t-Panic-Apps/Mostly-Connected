package com.dontpanicapps.mostlyconnected.remind

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.dontpanicapps.mostlyconnected.MainActivity
import com.dontpanicapps.mostlyconnected.MostlyConnectedApp
import com.dontpanicapps.mostlyconnected.R
import com.dontpanicapps.mostlyconnected.game.Settings
import com.dontpanicapps.mostlyconnected.game.Study
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.util.Locale
import java.util.concurrent.TimeUnit

/** Il promemoria del ripasso: al massimo uno al giorno, all'ora scelta, e solo se c'è una scheda in scadenza. */
object Reminder {
    private const val WORK = "ripasso"
    private const val CHANNEL = "ripasso"
    const val EXTRA_STUDY = "ripasso"
    val HOURS = listOf(8, 13, 18, 21)

    /** Quanto manca alla prossima volta che l'orologio segna quell'ora. */
    fun wait(hour: Int, now: LocalDateTime): Duration =
        LocalDateTime.of(now.toLocalDate(), LocalTime.of(hour, 0)).let { if (it.isAfter(now)) it else it.plusDays(1) }.let { Duration.between(now, it) }

    fun apply(context: Context, s: Settings) {
        val work = WorkManager.getInstance(context)
        if (!s.reminder) { work.cancelUniqueWork(WORK); return }
        work.enqueueUniquePeriodicWork(
            WORK, ExistingPeriodicWorkPolicy.CANCEL_AND_REENQUEUE,
            PeriodicWorkRequestBuilder<Worker>(24, TimeUnit.HOURS).setInitialDelay(wait(s.reminderHour, LocalDateTime.now()).toMinutes(), TimeUnit.MINUTES).build(),
        )
    }

    fun allowed(context: Context) = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    /** Mostra la notifica, nella lingua scelta nell'app. */
    fun show(context: Context, cards: Int, language: String?) {
        if (cards == 0 || !allowed(context)) return
        val local = if (language == null) context else context.createConfigurationContext(Configuration(context.resources.configuration).apply { setLocale(Locale.forLanguageTag(language)) })
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(NotificationChannel(CHANNEL, local.getString(R.string.remind_channel), NotificationManager.IMPORTANCE_DEFAULT))
        val open = Intent(context, MainActivity::class.java).putExtra(EXTRA_STUDY, true).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        val note = NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(local.resources.getQuantityString(R.plurals.remind_title, cards, cards))
            .setContentText(local.getString(R.string.remind_text))
            .setContentIntent(PendingIntent.getActivity(context, 1, open, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT))
            .setAutoCancel(true).build()
        // Il permesso si controlla in allowed(); se lo si toglie proprio adesso, il promemoria salta e basta.
        try { NotificationManagerCompat.from(context).notify(1, note) } catch (_: SecurityException) { }
    }

    class Worker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
        override suspend fun doWork(): Result {
            val p = (applicationContext as MostlyConnectedApp).store.load().first
            if (p.settings.reminder) show(applicationContext, Study.due(p, LocalDate.now().toEpochDay().toInt()).size, p.settings.language.tag)
            return Result.success()
        }
    }
}
