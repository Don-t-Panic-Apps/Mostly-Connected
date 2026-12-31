package com.dontpanicapps.mostlyconnected.game

/**
 * Cosa ricordare oggi. Al massimo una notifica al giorno, e solo se c'è davvero qualcosa da fare: la sfida non ancora
 * aperta, schede in scadenza, o tutte e due insieme.
 */
data class Nudge(val daily: Boolean, val cards: Int) {
    companion object {
        /** Chi non apre l'app viene avvisato sempre meno, e dopo due settimane più. Riaprirla fa ripartire il conto. */
        private const val CLOSE = 3
        private val LATER = setOf(5, 7, 14)

        /** [day] è la data della sfida, come 20270101; [epoch] lo stesso giorno, contato dal 1970. */
        fun of(p: Progress, day: Int, epoch: Int): Nudge? {
            val away = if (p.lastOpen == 0) 0 else epoch - p.lastOpen
            if (away > CLOSE && away !in LATER) return null
            val daily = p.settings.dailyReminder && p.dailyOpen && day !in p.daily && p.openDaily?.tag != day
            val cards = if (p.settings.reminder) Study.due(p, epoch).size else 0
            return if (daily || cards > 0) Nudge(daily, cards) else null
        }
    }
}
