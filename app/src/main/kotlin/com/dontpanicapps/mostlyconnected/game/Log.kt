package com.dontpanicapps.mostlyconnected.game

/**
 * Le partite in un file di testo, per tarare la difficoltà. Resta sul telefono finché il giocatore non lo manda a qualcuno.
 * Niente nomi, orari o identificativi: solo che livello era e com'è andata.
 */
object Log {
    const val HEADER = "versione,modo,livello,gioco,misure,nodi,regole,mosse_massime,difficolta,esito,secondi,obiettivo_secondi,verifiche,aiuti,sonda"
    const val MAX_ROWS = 3000

    /** Null se non c'è nulla da imparare: livelli di prova, o aperti e chiusi senza una mossa. */
    fun row(s: GameState, version: String): String? {
        if (s.mode == Mode.TRIAL) return null
        val touched = s.undo.isNotEmpty() || s.past.isNotEmpty() || s.attemptsLeft < Game.ATTEMPTS || s.hintsUsed > 0
        if (s.playing && !touched) return null
        val result = when (s.status) {
            Status.WON -> "risolto"
            Status.OUT_OF_ATTEMPTS -> "verifiche_finite"
            Status.OUT_OF_TIME -> "tempo_scaduto"
            Status.PLAYING -> "lasciato"
        }
        val known = s.mode == Mode.CAMPAIGN || s.mode == Mode.PACK && !Workshelf.isOwn(s.level)
        return listOf(
            version, s.mode.name.lowercase(), if (known) s.level.id else "", s.level.play.name.lowercase(), s.level.metrics.joinToString("+") { it.key },
            s.level.shape.n, s.level.constraints.size, s.level.maxEdges, if (s.mode == Mode.SERIES) (s.worth - Points.SERIES) / 5 else "", result, s.elapsed.toInt(), s.timeGoal,
            Game.ATTEMPTS - s.attemptsLeft + (if (s.status == Status.WON) 1 else 0), s.hintsUsed, if (s.probe) 1 else 0,
        ).joinToString(",")
    }
}
