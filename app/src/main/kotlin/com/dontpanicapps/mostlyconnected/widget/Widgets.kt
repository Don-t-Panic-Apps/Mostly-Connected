package com.dontpanicapps.mostlyconnected.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.drawable.Icon
import android.os.Build
import android.os.Bundle
import android.util.SizeF
import android.view.View
import android.widget.RemoteViews
import androidx.annotation.LayoutRes
import androidx.compose.ui.graphics.toArgb
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.dontpanicapps.mostlyconnected.MainActivity
import com.dontpanicapps.mostlyconnected.MostlyConnectedApp
import com.dontpanicapps.mostlyconnected.R
import com.dontpanicapps.mostlyconnected.content.Content
import com.dontpanicapps.mostlyconnected.game.DailyState
import com.dontpanicapps.mostlyconnected.game.Progress
import com.dontpanicapps.mostlyconnected.game.ThemeMode
import com.dontpanicapps.mostlyconnected.game.WidgetInfo
import com.dontpanicapps.mostlyconnected.game.WidgetLook
import com.dontpanicapps.mostlyconnected.remind.Reminder
import com.dontpanicapps.mostlyconnected.remind.speaking
import com.dontpanicapps.mostlyconnected.ui.DayZone
import com.dontpanicapps.mostlyconnected.ui.Mood
import com.dontpanicapps.mostlyconnected.ui.clock
import com.dontpanicapps.mostlyconnected.ui.edBitmap
import com.dontpanicapps.mostlyconnected.ui.screens.worldName
import com.dontpanicapps.mostlyconnected.ui.theme.paletteOf
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.Duration
import java.time.LocalDate
import java.time.ZonedDateTime
import java.util.concurrent.TimeUnit

/** Le tre dimensioni di partenza. Tutte si possono poi allargare o stringere: il contenuto si adatta. */
enum class WidgetSize(val provider: Class<out Widget>) { SMALL(SmallWidget::class.java), MEDIUM(MediumWidget::class.java), LARGE(LargeWidget::class.java) }

class SmallWidget : Widget()
class MediumWidget : Widget()
class LargeWidget : Widget()

abstract class Widget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) = later { Widgets.refresh(context) }
    override fun onAppWidgetOptionsChanged(context: Context, manager: AppWidgetManager, id: Int, options: Bundle) = later { Widgets.refresh(context) }
    override fun onDeleted(context: Context, ids: IntArray) = ids.forEach { Widgets.forget(context, it) }
    override fun onDisabled(context: Context) { if (Widgets.ids(context).isEmpty()) WorkManager.getInstance(context).cancelUniqueWork(Widgets.WORK) }
    override fun onRestored(context: Context, old: IntArray, new: IntArray) = old.forEachIndexed { i, id -> Widgets.save(context, Widgets.look(context, id), new[i]); Widgets.forget(context, id) }

    /** I progressi si leggono dal disco: il sistema aspetta che si sia finito. */
    private fun later(work: suspend () -> Unit) {
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch { try { work() } finally { pending?.finish() } }
    }
}

object Widgets {
    const val WORK = "widget"
    /** Quanto spazio serve a ogni disposizione, in dp. */
    private val ROOM = listOf(SizeF(40f, 40f) to Layout.TINY, SizeF(90f, 90f) to Layout.SMALL, SizeF(170f, 40f) to Layout.MEDIUM, SizeF(170f, 140f) to Layout.LARGE)

    enum class Layout(@LayoutRes val id: Int) { TINY(R.layout.widget_small), SMALL(R.layout.widget_small), MEDIUM(R.layout.widget_medium), LARGE(R.layout.widget_large) }

    fun ids(context: Context): List<Int> = AppWidgetManager.getInstance(context).let { m -> WidgetSize.entries.flatMap { s -> m.getAppWidgetIds(ComponentName(context, s.provider)).toList() } }

    // --- Aspetto scelto ---------------------------------------------------------------------

    private fun prefs(context: Context): SharedPreferences = context.getSharedPreferences("widget", Context.MODE_PRIVATE)

