package com.dontpanicapps.graphsudoku.game

import com.dontpanicapps.graphsudoku.content.Content
import com.dontpanicapps.graphsudoku.engine.GraphKind
import com.dontpanicapps.graphsudoku.engine.Metric
import com.dontpanicapps.graphsudoku.engine.Prng

/** Quanto una metrica è consolidata: media mobile dei risultati, da 0 a 1. */
data class Mastery(val plays: Int = 0, val score: Double = 0.0) {
    val stage: Stage
        get() = when {
            plays == 0 -> Stage.NEW
            score < 0.5 -> Stage.WEAK
            score < 0.8 || plays < 3 -> Stage.GROWING
            else -> Stage.SOLID
        }

    fun after(result: Double) = Mastery(plays + 1, if (plays == 0) result else score + 0.35 * (result - score))

    enum class Stage { NEW, WEAK, GROWING, SOLID }
}

enum class Achievement { FIRST_WIN, TREE, UNDER_BUDGET, LAST_CHANCE, DAILY, SERIES_5, PERFECT_WORLD, EXAM, ALL_CARDS }

/** Aspetto dei nodi: essenziale all'inizio, gli altri si sbloccano con i traguardi. */
enum class NodeLook(val achievements: Int) { PLAIN(0), FACE(0), CAT(2), ROBOT(4), CROWN(7) }

/** Sfondo della tavola, sbloccato dalle stelle. */
enum class BoardStyle(val stars: Int) { PLAIN(0), DOTS(15), GRID(45), WAVES(90) }

enum class ThemeMode { SYSTEM, LIGHT, DARK }

data class Settings(
    val sound: Boolean = true,
    val haptics: Boolean = true,
    /** Senza tempo: la terza stella premia chi non usa aiuti. */
    val noTimer: Boolean = false,
    val theme: ThemeMode = ThemeMode.SYSTEM,
    val look: NodeLook = NodeLook.PLAIN,
    val board: BoardStyle = BoardStyle.PLAIN,
    val mascot: Boolean = true,
)

data class DailyResult(val seconds: Int, val attempts: Int, val won: Boolean)

data class Progress(
    val stars: Map<String, Int> = emptyMap(),
    val seen: Set<Metric> = emptySet(),
    val mastery: Map<Metric, Mastery> = emptyMap(),
    val seriesRun: Int = 0,
    val seriesBest: Int = 0,
    val daily: Map<Int, DailyResult> = emptyMap(),
    val achievements: Set<Achievement> = emptySet(),
    val settings: Settings = Settings(),
    /** Solo per le versioni di prova. */
    val unlockAll: Boolean = false,
) {
    val totalStars get() = stars.values.sum()
    fun worldStars(world: Int) = Content.worlds[world - 1].levels.sumOf { stars[it.id] ?: 0 }
    fun solved(id: String) = id in stars

    fun isWorldOpen(world: Int) = unlockAll || world == 1 ||
        Content.worlds[world - 2].levels.count { solved(it.id) } >= Content.TO_UNLOCK_NEXT

    fun isOpen(id: String): Boolean {
        val levels = Content.worlds[Content.worldOf(id) - 1].levels
        val i = levels.indexOfFirst { it.id == id }
        return unlockAll || solved(id) || (isWorldOpen(Content.worldOf(id)) && (i == 0 || solved(levels[i - 1].id)))
    }

    /** Il prossimo livello aperto e non risolto. */
    val current: String? get() = Content.levels.firstOrNull { !solved(it.id) && isOpen(it.id) }?.id

    /** Metriche utilizzabili nei livelli generati: solo quelle già incontrate. */
    val pool: Set<Metric> get() = if (unlockAll) Metric.entries.toSet() else seen
    /** Il mondo più avanzato di cui si conoscono tutte le misure, compresi i precedenti. Zero all'inizio. */
    val knownWorlds: Int get() = (1..Content.worlds.size).takeWhile { w -> Metric.entries.filter { it.world == w }.all { it in pool } }.size
    /** La sfida del giorno non usa mai misure sconosciute. */
    val dailyOpen get() = knownWorlds >= 1
    val seriesOpen get() = pool.count { it.world < 5 } >= SERIES_METRICS

    fun has(look: NodeLook) = unlockAll || achievements.size >= look.achievements
    fun has(board: BoardStyle) = unlockAll || totalStars >= board.stars

    /** La metrica più debole tra quelle giocate, se merita un ripasso. */
    val toReview: Metric? get() = mastery.filter { it.value.stage == Mastery.Stage.WEAK }.minByOrNull { it.value.score }?.key

    companion object {
        const val SERIES_METRICS = 4
    }
}

/** Cosa è cambiato dopo una partita, da mostrare nella schermata finale. */
data class Outcome(
    val stars: Int = 0,
    val improved: Boolean = false,
    val record: Boolean = false,
    val seriesRun: Int = 0,
    val unlocked: List<Achievement> = emptyList(),
    val insight: Insight? = null,
)

