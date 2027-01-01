package com.dontpanicapps.mostlyconnected.game

import com.dontpanicapps.mostlyconnected.content.Content
import com.dontpanicapps.mostlyconnected.engine.Generator
import com.dontpanicapps.mostlyconnected.engine.GraphKind
import com.dontpanicapps.mostlyconnected.engine.Level
import com.dontpanicapps.mostlyconnected.engine.Metric
import com.dontpanicapps.mostlyconnected.engine.Play
import com.dontpanicapps.mostlyconnected.engine.Prng
import com.dontpanicapps.mostlyconnected.engine.Scenarios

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

enum class Achievement {
    FIRST_WIN, UNDER_BUDGET, TREE, LAST_CHANCE,
    ONE_STROKE, WEAK_SPOT, ORACLE, SOCIOLOGIST, GOOD_TIMING, ANALYST, EPIDEMIOLOGIST, PEACEMAKER, ARCHITECT,
    BOSS, PERFECT_WORLD, HALFWAY, JOURNEY, TEN_WORLDS, STARS_300,
    DAILY, DAILY_7, SERIES_5, SERIES_10,
    SOLID_10, COMEBACK, ALL_CARDS, SCHOLAR, VERSATILE, EXPLORER,
    DIPLOMAT, ENGINEER, NATURALIST, CARTOGRAPHER, TOPOLOGIST, STUDIOUS, LONG_MEMORY,
    AUTHOR, STEP_BY_STEP, HONOURS,
}

/** Aspetto dei nodi: essenziale all'inizio, gli altri si sbloccano con i traguardi. */
enum class NodeLook(val achievements: Int) { PLAIN(0), FACE(0), CAT(3), ROBOT(7), CROWN(12) }

/** Sfondo della tavola, sbloccato dalle stelle. */
enum class BoardStyle(val stars: Int) { PLAIN(0), DOTS(15), GRID(45), WAVES(90) }

enum class ThemeMode { SYSTEM, LIGHT, DARK }

/** La lingua dei testi. Con [SYSTEM] decide il telefono: se non è italiano, si usa l'inglese. */
enum class Language(val tag: String?) { SYSTEM(null), ITALIAN("it"), ENGLISH("en") }

data class Settings(
    val sound: Boolean = true,
    val haptics: Boolean = true,
    /** Senza tempo: la terza stella premia chi non usa aiuti. */
    val noTimer: Boolean = false,
    val theme: ThemeMode = ThemeMode.SYSTEM,
    val language: Language = Language.SYSTEM,
    /** Promemoria per le schede in scadenza e per la sfida del giorno. Insieme fanno al massimo una notifica al giorno, a quest'ora. */
    val reminder: Boolean = false,
    val dailyReminder: Boolean = false,
    /** Il promemoria della sfida si propone una volta sola, dopo la prima giocata. */
    val reminderOffered: Boolean = false,
    val reminderHour: Int = 18,
    val look: NodeLook = NodeLook.PLAIN,
    val board: BoardStyle = BoardStyle.PLAIN,
    val mascot: Boolean = true,
    /** Ripasso delle schede a scelta multipla; altrimenti si gira la scheda e ci si valuta da soli. */
    val quiz: Boolean = true,
    /** Il giocatore ha scelto di partecipare alle classifiche. */
    val online: Boolean = false,
)

data class DailyResult(
    val seconds: Int, val attempts: Int, val won: Boolean,
    val points: Int = Points.daily(seconds, attempts, won),
    /** La fascia in cui è stata giocata: resta quella anche se poi il giocatore avanza. */
    val band: DailyBand = DailyBand.BEGINNERS,
)

