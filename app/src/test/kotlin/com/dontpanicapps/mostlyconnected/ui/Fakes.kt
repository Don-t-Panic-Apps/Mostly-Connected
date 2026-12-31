package com.dontpanicapps.mostlyconnected.ui

import com.dontpanicapps.mostlyconnected.ads.AdsGateway
import com.dontpanicapps.mostlyconnected.content.Content
import com.dontpanicapps.mostlyconnected.data.Codec
import com.dontpanicapps.mostlyconnected.data.Store
import com.dontpanicapps.mostlyconnected.engine.Metric
import com.dontpanicapps.mostlyconnected.game.GameState
import com.dontpanicapps.mostlyconnected.game.Progress
import com.dontpanicapps.mostlyconnected.online.Board
import com.dontpanicapps.mostlyconnected.online.Entry
import com.dontpanicapps.mostlyconnected.online.Leaderboards
import com.dontpanicapps.mostlyconnected.online.Span

/** Archivio in memoria che passa comunque dal formato di salvataggio, come quello vero. */
class MemoryStore(progress: Progress = Progress(), game: GameState? = null) : Store {
    var progressJson = Codec.encode(progress)
    var gameJson = game?.let(Codec::encode)
    override suspend fun load() = Codec.progress(progressJson) to Codec.game(gameJson)
    override suspend fun save(progress: Progress) { progressJson = Codec.encode(progress) }
    override suspend fun save(game: GameState?) { gameJson = game?.let(Codec::encode) }
    val rows = mutableListOf<String>()
    override suspend fun log(row: String) { rows += row }
    override suspend fun readLog() = rows.toList()
    override suspend fun clearLog() = rows.clear()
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