    /** L'aspetto di un widget, o quello comune se non ne ha uno suo. */
    fun look(context: Context, id: Int = 0): WidgetLook = prefs(context).run {
        val k = if (contains("t$id")) id else 0
        WidgetLook(getInt("t$k", 0).coerceIn(0, 100), ThemeMode.entries.firstOrNull { it.name == getString("c$k", null) } ?: ThemeMode.SYSTEM)
    }

    /** Con [id] vale per quel widget, senza vale per tutti, anche quelli già presenti. */
    fun save(context: Context, look: WidgetLook, id: Int = 0) = prefs(context).edit().run {
        if (id == 0) clear()
        putInt("t$id", look.transparency).putString("c$id", look.theme.name).apply()
    }

    fun forget(context: Context, id: Int) = prefs(context).edit().remove("t$id").remove("c$id").apply()

    // --- Aggiornamento ----------------------------------------------------------------------

    fun info(p: Progress): WidgetInfo = LocalDate.now(DayZone).let { WidgetInfo.of(p, it.year * 10000 + it.monthValue * 100 + it.dayOfMonth, it.toEpochDay().toInt()) }

    suspend fun refresh(context: Context) { if (ids(context).isNotEmpty()) show(context, (context.applicationContext as MostlyConnectedApp).store.load().first) }

