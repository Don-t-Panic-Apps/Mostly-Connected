package com.dontpanicapps.mostlyconnected.game

/** A che punto è la sfida di oggi. */
enum class DailyState { LOCKED, OPEN, RUNNING, WON, LOST }

/** Quello che il widget racconta, ricavato dai progressi. [next] è il prossimo livello del viaggio. */
data class WidgetInfo(val daily: DailyState, val seconds: Int = 0, val cards: Int = 0, val next: String? = null) {
    companion object {
        fun of(p: Progress, day: Int, epoch: Int): WidgetInfo {
            val played = p.daily[day]
            val state = when {
                played != null -> if (played.won) DailyState.WON else DailyState.LOST
                !p.dailyOpen -> DailyState.LOCKED
                p.openDaily?.tag == day -> DailyState.RUNNING
                else -> DailyState.OPEN
            }
            return WidgetInfo(state, played?.seconds ?: 0, Study.due(p, epoch).size, p.current)
        }
    }
}

/** L'aspetto di un widget: quanto è trasparente il fondo, da 0 a 100, e se segue il tema del telefono. */
data class WidgetLook(val transparency: Int = 0, val theme: ThemeMode = ThemeMode.SYSTEM)
