package com.dontpanicapps.graphsudoku.ui

import com.dontpanicapps.graphsudoku.ads.AdsGateway
import com.dontpanicapps.graphsudoku.content.Content
import com.dontpanicapps.graphsudoku.data.Codec
import com.dontpanicapps.graphsudoku.data.Store
import com.dontpanicapps.graphsudoku.engine.Metric
import com.dontpanicapps.graphsudoku.game.GameState
import com.dontpanicapps.graphsudoku.game.Progress
import com.dontpanicapps.graphsudoku.online.Board
import com.dontpanicapps.graphsudoku.online.Entry
import com.dontpanicapps.graphsudoku.online.Leaderboards
import com.dontpanicapps.graphsudoku.online.Span

/** Archivio in memoria che passa comunque dal formato di salvataggio, come quello vero. */
class MemoryStore(progress: Progress = Progress(), game: GameState? = null) : Store {
    var progressJson = Codec.encode(progress)
    var gameJson = game?.let(Codec::encode)
    override suspend fun load() = Codec.progress(progressJson) to Codec.game(gameJson)
    override suspend fun save(progress: Progress) { progressJson = Codec.encode(progress) }
    override suspend fun save(game: GameState?) { gameJson = game?.let(Codec::encode) }
}

class CountingAds(override val removed: Boolean = false) : AdsGateway {
    var shown = 0
    override fun betweenLevels() { shown++ }
}

/** Play Giochi finto: registra gli invii e risponde come gli si chiede. */
class FakeLeaderboards(var signedIn: Boolean = true, var rows: List<Entry>? = emptyList()) : Leaderboards {
    val sent = mutableListOf<Map<Board, Long>>()
    val asked = mutableListOf<Pair<Board, Span>>()
    var starts = 0
    var name: String? = null
    override suspend fun playerName() = name
    override val available = true
    override fun start() { starts++ }
    override suspend fun connected() = signedIn && starts > 0
    override suspend fun connect(): Boolean { start(); return signedIn }
    override fun submit(scores: Map<Board, Long>) { sent += scores }
    override suspend fun load(board: Board, span: Span): List<Entry>? { asked += board to span; return rows }
    override fun open(board: Board) = Unit
}

/** Tutte le schede già viste e i primi [solved] livelli risolti. */
fun progressAt(solved: Int, stars: Int = 3) = Progress(
    seen = Metric.entries.toSet(),
    stars = Content.levels.take(solved).associate { it.id to stars },
)