object Scoring {
    /** Registra una partita finita. */
    fun record(p: Progress, s: GameState): Pair<Progress, Outcome> {
        require(!s.playing)
        val won = s.status == Status.WON
        val stars = if (s.mode == Mode.CAMPAIGN) Game.stars(s, p.settings.noTimer) else 0
        val before = p.stars[s.level.id] ?: 0
        var next = p.copy(mastery = p.mastery + learn(p, s, won))
        if (s.mode == Mode.CAMPAIGN && won) next = next.copy(stars = next.stars + (s.level.id to maxOf(before, stars)))
        if (s.mode == Mode.SERIES) {
            val run = if (won) p.seriesRun + 1 else 0
            next = next.copy(seriesRun = run, seriesBest = maxOf(p.seriesBest, run))
        }
        // Vale il primo risultato del giorno; una sconfitta può essere riscattata.
        if (s.mode == Mode.DAILY && p.daily[s.tag]?.won != true) {
            val result = DailyResult(s.elapsed.toInt(), Game.ATTEMPTS - s.attemptsLeft + (if (won) 1 else 0), won)
            next = next.copy(daily = (next.daily + (s.tag to result)).entries.sortedByDescending { it.key }.take(60).associate { it.toPair() })
        }
        val fresh = achieved(next, s, won) - p.achievements
        next = next.copy(achievements = next.achievements + fresh)
        return next to Outcome(
            stars = stars,
            improved = stars > before,
            record = s.mode == Mode.SERIES && won && next.seriesBest > p.seriesBest,
            seriesRun = if (won) next.seriesRun else p.seriesRun,
            unlocked = Achievement.entries.filter { it in fresh },
            insight = Coach.insight(s),
        )
    }

    private fun learn(p: Progress, s: GameState, won: Boolean): Map<Metric, Mastery> = s.level.metrics.associateWith { m ->
        val old = p.mastery[m] ?: Mastery()
        val failed = s.checks.orEmpty().any { !it.ok && it.constraint.metric == m }
        when {
            won && s.assisted -> old.after(0.5)
            won && s.firstTry -> old.after(1.0)
            won -> old.after(0.75)
            failed -> old.after(0.1)
            else -> old
        }
    }

    private fun achieved(p: Progress, s: GameState, won: Boolean): Set<Achievement> = buildSet {
        if (p.seen.size == Metric.entries.size) add(Achievement.ALL_CARDS)
        if (!won) return@buildSet
        add(Achievement.FIRST_WIN)
        val n = s.level.shape.n
        if (s.level.shape.kind != GraphKind.DIRECTED && n >= 6 && Insight.Tree(n) == treeOf(s)) add(Achievement.TREE)
        if (s.level.maxEdges - s.edges.size >= 2 && n >= 6) add(Achievement.UNDER_BUDGET)
        if (s.attemptsLeft == 1) add(Achievement.LAST_CHANCE)
        if (s.mode == Mode.DAILY) add(Achievement.DAILY)
        if (p.seriesBest >= 5) add(Achievement.SERIES_5)
        if (s.level.id == "4-10") add(Achievement.EXAM)
        if (Content.worlds.any { p.worldStars(it.id) == 3 * it.levels.size }) add(Achievement.PERFECT_WORLD)
    }

    private fun treeOf(s: GameState): Insight? {
        val n = s.level.shape.n
        if (s.edges.size != n - 1) return null
        val seen = mutableSetOf(1)
        repeat(n) { for (e in s.edges) if (e.u in seen || e.v in seen) { seen += e.u; seen += e.v } }
        return if (seen.size == n) Insight.Tree(n) else null
    }
}

/** Scelta del tipo di livello nelle modalità generate. */
object Challenges {
    /** Vittorie dopo le quali entrano grafi diretti e bipartiti. */
    const val SPECIAL_FROM = 4

    /** Stesso giorno e stesso mondo raggiunto: stesso livello per tutti. */
    fun dailySeed(date: Int, world: Int) = date * 10 + world
    fun dailyTier(world: Int) = minOf(6, 1 + world)
    fun dailyMetrics(world: Int): Set<Metric> = Metric.entries.filter { it.world <= world }.toSet()

    fun dailyKind(date: Int, world: Int): GraphKind = when (Prng(date xor 0x5EED).int(5)) {
        3 -> if (world >= Metric.DIRECTED.world) GraphKind.DIRECTED else GraphKind.UNDIRECTED
        4 -> if (world >= Metric.BIPARTITE.world) GraphKind.BIPARTITE else GraphKind.UNDIRECTED
        else -> GraphKind.UNDIRECTED
    }

    fun seriesKind(run: Int, pool: Set<Metric>, seed: Int): GraphKind {
        if (run < SPECIAL_FROM) return GraphKind.UNDIRECTED
        return when (Prng(seed xor 0x71D).int(4)) {
            0 -> if (Metric.DIRECTED in pool && Metric.DIRECTED_PATH in pool) GraphKind.DIRECTED else GraphKind.UNDIRECTED
            1 -> if (Metric.FOUR_CYCLES in pool) GraphKind.BIPARTITE else GraphKind.UNDIRECTED
            else -> GraphKind.UNDIRECTED
        }
    }
}