data class Progress(
    val stars: Map<String, Int> = emptyMap(),
    val seen: Set<Metric> = emptySet(),
    /** Schede ricordate all'ultimo ripasso. */
    val known: Set<Metric> = emptySet(),
    val mastery: Map<Metric, Mastery> = emptyMap(),
    val seriesRun: Int = 0,
    val seriesBest: Int = 0,
    /** Punti della serie in corso e della migliore. */
    val seriesPoints: Int = seriesRun * Points.SERIES,
    val seriesScore: Int = seriesBest * Points.SERIES,
    /** Difficoltà a cui è arrivata la serie: una sconfitta azzera il conto, non questa. */
    val seriesTier: Int = 0,
    val daily: Map<Int, DailyResult> = emptyMap(),
    /** Raccolte create e ricevute, la più recente per prima, e livelli fatti nel laboratorio. */
    val packs: List<Pack> = emptyList(),
    val ownLevels: List<Level> = emptyList(),
    /** La prova d'esame lasciata a metà, il voto migliore e quante ne ha consegnate. */
    val openExam: Exam? = null,
    val bestGrade: Int = 0,
    val exams: Int = 0,
    /** La sfida lasciata a metà: si riprende da qui, con il tempo che intanto è corso. */
    val openDaily: GameState? = null,
    /** Totali di sempre: [daily] conserva solo i giorni più recenti. */
    val dailyPoints: Int = daily.values.sumOf { it.points },
    val dailyWins: Int = daily.values.count { it.won },
    val achievements: Set<Achievement> = emptySet(),
    val profile: Profile = Profile(),
    val settings: Settings = Settings(),
    /** I giochi vinti almeno una volta, in qualunque modalità. */
    val plays: Set<Play> = emptySet(),
    /** Le modalità del laboratorio già provate. */
    val tools: Set<LabTool> = emptySet(),
    /** Le chiavi degli [Unlock] non ancora visti: accendono un punto dove si trovano. */
    val fresh: Set<String> = emptySet(),
    /** Suggerimenti chiesti nel giorno [hintDay]: per mondo nel viaggio, tutti insieme (chiave 0) negli altri modi. */
    val hints: Map<Int, Int> = emptyMap(),
    val hintDay: Int = 0,
    /** Cosa si sa della memoria di ogni scheda già ripassata: decide quando riproporla. */
    val memory: Map<Metric, Memory> = emptyMap(),
    /** La calcolatrice è già stata spiegata. */
    val calculatorSeen: Boolean = false,
    /** L'ultimo giorno in cui l'app è stata aperta: chi manca da tempo riceve meno promemoria. */
    val lastOpen: Int = 0,
    /** Solo per le versioni di prova. */
    val unlockAll: Boolean = false,
) {
    val totalStars get() = stars.values.sum()
    fun worldStars(world: Int) = Content.worlds[world - 1].levels.sumOf { stars[it.id] ?: 0 }
    fun solved(id: String) = id in stars

    /** Un mondo si apre quando il precedente è finito. Uno già iniziato resta aperto, anche se in seguito ne viene inserito uno prima. */
    fun isWorldOpen(world: Int) = unlockAll || world == 1 || Content.worlds[world - 1].levels.any { solved(it.id) } ||
        Content.worlds[world - 2].levels.all { solved(it.id) }

    val openWorlds: List<Int> get() = Content.worlds.indices.map { it + 1 }.filter { isWorldOpen(it) }
    /** Il prossimo mondo ancora nascosto, e quanti livelli mancano per aprirlo. */
    val nextWorld: Pair<Int, Int>?
        get() = Content.worlds.indices.map { it + 1 }.firstOrNull { !isWorldOpen(it) }
            ?.let { w -> w to Content.worlds[w - 2].levels.count { l -> !solved(l.id) } }

    /** Quanti suggerimenti restano oggi. [world] è 0 fuori dal viaggio. */
    fun hintsLeft(day: Int, world: Int) = (HINTS_A_DAY - (hints[world] ?: 0).let { if (hintDay == day) it else 0 }).coerceAtLeast(0)
    fun hintUsed(day: Int, world: Int) = (if (hintDay == day) hints else emptyMap()).let { copy(hintDay = day, hints = it + (world to (it[world] ?: 0) + 1)) }

    fun hasFresh(prefix: String) = fresh.any { it.startsWith(prefix) }
    fun seen(prefix: String) = if (hasFresh(prefix)) copy(fresh = fresh.filterNot { it.startsWith(prefix) }.toSet()) else this

    fun isOpen(id: String): Boolean {
        val levels = Content.worlds[Content.worldOf(id) - 1].levels
        val i = levels.indexOfFirst { it.id == id }
        return unlockAll || solved(id) || (isWorldOpen(Content.worldOf(id)) && (i == 0 || solved(levels[i - 1].id)))
    }

    /** Il prossimo livello aperto e non risolto. */
    val current: String? get() = Content.levels.firstOrNull { !solved(it.id) && isOpen(it.id) }?.id

    /** Metriche utilizzabili nei livelli generati: solo quelle già incontrate. */
    val pool: Set<Metric> get() = if (unlockAll) Metric.entries.toSet() else seen + Metric.entries.filter { it.note && it.opener in seen }
    /** Il mondo più avanzato di cui si conoscono tutte le misure, compresi i precedenti. Zero all'inizio. */
    val knownWorlds: Int get() = (1..Content.worlds.size).takeWhile { w -> Metric.entries.filter { it.world == w }.all { it in pool } }.size
    /** La fascia della sfida: quella già giocata in quel giorno, altrimenti quella raggiunta. */
    /** La serie finisce: il conto torna a zero, la difficoltà scende di poco. */
    fun seriesEnded() = copy(seriesRun = 0, seriesPoints = 0, seriesTier = maxOf(0, seriesTier - SERIES_DROP))

    fun pack(id: String) = packs.firstOrNull { it.id == id }

    /** Aggiunge una raccolta in cima. Se c'era già restano i risultati, e resta di chi l'ha creata. */
    fun withPack(k: Pack): Progress {
        val old = pack(k.id)
        return copy(packs = (listOf(old?.copy(mine = old.mine || k.mine) ?: k) + packs.filter { it.id != k.id }).take(Pack.KEPT))
    }

    /** Il risultato di chi ha già risposto si aggiorna. Null se la raccolta non è qui o non corrisponde. */
    fun withReport(id: String, r: Report): Progress? {
        val k = pack(id)?.takeIf { it.mine && it.levels.size == r.results.size } ?: return null
        return copy(packs = packs.map { if (it.id == id) k.copy(received = (listOf(r) + k.received.filter { x -> x.name != r.name }).take(Pack.MAX_REPORTS)) else it })
    }

    fun withLevel(l: Level) = copy(ownLevels = (listOf(l) + ownLevels.filter { it.id != l.id }).take(Workshelf.KEPT), achievements = achievements + Achievement.AUTHOR)

    /** Consegna la prova: il voto conta se è il migliore. */
    fun withExam(e: Exam) = copy(openExam = null, exams = exams + 1, bestGrade = maxOf(bestGrade, e.grade), achievements = if (e.perfect && e.games.size == Exam.LONG) achievements + Achievement.HONOURS else achievements)

    fun band(day: Int) = daily[day]?.band ?: DailyBand.of(knownWorlds)
    /** La sfida del giorno non usa mai misure sconosciute. */
    val dailyOpen get() = knownWorlds >= 1
    val offerReminder get() = daily.isNotEmpty() && !settings.dailyReminder && !settings.reminderOffered
    val seriesOpen get() = pool.count { Generator.kindFor(it) == GraphKind.UNDIRECTED } >= SERIES_METRICS

    /** Registra il ripasso di una scheda. */
    fun studied(m: Metric, grade: Grade, day: Int): Progress {
        val next = memory + (m to Fsrs.review(memory[m], grade, day))
        val won = buildSet {
            if (next.values.sumOf { it.reps } >= STUDIOUS_REVIEWS) add(Achievement.STUDIOUS)
            if (next.values.count { it.stability >= Fsrs.MATURE } >= LONG_MEMORY_CARDS) add(Achievement.LONG_MEMORY)
            if (next.values.count { it.lapses < it.reps } >= SCHOLAR_CARDS && grade != Grade.AGAIN && (known + m).size >= SCHOLAR_CARDS) add(Achievement.SCHOLAR)
        }
        return copy(memory = next, known = if (grade == Grade.AGAIN) known - m else known + m, achievements = achievements + won)
    }

    fun has(look: NodeLook) = unlockAll || achievements.size >= look.achievements
    fun has(board: BoardStyle) = unlockAll || totalStars >= board.stars

    /** La metrica più debole tra quelle giocate, se merita un ripasso. */
    val toReview: Metric? get() = mastery.filter { it.value.stage == Mastery.Stage.WEAK }.minByOrNull { it.value.score }?.key

    companion object {
        const val SERIES_METRICS = 4
        /** Suggerimenti al giorno per ogni mondo, e altrettanti per sfida, serie e ripasso insieme. */
        const val HINTS_A_DAY = 3
        /** Schede ricordate per il traguardo dello studioso. */
        const val SCHOLAR_CARDS = 25
        /** Oltre questa difficoltà i livelli non crescono più. */
        const val SERIES_TOP = 9
        const val SERIES_DROP = 2
        const val STUDIOUS_REVIEWS = 100
        const val LONG_MEMORY_CARDS = 10
    }
}

