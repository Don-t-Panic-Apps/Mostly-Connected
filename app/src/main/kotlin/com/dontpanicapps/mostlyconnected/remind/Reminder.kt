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
import com.dontpanicapps.mostlyconnected.game.Nudge
import com.dontpanicapps.mostlyconnected.game.Settings
import com.dontpanicapps.mostlyconnected.ui.DayZone
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.util.Locale
import java.util.concurrent.TimeUnit

/** Lo stesso contesto, con i testi nella lingua scelta nell'app. Serve fuori dalle sue schermate. */
fun Context.speaking(language: String?): Context =
    if (language == null) this else createConfigurationContext(Configuration(resources.configuration).apply { setLocale(Locale.forLanguageTag(language)) })

/** Il promemoria: al massimo uno al giorno, all'ora scelta, senza suono, e solo se c'è qualcosa da fare. Cosa, lo decide [Nudge]. */
object Reminder {
    private const val WORK = "ripasso"
    private const val CHANNEL = "promemoria"
    const val EXTRA_STUDY = "ripasso"
    const val EXTRA_DAILY = "sfida"
    const val EXTRA_JOURNEY = "viaggio"
    val HOURS = listOf(8, 13, 18, 21)
    private val LINES = listOf(R.string.remind_daily_0, R.string.remind_daily_1, R.string.remind_daily_2, R.string.remind_daily_3)

    /** Quanto manca alla prossima volta che l'orologio segna quell'ora. */
    fun wait(hour: Int, now: LocalDateTime): Duration =
        LocalDateTime.of(now.toLocalDate(), LocalTime.of(hour, 0)).let { if (it.isAfter(now)) it else it.plusDays(1) }.let { Duration.between(now, it) }

    fun apply(context: Context, s: Settings, keep: Boolean = false) {
        val work = WorkManager.getInstance(context)
        if (!s.reminder && !s.dailyReminder) { work.cancelUniqueWork(WORK); return }
        work.enqueueUniquePeriodicWork(
            WORK, if (keep) ExistingPeriodicWorkPolicy.KEEP else ExistingPeriodicWorkPolicy.CANCEL_AND_REENQUEUE,
            PeriodicWorkRequestBuilder<Worker>(24, TimeUnit.HOURS).setInitialDelay(wait(s.reminderHour, LocalDateTime.now()).toMinutes(), TimeUnit.MINUTES).build(),
        )
    }

    fun allowed(context: Context) = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    /** Mostra la notifica, nella lingua scelta nell'app. */
    fun show(context: Context, nudge: Nudge, language: String?, line: Int = 0) {
        if (!allowed(context)) return
        val local = context.speaking(language)
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(NotificationChannel(CHANNEL, local.getString(R.string.remind_channel), NotificationManager.IMPORTANCE_LOW))
        val open = Intent(context, MainActivity::class.java).putExtra(if (nudge.daily) EXTRA_DAILY else EXTRA_STUDY, true).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        val note = NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(if (nudge.daily) local.getString(R.string.remind_daily) else local.resources.getQuantityString(R.plurals.remind_title, nudge.cards, nudge.cards))
            .setContentText(
                when {
                    !nudge.daily -> local.getString(R.string.remind_text)
                    nudge.cards > 0 -> local.resources.getQuantityString(R.plurals.remind_also, nudge.cards, nudge.cards)
                    else -> local.getString(LINES[line.mod(LINES.size)])
                },
            )
            .setSilent(true).setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setContentIntent(PendingIntent.getActivity(context, 1, open, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT))
            .setAutoCancel(true).build()
        // Il permesso si controlla in allowed(); se lo si toglie proprio adesso, il promemoria salta e basta.
        try { NotificationManagerCompat.from(context).notify(1, note) } catch (_: SecurityException) { }
    }

    class Worker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
        override suspend fun doWork(): Result {
            val p = (applicationContext as MostlyConnectedApp).store.load().first
            // La sfida non cambia a mezzanotte, ma alla stessa ora per tutti.
            val now = LocalDate.now(DayZone)
            val epoch = now.toEpochDay().toInt()
            // Chi ha nascosto Ed non lo ritrova nelle notifiche: la prima frase non lo nomina.
            Nudge.of(p, now.year * 10000 + now.monthValue * 100 + now.dayOfMonth, epoch)?.let { show(applicationContext, it, p.settings.language.tag, if (p.settings.mascot) epoch else 0) }
            return Result.success()
        }
    }
}