    /** Ridisegna tutti i widget. Chi ha già i progressi in mano li passa: così non si aspetta il salvataggio. */
    fun show(context: Context, p: Progress) {
        val all = ids(context)
        if (all.isEmpty()) return
        val manager = AppWidgetManager.getInstance(context)
        for (id in all) {
            val look = look(context, id)
            val views = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) RemoteViews(ROOM.associate { (room, layout) -> room to build(context, p, look, layout) })
            else manager.getAppWidgetOptions(id).let { o -> build(context, p, look, fit(o.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH), o.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT))) }
            manager.updateAppWidget(id, views)
        }
        tomorrow(context)
    }

    /** La disposizione più ricca che sta in quello spazio. */
    fun fit(width: Int, height: Int): Layout = ROOM.lastOrNull { (r, _) -> r.width <= width && r.height <= height }?.second ?: Layout.TINY

    /** Quando esce la sfida nuova il widget deve saperlo, anche se nessuno apre l'app. */
    private fun tomorrow(context: Context) {
        val now = ZonedDateTime.now(DayZone)
        val wait = Duration.between(now, now.toLocalDate().plusDays(1).atStartOfDay(DayZone)).toMinutes() + 1
        WorkManager.getInstance(context).enqueueUniqueWork(WORK, ExistingWorkPolicy.REPLACE, OneTimeWorkRequestBuilder<Worker>().setInitialDelay(wait, TimeUnit.MINUTES).build())
    }

    class Worker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
        override suspend fun doWork(): Result { refresh(applicationContext); return Result.success() }
    }

    // --- Disegno ----------------------------------------------------------------------------

    /** Ed non si offende mai: al massimo saluta. */
    private fun mood(s: DailyState) = when (s) {
        DailyState.OPEN, DailyState.LOCKED -> Mood.HELLO
        DailyState.RUNNING -> Mood.THINK
        DailyState.WON -> Mood.HAPPY
        DailyState.LOST -> Mood.IDLE
    }

    fun build(context: Context, p: Progress, look: WidgetLook, layout: Layout): RemoteViews {
        val info = info(p)
        val text = context.speaking(p.settings.language.tag)
        val views = RemoteViews(context.packageName, layout.id)
        val paint = Paint(context, views, look.theme)
        paint.colour(R.id.widget_ground, "setColorFilter") { it.paper.toArgb() }
        views.setInt(R.id.widget_ground, "setImageAlpha", 255 * (100 - look.transparency) / 100)
        if (p.settings.mascot) paint.picture(R.id.widget_ed) { dark -> edBitmap(mood(info.daily), 240, dark) }
        else views.setImageViewResource(R.id.widget_ed, R.mipmap.ic_launcher)

        val time = clock(info.seconds.toDouble())
        val title = when (info.daily) {
            DailyState.LOCKED -> text.getString(R.string.widget_locked)
            DailyState.OPEN -> text.getString(R.string.remind_daily)
            DailyState.RUNNING -> text.getString(R.string.widget_running)
            DailyState.WON -> text.getString(R.string.widget_won, time)
            DailyState.LOST -> text.getString(R.string.widget_lost)
        }
        val cards = if (info.cards > 0) text.resources.getQuantityString(R.plurals.remind_title, info.cards, info.cards) else text.getString(R.string.widget_no_cards)
        val journey = info.next?.let { text.getString(R.string.home_continue, text.getString(worldName(Content.worldOf(it))), it.substringAfter('-').toInt()) } ?: text.getString(R.string.home_done)
        val first = if (info.daily == DailyState.OPEN || info.daily == DailyState.RUNNING) Goal.DAILY else if (info.cards > 0) Goal.STUDY else Goal.JOURNEY
        views.setContentDescription(R.id.widget, title)
        views.setOnClickPendingIntent(R.id.widget, first.intent(context))
        when (layout) {
            Layout.TINY -> views.setViewVisibility(R.id.widget_title, View.GONE)
            Layout.SMALL -> views.setTextViewText(
                R.id.widget_title,
                when (info.daily) {
                    DailyState.LOCKED -> text.getString(R.string.widget_short_locked)
                    DailyState.OPEN -> text.getString(R.string.widget_short_open)
                    DailyState.RUNNING -> text.getString(R.string.widget_short_running)
                    DailyState.WON -> text.getString(R.string.widget_short_won, time)
                    DailyState.LOST -> text.getString(R.string.widget_short_lost)
                },
            )
            Layout.MEDIUM -> { views.setTextViewText(R.id.widget_title, title); views.setTextViewText(R.id.widget_about, if (info.cards > 0) cards else journey) }
            Layout.LARGE -> {
                views.setTextViewText(R.id.widget_title, title)
                views.setTextViewText(R.id.widget_cards, cards); views.setTextViewText(R.id.widget_journey, journey)
                if (info.cards > 0) views.setOnClickPendingIntent(R.id.widget_cards, Goal.STUDY.intent(context))
                views.setOnClickPendingIntent(R.id.widget_journey, Goal.JOURNEY.intent(context))
            }
        }
        paint.colour(R.id.widget_title, "setTextColor") { it.ink.toArgb() }
        if (layout == Layout.MEDIUM) paint.colour(R.id.widget_about, "setTextColor") { it.ink.toArgb() }
        if (layout == Layout.LARGE) for (id in listOf(R.id.widget_cards, R.id.widget_journey)) paint.colour(id, "setTextColor") { it.ink.toArgb() }
        return views
    }

    /** Dove porta un tocco. */
    private enum class Goal(val extra: String) {
        DAILY(Reminder.EXTRA_DAILY), STUDY(Reminder.EXTRA_STUDY), JOURNEY(Reminder.EXTRA_JOURNEY);

        fun intent(context: Context): PendingIntent = PendingIntent.getActivity(
            context, 10 + ordinal, Intent(context, MainActivity::class.java).putExtra(extra, true).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
    }

    /** Colori e disegni per il tema scelto. Da Android 12 il widget cambia da solo quando il telefono passa al tema scuro. */
    private class Paint(context: Context, val views: RemoteViews, val theme: ThemeMode) {
        val dark = theme == ThemeMode.DARK || theme == ThemeMode.SYSTEM && context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES

        fun colour(id: Int, method: String, pick: (com.dontpanicapps.mostlyconnected.ui.theme.Palette) -> Int) {
            if (theme == ThemeMode.SYSTEM && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) views.setColorInt(id, method, pick(paletteOf(false)), pick(paletteOf(true)))
            else views.setInt(id, method, pick(paletteOf(dark)))
        }

        fun picture(id: Int, draw: (Boolean) -> Bitmap) {
            if (theme == ThemeMode.SYSTEM && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) views.setIcon(id, "setImageIcon", Icon.createWithBitmap(draw(false)), Icon.createWithBitmap(draw(true)))
            else views.setImageViewBitmap(id, draw(dark))
        }
    }
}