/** Cosa è cambiato dopo una partita, da mostrare nella schermata finale. */
data class Outcome(
    val stars: Int = 0,
    val improved: Boolean = false,
    val record: Boolean = false,
    val seriesRun: Int = 0,
    val seriesPoints: Int = 0,
    val unlocked: List<Achievement> = emptyList(),
    val insight: Insight? = null,
    val points: Int = 0,
    /** Il nuovo livello del giocatore, se è salito. */
    val levelUp: Int? = null,
    /** Mondi, modalità e aspetti aperti da questa partita. */
    val news: List<Unlock> = emptyList(),
)

object Scoring {
    /** Registra una partita finita. */
    fun record(p: Progress, s: GameState): Pair<Progress, Outcome> {
        require(!s.playing)
        // Provare un proprio livello non insegna e non premia: la soluzione si conosce già.
        if (s.mode == Mode.TRIAL) return p to Outcome(insight = Coach.insight(s))
        val won = s.status == Status.WON
        val stars = if (s.mode == Mode.CAMPAIGN) Game.stars(s, p.settings.noTimer) else 0
        val before = p.stars[s.level.id] ?: 0
        var next = p.copy(mastery = p.mastery + learn(p, s, won), plays = if (won) p.plays + s.play else p.plays)
        if (s.mode == Mode.CAMPAIGN && won) next = next.copy(stars = next.stars + (s.level.id to maxOf(before, stars)))
        if (s.mode == Mode.SERIES) {
            val run = if (won) p.seriesRun + 1 else 0
            val points = if (won) p.seriesPoints + s.worth else 0
            next = (if (won) next.copy(seriesTier = minOf(Progress.SERIES_TOP, p.seriesTier + 1)) else next.seriesEnded())
                .copy(seriesRun = run, seriesBest = maxOf(p.seriesBest, run), seriesPoints = points, seriesScore = maxOf(p.seriesScore, points))
        }
        if (s.mode == Mode.PACK) next = next.copy(packs = next.packs.map { k -> if (k.id == s.pack) k.copy(results = k.results + (s.tag to (k.results[s.tag] ?: Attempt()).then(s))) else k })
        // Vale il primo risultato del giorno; una sconfitta può essere riscattata.
        if (s.mode == Mode.DAILY && p.daily[s.tag]?.won != true) {
            val result = DailyResult(s.elapsed.toInt(), Game.ATTEMPTS - s.attemptsLeft + (if (won) 1 else 0), won)
                .let { it.copy(points = Points.daily(it.seconds, it.attempts, won, retried = s.tag in p.daily), band = DailyBand.of(p.knownWorlds)) }
            next = next.copy(
                daily = (next.daily + (s.tag to result)).entries.sortedByDescending { it.key }.take(60).associate { it.toPair() },
                dailyPoints = p.dailyPoints + result.points, dailyWins = p.dailyWins + if (won) 1 else 0,
            )
        }
        val fresh = achieved(p, next, s, won) - p.achievements
        next = next.copy(achievements = next.achievements + fresh)
        val gained = Points.of(p).total to Points.of(next).total
        return next to Outcome(
            stars = stars,
            improved = stars > before,
            record = s.mode == Mode.SERIES && won && next.seriesScore > p.seriesScore,
            seriesRun = if (won) next.seriesRun else p.seriesRun,
            seriesPoints = if (won) next.seriesPoints else p.seriesPoints,
            unlocked = Achievement.entries.filter { it in fresh },
            insight = Coach.insight(s),
            points = gained.second - gained.first,
            news = Unlock.between(p, next).filter { it !is Unlock.Award },
            levelUp = Points.level(gained.second).takeIf { it > Points.level(gained.first) },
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

    private fun achieved(before: Progress, p: Progress, s: GameState, won: Boolean): Set<Achievement> = buildSet {
        if (p.pool.size == Metric.entries.size) add(Achievement.ALL_CARDS)
        if (!won) return@buildSet
        add(Achievement.FIRST_WIN)
        val n = s.level.shape.n
        if (s.play == Play.BUILD && s.level.shape.kind != GraphKind.DIRECTED && n >= 6 && Insight.Tree(n) == treeOf(s)) add(Achievement.TREE)
        if (s.play == Play.BUILD && s.level.maxEdges - s.edges.size >= 2 && n >= 6) add(Achievement.UNDER_BUDGET)
        if (s.attemptsLeft == 1) add(Achievement.LAST_CHANCE)
        if (s.mode == Mode.DAILY) add(Achievement.DAILY)
        if (p.seriesBest >= 5) add(Achievement.SERIES_5)
        if (p.seriesBest >= 10) add(Achievement.SERIES_10)
        if (p.dailyWins >= 7) add(Achievement.DAILY_7)
        if (s.firstTry) when (s.play) {
            Play.TRACE -> add(Achievement.ONE_STROKE)
            Play.ATTACK -> add(Achievement.WEAK_SPOT)
            Play.PREDICT -> if (s.level.constraints.size >= 3) add(Achievement.ORACLE)
            Play.COLOUR -> if (s.level.metrics.any { it.world == Metric.PARTITION.world || it.world == Metric.GIRVAN_NEWMAN.world }) add(Achievement.SOCIOLOGIST)
            Play.ORDER -> add(Achievement.GOOD_TIMING)
            Play.MATRIX, Play.READ -> add(Achievement.ANALYST)
            Play.HYPER -> add(Achievement.ARCHITECT)
            Play.SELECT -> if (s.level.metrics.any { it.world == Metric.SPREADING.world || it.world == Metric.THRESHOLD_NODE.world }) add(Achievement.EPIDEMIOLOGIST)
            Play.BUILD -> Unit
        }
        if (s.level.metrics.any { it.world == Metric.VOTER.world || it.world == Metric.Q_VOTER.world } && s.marks.moves.isNotEmpty() && !s.assisted) add(Achievement.PEACEMAKER)
        if (s.firstTry && !s.assisted) {
            val worlds = s.level.metrics.map { it.world }
            if (Metric.BALANCE.world in worlds && s.play != Play.BUILD) add(Achievement.DIPLOMAT)
            if (s.level.metrics.any { it == Metric.OVERLOAD || it == Metric.FLOW || it == Metric.MIN_CUT }) add(Achievement.ENGINEER)
            if (Metric.TRIAD.world in worlds) add(Achievement.NATURALIST)
            if (Metric.MULTIPLEX.world in worlds) add(Achievement.CARTOGRAPHER)
            if (Metric.HOLES in s.level.metrics) add(Achievement.TOPOLOGIST)
        }
        if (p.stars.keys.map { Content.worldOf(it) }.distinct().size >= 10) add(Achievement.TEN_WORLDS)
        if (p.totalStars >= 300) add(Achievement.STARS_300)
        if (p.plays.size == Play.entries.size) add(Achievement.VERSATILE)
        if (Content.worlds.any { it.levels.last().id == s.level.id } && p.stars[s.level.id] == 3) add(Achievement.BOSS)
        if (p.stars.size >= Content.levels.size / 2) add(Achievement.HALFWAY)
        if (p.stars.size == Content.levels.size) add(Achievement.JOURNEY)
        if (p.mastery.values.count { it.stage == Mastery.Stage.SOLID } >= 10) add(Achievement.SOLID_10)
        if (s.level.metrics.any { before.mastery[it]?.stage == Mastery.Stage.WEAK && p.mastery[it]?.stage != Mastery.Stage.WEAK }) add(Achievement.COMEBACK)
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

    /** Stesso giorno e stessa fascia ([DailyBand]): stesso livello per tutti. */
    fun dailySeed(date: Int, world: Int) = date * 32 + world
    fun dailyTier(world: Int) = minOf(6, 1 + world)
    fun dailyMetrics(world: Int): Set<Metric> = Metric.entries.filter { it.world <= world && !it.note }.toSet()

    fun dailyKind(date: Int, world: Int): GraphKind = when (Prng(date xor 0x5EED).int(5)) {
        3 -> if (world >= Metric.DIRECTED.world) GraphKind.DIRECTED else GraphKind.UNDIRECTED
        4 -> if (world >= Metric.BIPARTITE.world) GraphKind.BIPARTITE else GraphKind.UNDIRECTED
        else -> GraphKind.UNDIRECTED
    }

    /** Il livello del giorno: dal terzo mondo può essere anche un percorso, un attacco o una previsione. */
    fun dailyLevel(date: Int, world: Int): Level {
        val seed = dailySeed(date, world)
        val metrics = dailyMetrics(world)
        return special(Prng(date xor 0x2B7), metrics, chance = 0.35, seed, dailyTier(world))
            ?: Generator.generate(seed, dailyTier(world), metrics, dailyKind(date, world))
    }

    /** Il prossimo livello della serie. */
    /** Il ritmo della serie: un respiro, uno normale, uno facile, uno impegnativo. Uguale per tutti, così i record si confrontano. */
    private val RHYTHM = listOf(-2, 0, -3, 1)
    fun seriesStep(tier: Int, run: Int) = maxOf(0, tier + RHYTHM[run % RHYTHM.size])

    fun seriesLevel(run: Int, pool: Set<Metric>, seed: Int): Level {
        return (if (run < 2) null else special(Prng(seed xor 0x3C1), pool, chance = 0.4, seed, run)) ?: Generator.generate(seed, run, pool, seriesKind(run, pool, seed))
    }

    /** Un livello con il grafo dato, scelto tra i giochi e le ricette che usano solo misure note. */
    private fun special(rng: Prng, metrics: Set<Metric>, chance: Double, seed: Int, tier: Int): Level? {
        val plays = Generator.playsFor(metrics)
        // Una ricetta per mondo alla volta: i mondi con tante misure non devono dominare.
        val worlds = Scenarios.METRICS.filter { it in metrics && needs(it).all { m -> m in metrics } }.groupBy { it.world }.values.toList()
        // Più giochi si conoscono, più spesso compaiono.
        if (plays.size + worlds.size == 0 || !rng.chance(chance + minOf(0.3, worlds.size * 0.03))) return null
        val i = rng.int(plays.size + worlds.size)
        return if (i < plays.size) Generator.special(plays[i], seed, tier, metrics) else Scenarios.make(rng.pick(worlds[i - plays.size]), seed, minOf(tier, 6), metrics)
    }

    /** Altre misure che una ricetta nomina. */
    private fun needs(metric: Metric): List<Metric> = when (metric) {
        Metric.CONDUCTANCE -> listOf(Metric.PARTITION)
        Metric.FACTIONS, Metric.FRUSTRATION -> listOf(Metric.BALANCE)
        Metric.FEED -> listOf(Metric.BOUNDED_CONFIDENCE)
        Metric.COMPLEX, Metric.HOLES -> listOf(Metric.COMPLEX, Metric.FACES)
        Metric.FACES -> listOf(Metric.COMPLEX)
        Metric.MATRIX_READING, Metric.WALKS, Metric.LAPLACIAN -> listOf(Metric.ADJACENCY)
        Metric.BLOCK_FORM -> listOf(Metric.ADJACENCY, Metric.COMPONENTS)
        Metric.SPECTRAL -> listOf(Metric.LAPLACIAN)
        Metric.PING_PONG -> listOf(Metric.LABEL_PROPAGATION)
        Metric.LOUVAIN -> listOf(Metric.MODULARITY)
        Metric.MUTUAL_INFORMATION -> listOf(Metric.PARTITION, Metric.MODULARITY)
        Metric.THRESHOLD_NODE, Metric.THRESHOLD_PARITY, Metric.THRESHOLD_TIME, Metric.BLOCKED, Metric.COORDINATION -> listOf(Metric.THRESHOLD)
        Metric.INCIDENCE, Metric.LINE_GRAPH -> listOf(Metric.HYPEREDGE)
        Metric.TIMED_PATH, Metric.BEST_TIMED -> listOf(Metric.PATH)
        Metric.MATCHING, Metric.EVENTS, Metric.SMOOTHNESS -> listOf(Metric.MODULARITY)
        else -> emptyList()
    }

    /** Un livello per ripassare una misura; se il generatore non ci riesce, uno del viaggio. */
    fun reviewLevel(metric: Metric, pool: Set<Metric>, seed: Int): Level {
        if (metric in Scenarios.METRICS) return Scenarios.make(metric, seed, 2, pool)
        // "Il grafo è bipartito" non si genera: con gli insiemi già dati sarebbe sempre vero.
        if (metric != Metric.BIPARTITE) for (k in 0 until 4)
            runCatching { Generator.generate(seed + k, 2, pool, Generator.kindFor(metric), focus = metric) }.getOrNull()
                ?.takeIf { metric in it.metrics }?.let { return it }
        return Content.levels.filter { metric in it.metrics }.minBy { it.metrics.size }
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
