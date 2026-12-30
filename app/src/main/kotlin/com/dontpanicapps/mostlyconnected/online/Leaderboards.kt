package com.dontpanicapps.mostlyconnected.online

import com.dontpanicapps.mostlyconnected.game.DailyBand
import com.dontpanicapps.mostlyconnected.game.Points
import com.dontpanicapps.mostlyconnected.game.Progress

/** Le classifiche: punti totali, record della serie e una sfida del giorno per ogni fascia. */
enum class Board(val band: DailyBand? = null) {
    POINTS, SERIES,
    DAILY_BEGINNERS(DailyBand.BEGINNERS), DAILY_EXPLORERS(DailyBand.EXPLORERS), DAILY_NAVIGATORS(DailyBand.NAVIGATORS),
    DAILY_STRATEGISTS(DailyBand.STRATEGISTS), DAILY_MASTERS(DailyBand.MASTERS),
    DAILY_RESEARCHERS(DailyBand.RESEARCHERS), DAILY_PIONEERS(DailyBand.PIONEERS);

    companion object {
        fun of(band: DailyBand) = entries.first { it.band == band }
    }
}

enum class Span { TODAY, WEEK, ALL }

data class Entry(val rank: String, val name: String, val score: Long, val me: Boolean)

/**
 * Punto di aggancio per le classifiche in rete. Finché mancano gli identificativi di Play Giochi
 * si usa [NoLeaderboards] e l'app non contatta nessuno. Come attivarle: docs/CLASSIFICHE.md.
 */
interface Leaderboards {
    val available: Boolean

    /** Prepara il servizio. Va chiamato solo se il giocatore ha scelto di partecipare. */
    fun start()
    suspend fun connected(): Boolean
    /** Mostra l'accesso di Play Giochi, se serve. */
    suspend fun connect(): Boolean
    /** Il nome del giocatore su Play Giochi. */
    suspend fun playerName(): String?
    fun submit(scores: Map<Board, Long>)
    /** I primi della classifica, più il giocatore se è più in basso. Nullo se la lettura non riesce. */
    suspend fun load(board: Board, span: Span): List<Entry>?
    /** Apre la classifica in Play Giochi, dove si vedono anche gli amici. */
    fun open(board: Board)
}

object NoLeaderboards : Leaderboards {
    override val available = false
    override fun start() = Unit
    override suspend fun connected() = false
    override suspend fun connect() = false
    override suspend fun playerName(): String? = null
    override fun submit(scores: Map<Board, Long>) = Unit
    override suspend fun load(board: Board, span: Span): List<Entry>? = null
    override fun open(board: Board) = Unit
}

/** I punteggi da inviare. [today] è il giorno in corso: un risultato vecchio non vale per la classifica di oggi. */
fun scores(p: Progress, today: Int): Map<Board, Long> = buildMap {
    // Con i livelli sbloccati per prova i punti non sono guadagnati.
    if (p.unlockAll) return@buildMap
    Points.of(p).total.takeIf { it > 0 }?.let { put(Board.POINTS, it.toLong()) }
    p.seriesScore.takeIf { it > 0 }?.let { put(Board.SERIES, it.toLong()) }
    p.daily[today]?.takeIf { it.points > 0 }?.let { put(Board.of(it.band), it.points.toLong()) }
}
