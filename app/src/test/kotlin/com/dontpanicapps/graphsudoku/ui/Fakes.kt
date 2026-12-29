package com.dontpanicapps.graphsudoku.ui

import com.dontpanicapps.graphsudoku.ads.AdsGateway
import com.dontpanicapps.graphsudoku.content.Content
import com.dontpanicapps.graphsudoku.data.Codec
import com.dontpanicapps.graphsudoku.data.Store
import com.dontpanicapps.graphsudoku.engine.Metric
import com.dontpanicapps.graphsudoku.game.GameState
import com.dontpanicapps.graphsudoku.game.Progress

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

/** Tutte le schede già viste e i primi [solved] livelli risolti. */
fun progressAt(solved: Int, stars: Int = 3) = Progress(
    seen = Metric.entries.toSet(),
    stars = Content.levels.take(solved).associate { it.id to stars },
)
