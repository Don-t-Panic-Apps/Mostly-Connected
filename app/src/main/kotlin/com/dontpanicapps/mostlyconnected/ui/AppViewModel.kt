package com.dontpanicapps.mostlyconnected.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dontpanicapps.mostlyconnected.ads.AdsGateway
import com.dontpanicapps.mostlyconnected.ads.NoAds
import com.dontpanicapps.mostlyconnected.audio.Cue
import com.dontpanicapps.mostlyconnected.audio.Feedback
import com.dontpanicapps.mostlyconnected.audio.SilentFeedback
import com.dontpanicapps.mostlyconnected.content.Content
import com.dontpanicapps.mostlyconnected.data.Store
import com.dontpanicapps.mostlyconnected.engine.Graph
import com.dontpanicapps.mostlyconnected.engine.Edge
import com.dontpanicapps.mostlyconnected.engine.GraphKind
import com.dontpanicapps.mostlyconnected.engine.Level
import com.dontpanicapps.mostlyconnected.engine.Metric
import com.dontpanicapps.mostlyconnected.engine.Play
import com.dontpanicapps.mostlyconnected.engine.Puzzle
import com.dontpanicapps.mostlyconnected.engine.Shape
import com.dontpanicapps.mostlyconnected.game.Workshop
import com.dontpanicapps.mostlyconnected.game.Splitter
import com.dontpanicapps.mostlyconnected.game.Unlock
import com.dontpanicapps.mostlyconnected.game.LabTool
import com.dontpanicapps.mostlyconnected.game.Bench
import com.dontpanicapps.mostlyconnected.game.Achievement
import com.dontpanicapps.mostlyconnected.game.Avatar
import com.dontpanicapps.mostlyconnected.game.Challenges
import com.dontpanicapps.mostlyconnected.game.Calculator
import com.dontpanicapps.mostlyconnected.game.Coach
import com.dontpanicapps.mostlyconnected.game.Game
import com.dontpanicapps.mostlyconnected.game.GameState
import com.dontpanicapps.mostlyconnected.game.Grade
import com.dontpanicapps.mostlyconnected.game.Hint
import com.dontpanicapps.mostlyconnected.game.Question
import com.dontpanicapps.mostlyconnected.game.Quiz
import com.dontpanicapps.mostlyconnected.game.Study
import com.dontpanicapps.mostlyconnected.game.Layout
import com.dontpanicapps.mostlyconnected.game.Mode
import com.dontpanicapps.mostlyconnected.game.Move
import com.dontpanicapps.mostlyconnected.game.Outcome
import com.dontpanicapps.mostlyconnected.game.Point
import com.dontpanicapps.mostlyconnected.game.Profile
import com.dontpanicapps.mostlyconnected.game.Points
import com.dontpanicapps.mostlyconnected.game.Progress
import com.dontpanicapps.mostlyconnected.game.Scoring
import com.dontpanicapps.mostlyconnected.game.Settings
import com.dontpanicapps.mostlyconnected.game.Status
import com.dontpanicapps.mostlyconnected.online.Board
import com.dontpanicapps.mostlyconnected.online.Entry
import com.dontpanicapps.mostlyconnected.online.Leaderboards
import com.dontpanicapps.mostlyconnected.online.NoLeaderboards
import com.dontpanicapps.mostlyconnected.online.Span
import com.dontpanicapps.mostlyconnected.online.scores
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.ZonedDateTime
import kotlin.random.Random

/** Il giorno della sfida cambia quando si azzerano le classifiche giornaliere di Play Giochi. */
val DayZone: ZoneOffset = ZoneOffset.ofHours(-7)

/** A che ora locale arriva la prossima sfida. */
fun nextDailyTime(now: ZonedDateTime = ZonedDateTime.now(), zone: ZoneId = ZoneId.systemDefault()): String =
    now.withZoneSameInstant(DayZone).toLocalDate().plusDays(1).atStartOfDay(DayZone).withZoneSameInstant(zone).let { "%d:%02d".format(it.hour, it.minute) }

enum class Tab { HOME, JOURNEY, LAB, NOTEBOOK }

sealed interface Screen {
    data object Tabs : Screen
    data object Play : Screen
    data object Card : Screen
    data object SettingsPage : Screen
    data object ProfilePage : Screen
    data class BoardsPage(val fromProfile: Boolean) : Screen
    data class MetricPage(val metric: Metric) : Screen
    data class Cards(val deck: List<Metric>, val start: Int = 0) : Screen
    data object Study : Screen
}

/** Frasi brevi sotto la tavola. */
sealed interface Message {
    data object Start : Message
    data object OverBudget : Message
    data object SameSide : Message
    data class Refused(val why: Puzzle.Refusal) : Message
    data class Wrong(val count: Int, val left: Int) : Message
    data object Probing : Message
    data class Hinting(val hint: Hint) : Message
    data object AllGood : Message
    data object Solution : Message
}

/** Le parti del quaderno. */
enum class Section { METRICS, CARDS, AWARDS }

/** Le tre classifiche mostrate; quella della sfida dipende dalla fascia del giocatore. */
enum class Ranking { POINTS, DAILY, SERIES }

enum class BoardStatus { UNAVAILABLE, SIGNED_OUT, LOADING, READY, FAILED }

data class BoardState(
    val ranking: Ranking = Ranking.POINTS,
    val span: Span = Span.ALL,
    val status: BoardStatus = BoardStatus.UNAVAILABLE,
    val entries: List<Entry> = emptyList(),
    /** L'accesso richiesto dal giocatore non è riuscito. */
    val refused: Boolean = false,
    /** Il nome di Play Giochi, proposto dopo l'accesso a chi non ne ha scelto uno. */
    val proposedName: String? = null,
)

enum class CardOrigin { LEVEL_START, LEVEL_HELP, NOTEBOOK }

data class CardState(
    val metric: Metric,
    val edges: List<Edge>,
    val positions: List<Point>,
    val origin: CardOrigin,
    val queue: List<Metric> = emptyList(),
    val picked: Int = 0,
    /** Nelle schede con il grafo dato: le mosse seguono le regole della partita. */
    val game: GameState? = null,
)

data class LabState(
    val shape: Shape,
    val edges: List<Edge> = emptyList(),
    val positions: List<Point> = Layout.initial(shape),
    val picked: Int = 0,
    val undo: List<List<Edge>> = emptyList(),
    val bench: Bench = Bench(),
) {
    /** Il tocco agisce sul nodo invece di iniziare un arco. */
    val acts get() = bench.tool != LabTool.MEASURES && bench.tool != LabTool.MATRICES && !bench.drawing
}

/** Una sessione di ripasso. La prima scheda di [queue] è quella in corso. */
data class StudyState(
    val queue: List<Metric> = emptyList(),
    val done: Int = 0,
    val day: Int = 0,
    /** La domanda del quiz; nulla se si gira la scheda. */
    val question: Question? = null,
    /** L'opzione scelta, da zero; −1 se non si è ancora risposto. */
    val picked: Int = -1,
    /** La scheda è girata. */
    val shown: Boolean = false,
)

data class UiState(
    val loaded: Boolean = false,
    val progress: Progress = Progress(),
    val tab: Tab = Tab.HOME,
    val screen: Screen = Screen.Tabs,
    val game: GameState? = null,
    /** Nodo già toccato, in attesa del secondo. */
    val picked: Int = 0,
    val message: Message? = null,
    val outcome: Outcome? = null,
    /** La calcolatrice: null se è chiusa. [sums] ricorda il conto anche da chiusa. */
    val calculating: Boolean = false,
    val sums: Calculator = Calculator(),
    /** Si sta leggendo come funziona la calcolatrice: il tempo si ferma. */
    val explaining: Boolean = false,
    /** Sblocchi da annunciare fuori dalla schermata del risultato. */
    val news: List<Unlock> = emptyList(),
    val resultVisible: Boolean = false,
    val busy: Boolean = false,
    val card: CardState? = null,
    val lab: LabState = LabState(Shape(6), listOf(Edge(1, 2), Edge(2, 3), Edge(1, 3), Edge(3, 4), Edge(4, 5))),
    val today: Int = 0,
    val section: Section = Section.METRICS,
    val study: StudyState = StudyState(),
    val board: BoardState = BoardState(),
    /** Le classifiche sono configurate in questa versione dell'app. */
    val ranked: Boolean = false,
    /** Animazione di apertura: solo all'avvio, mai se c'è una partita da riprendere. */
    val opening: Boolean = false,
)

class AppViewModel(
    private val store: Store,
    private val feedback: Feedback = SilentFeedback,
    private val ads: AdsGateway = NoAds,
    private val leaderboards: Leaderboards = NoLeaderboards,
    private val background: CoroutineDispatcher = Dispatchers.Default,
    private val date: () -> LocalDate = { LocalDate.now(DayZone) },
    opening: Boolean = false,
    private val clock: () -> Long = System::currentTimeMillis,
) : ViewModel() {
    private val _state = MutableStateFlow(UiState(today = today(), opening = opening, ranked = leaderboards.available))
    val state: StateFlow<UiState> = _state.asStateFlow()

    private var nextSeries: Pair<Int, Deferred<Level>>? = null

    init {
        viewModelScope.launch {
            val (progress, game) = store.load()
            _state.update {
                if (game != null && game.playing) it.copy(loaded = true, opening = false, progress = progress, game = game, screen = Screen.Play, tab = tabOf(game.mode))
                else it.copy(loaded = true, progress = progress)
            }
            if (progress.settings.online && leaderboards.available) leaderboards.start()
        }
    }

    private fun today() = date().let { it.year * 10000 + it.monthValue * 100 + it.dayOfMonth }
    private fun tabOf(mode: Mode) = if (mode == Mode.CAMPAIGN) Tab.JOURNEY else Tab.HOME

    private fun cue(c: Cue) = _state.value.progress.settings.let { feedback.play(c, it.sound, it.haptics) }

    // --- Navigazione ------------------------------------------------------------------------

    fun endOpening() = _state.update { it.copy(opening = false) }
    fun openTab(tab: Tab) { if (tab != _state.value.tab) leave(_state.value); _state.update { it.copy(tab = tab, today = today()) } }
    fun openSettings() = _state.update { it.copy(screen = Screen.SettingsPage) }
    fun openSection(s: Section) { leave(_state.value); _state.update { it.copy(section = s) } }

    /** Uscendo da una pagina, le sue novità sono state viste. */
    private fun leave(s: UiState) {
        val prefix = when {
            s.screen == Screen.SettingsPage -> Unlock.STYLE
            s.tab == Tab.JOURNEY -> Unlock.WORLD
            s.tab == Tab.LAB -> Unlock.TOOL
            s.tab == Tab.HOME -> Unlock.MODE
            s.section == Section.CARDS -> Unlock.CARD
            else -> Unlock.AWARD.takeIf { s.section == Section.AWARDS } ?: return
        }
        if (s.progress.hasFresh(prefix)) updateProgress { it.seen(prefix) }
    }

    /** Una scheda sfogliata non è più nuova. */
    fun cardShown(m: Metric) = Unlock.Card(m).key.let { key -> if (key in _state.value.progress.fresh) updateProgress { it.copy(fresh = it.fresh - key) } }

    fun newsSeen() = _state.update { it.copy(news = emptyList()) }

    /** Porta dove si trova la novità. Durante una partita chiude soltanto l'avviso. */
    fun openNews(u: Unlock) {
        newsSeen()
        if (_state.value.screen == Screen.Play) return
        when (u) {
            is Unlock.World -> goTo(Tab.JOURNEY)
            is Unlock.Tool -> { goTo(Tab.LAB); labTool(u.tool) }
            is Unlock.Card -> browseCards(u.metric)
            Unlock.Daily, Unlock.Series -> goTo(Tab.HOME)
            is Unlock.Look, is Unlock.Board -> openSettings()
            is Unlock.Award -> { goTo(Tab.NOTEBOOK); openSection(Section.AWARDS) }
        }
    }

    private fun goTo(tab: Tab) { openTab(tab); _state.update { it.copy(screen = Screen.Tabs) } }

    /** Tutte le schede note, a partire da [first]. */
    fun browseCards(first: Metric? = null) = _state.update { s ->
        val deck = Metric.entries.filter { it in s.progress.pool }
        if (deck.isEmpty()) s else s.copy(screen = Screen.Cards(deck, deck.indexOf(first).coerceAtLeast(0)))
    }

    // --- Ripasso delle schede ---------------------------------------------------------------

    /** I giorni del ripasso sono quelli del telefono. */
    private fun studyDay() = date().toEpochDay().toInt()
    fun studyWaiting(): Int = Study.queue(_state.value.progress, studyDay()).size

    /** Apre il ripasso di oggi. Con [extra] si continua anche se nulla è in scadenza. */
    fun study(extra: Boolean = false) {
        val day = studyDay()
        val p = _state.value.progress
        val queue = Study.queue(p, day).ifEmpty { if (extra) Study.extra(p, day) else emptyList() }
        _state.update { it.copy(screen = Screen.Study, study = asked(StudyState(queue, day = day), it.progress)) }
    }

    /** Prepara la domanda per la prima scheda della coda. */
    private fun asked(s: StudyState, p: Progress): StudyState {
        val m = s.queue.firstOrNull() ?: return s.copy(question = null, picked = -1, shown = false)
        val seed = s.day * 7 + (p.memory[m]?.reps ?: 0)
        return s.copy(question = if (p.settings.quiz) Quiz.question(m, p.pool, Content.flashcards(language()), seed, cardTitle) else null, picked = -1, shown = false)
    }

    /** I titoli delle schede e la lingua dei testi li conosce solo l'interfaccia. */
    var cardTitle: (Metric) -> String = { "" }
    var language: () -> String = { "it" }

    fun studyMode(quiz: Boolean) {
        cue(Cue.TAP)
        settings { it.copy(quiz = quiz) }
        _state.update { it.copy(study = asked(it.study, it.progress)) }
    }

    fun answerQuiz(option: Int) {
        val s = _state.value.study
        if (s.question == null || s.picked >= 0) return
        cue(if (option == s.question.right) Cue.LINK else Cue.BLOCKED)
        _state.update { it.copy(study = s.copy(picked = option)) }
    }

    fun showAnswer() { cue(Cue.TAP); _state.update { it.copy(study = it.study.copy(shown = true)) } }

    /** Il voto decide quando la scheda torna. Quelle dimenticate tornano in fondo alla sessione. */
    fun grade(g: Grade) {
        val s = _state.value.study
        val m = s.queue.firstOrNull() ?: return
        if (s.question != null && s.picked < 0 || s.question == null && !s.shown) return
        updateProgress { it.studied(m, g, s.day) }
        cardShown(m)
        _state.update { it.copy(study = asked(s.copy(queue = s.queue.drop(1) + if (g == Grade.AGAIN) listOf(m) else emptyList(), done = s.done + if (g == Grade.AGAIN) 0 else 1), it.progress)) }
    }

    fun openMetric(m: Metric) = _state.update { it.copy(screen = Screen.MetricPage(m)) }

    fun openProfile() = _state.update { it.copy(screen = Screen.ProfilePage) }
    fun rename(name: String) = updateProgress { it.copy(profile = it.profile.copy(name = Profile.clean(name))) }
    fun avatar(a: Avatar) = updateProgress { it.copy(profile = it.profile.copy(avatar = a)) }

    // --- Classifiche ------------------------------------------------------------------------

    fun openBoards(fromProfile: Boolean = false) {
        _state.update { it.copy(screen = Screen.BoardsPage(fromProfile), today = today()) }
        loadBoard()
    }

    /** Ogni classifica ha solo i periodi che dicono qualcosa: oggi conta per la sfida, sempre per punti e serie. */
    fun spans(r: Ranking) = if (r == Ranking.DAILY) listOf(Span.TODAY, Span.WEEK) else listOf(Span.ALL, Span.WEEK)

    fun showBoard(ranking: Ranking, span: Span = spans(ranking).first()) {
        _state.update { it.copy(board = it.board.copy(ranking = ranking, span = span)) }
        loadBoard()
    }

    private fun boardOf(s: UiState) = when (s.board.ranking) {
        Ranking.POINTS -> Board.POINTS
        Ranking.SERIES -> Board.SERIES
        Ranking.DAILY -> Board.of(s.progress.band(s.today))
    }

    private fun setBoard(change: (BoardState) -> BoardState) = _state.update { it.copy(board = change(it.board)) }

    fun loadBoard() {
        val s = _state.value
        if (!leaderboards.available) return setBoard { it.copy(status = BoardStatus.UNAVAILABLE) }
        if (!s.progress.settings.online) return setBoard { it.copy(status = BoardStatus.SIGNED_OUT) }
        setBoard { it.copy(status = BoardStatus.LOADING, entries = emptyList()) }
        viewModelScope.launch {
            if (!leaderboards.connected()) return@launch setBoard { it.copy(status = BoardStatus.SIGNED_OUT) }
            submitScores()
            val rows = leaderboards.load(boardOf(s), s.board.span)
            // Nel frattempo il giocatore può aver scelto un'altra classifica.
            setBoard {
                if (it.ranking != s.board.ranking || it.span != s.board.span) it
                else it.copy(status = if (rows == null) BoardStatus.FAILED else BoardStatus.READY, entries = rows.orEmpty())
            }
        }
    }

    fun joinBoards() {
        setBoard { it.copy(status = BoardStatus.LOADING, refused = false) }
        viewModelScope.launch {
            if (leaderboards.connect()) {
                settings { it.copy(online = true) }
                loadBoard()
                if (_state.value.progress.profile.name.isBlank()) {
                    val name = leaderboards.playerName()?.let(Profile::clean)?.trim()?.takeIf { it.isNotEmpty() }
                    setBoard { it.copy(proposedName = name) }
                }
            } else setBoard { it.copy(status = BoardStatus.SIGNED_OUT, refused = true) }
        }
    }

    fun answerName(use: Boolean) {
        val name = _state.value.board.proposedName
        if (use && name != null) rename(name)
        setBoard { it.copy(proposedName = null) }
    }

    fun leaveBoards() {
        setBoard { it.copy(proposedName = null) }
        settings { it.copy(online = false) }
        loadBoard()
    }

    fun openBoardOutside() = leaderboards.open(boardOf(_state.value))

    private fun submitScores() {
        val s = _state.value
        if (s.progress.settings.online && leaderboards.available) leaderboards.submit(scores(s.progress, today()))
    }

    /** Tasto indietro. Falso se deve occuparsene il sistema. */
    fun back(): Boolean {
        val s = _state.value
        when (val screen = s.screen) {
            Screen.Tabs -> if (s.tab == Tab.HOME) return false else openTab(Tab.HOME)
            Screen.Card -> closeCard()
            Screen.Play -> leaveGame()
            is Screen.BoardsPage -> _state.update { it.copy(screen = if (screen.fromProfile) Screen.ProfilePage else Screen.Tabs) }
            Screen.SettingsPage -> { leave(s); _state.update { it.copy(screen = Screen.Tabs) } }
            Screen.ProfilePage, is Screen.MetricPage, is Screen.Cards, Screen.Study -> _state.update { it.copy(screen = Screen.Tabs) }
        }
        return true
    }

    fun leaveGame() {
        val g = _state.value.game
        // Uscire da una serie a metà livello la conclude, altrimenti si potrebbe scegliere il livello.
        if (g != null && g.playing && g.mode == Mode.SERIES) updateProgress { it.seriesEnded() }
        // La sfida invece resta aperta: chi rientra ritrova la rete, le verifiche usate e il tempo che intanto è passato.
        if (g != null && g.mode == Mode.DAILY && g.playing) updateProgress { it.copy(openDaily = Game.tick(g, 0.0, clock())) }
        _state.update { it.copy(screen = Screen.Tabs, tab = it.game?.mode?.let(::tabOf) ?: it.tab, game = null, outcome = null, resultVisible = false, message = null, picked = 0, busy = false, today = today()) }
        saveGame(null)
    }

    // --- Avvio delle partite ----------------------------------------------------------------

    fun play(levelId: String) {
        val level = Content.level(levelId) ?: return
        if (!_state.value.progress.isOpen(levelId)) return
        start(Game.campaign(level))
        val fresh = level.metrics.filter { it !in _state.value.progress.seen }.sortedBy { it.ordinal }
        if (fresh.isNotEmpty()) openCard(fresh.first(), CardOrigin.LEVEL_START, fresh.drop(1))
    }

    fun playCurrent() = play(_state.value.progress.current ?: Content.levels.first().id)

    /** Dopo una vittoria in campagna: è l'unico punto in cui può comparire la pubblicità. */
    fun playNext() {
        val id = _state.value.game?.level?.id ?: return
        val next = Content.next(id)?.takeIf { _state.value.progress.isOpen(it.id) } ?: return leaveGame()
        if (!ads.removed && _state.value.progress.stars.size >= AdsGateway.FIRST_LEVEL) ads.betweenLevels()
        play(next.id)
    }

    fun retry() {
        val g = _state.value.game ?: return
        when (g.mode) {
            Mode.CAMPAIGN -> start(Game.campaign(g.level))
            Mode.SERIES -> playSeries()
            Mode.DAILY -> start(Game.daily(g.level, g.tag, clock()))
            Mode.REVIEW -> start(Game.review(g.level))
        }
    }

    fun playSeries() {
        val p = _state.value.progress
        if (!p.seriesOpen) return
        generate {
            val ready = nextSeries?.takeIf { it.first == p.seriesRun }?.second ?: seriesLevel(Challenges.seriesStep(p.seriesTier, p.seriesRun), p.pool)
            nextSeries = null
            Game.series(ready.await(), p.seriesRun, Points.series(Challenges.seriesStep(p.seriesTier, p.seriesRun)))
        }
    }

    private fun seriesLevel(tier: Int, pool: Set<Metric>): Deferred<Level> = viewModelScope.async(background) {
        val seed = Random.nextInt()
        Challenges.seriesLevel(tier, pool, seed)
    }

    fun playDaily() {
        val p = _state.value.progress
        if (!p.dailyOpen) return
        val day = today()
        val left = p.openDaily
        if (left != null) updateProgress { it.copy(openDaily = null) }
        if (left?.tag == day) {
            start(left)
            return tick(0.0)
        }
        val world = p.band(day).world
        generate {
            val level = withContext(background) { Challenges.dailyLevel(day, world) }
            Game.daily(level, day, clock())
        }
    }

    fun playReview(metric: Metric) {
        val pool = _state.value.progress.pool + metric
        generate {
            Game.review(withContext(background) { Challenges.reviewLevel(metric, pool, Random.nextInt()) })
        }
    }

    private fun generate(block: suspend () -> GameState) {
        if (_state.value.busy) return
        _state.update { it.copy(busy = true) }
        viewModelScope.launch {
            val game = block()
            if (_state.value.busy) start(game)
        }
    }

    private fun start(game: GameState) {
        _state.update { it.copy(calculating = false, sums = Calculator()) }
        _state.update {
            it.copy(screen = Screen.Play, game = game, picked = 0, message = Message.Start, outcome = null, resultVisible = false, busy = false)
        }
        saveGame(game)
    }

    // --- Partita ----------------------------------------------------------------------------

    private fun game(change: (GameState) -> GameState) {
        val before = _state.value.game ?: return
        val after = change(before)
        if (after == before) return
        _state.update { it.copy(game = after) }
        if (before.playing && !after.playing) finish(after)
        else if (after.edges != before.edges || after.marks != before.marks || after.attemptsLeft != before.attemptsLeft || after.probe != before.probe) saveGame(after)
    }

    fun tapNode(node: Int) {
        val s = _state.value
        val g = s.game?.takeIf { it.playing } ?: return
        if (Game.oneTap(g.level)) return act(Game.touch(g, node))
        when (s.picked) {
            0 -> { cue(Cue.TAP); _state.update { it.copy(picked = node) } }
            node -> _state.update { it.copy(picked = 0) }
            else -> link(s.picked, node)
        }
    }

    fun link(a: Int, b: Int) {
        val g = _state.value.game ?: return
        if (g.play != Play.BUILD) return act(Game.pair(g, a, b))
        val (next, move) = Game.toggle(g, a, b)
        _state.update {
            it.copy(
                picked = 0,
                message = when (move) {
                    Move.OVER_BUDGET -> Message.OverBudget
                    Move.SAME_SIDE -> Message.SameSide
                    Move.NONE -> it.message
                    else -> null
                },
            )
        }
        when (move) {
            Move.LINKED -> cue(Cue.LINK)
            Move.UNLINKED -> cue(Cue.UNLINK)
            Move.OVER_BUDGET, Move.SAME_SIDE -> cue(Cue.BLOCKED)
            else -> Unit
        }
        game { next }
    }

    /** Esito di una mossa nei giochi con il grafo dato. */
    private fun act(result: Triple<GameState, Move, Puzzle.Refusal?>) {
        val (next, move, why) = result
        _state.update { it.copy(picked = 0, message = if (why != null) Message.Refused(why) else if (move == Move.NONE) it.message else null) }
        when (move) {
            Move.DONE -> cue(Cue.LINK)
            Move.UNDONE -> cue(Cue.UNLINK)
            Move.REFUSED -> cue(Cue.BLOCKED)
            else -> Unit
        }
        game { next }
    }

    fun cell(row: Int, col: Int) { cue(Cue.TAP); game { Game.cell(it, row, col) } }
    fun answer(value: Int) { cue(Cue.TAP); game { Game.answer(it, value) } }

    /** Il primo tocco sceglie un nodo, il secondo lo scambia. */
    fun head(node: Int) {
        val first = _state.value.picked
        cue(Cue.TAP)
        if (first == 0) return _state.update { it.copy(picked = node) }
        _state.update { it.copy(picked = 0) }
        if (first != node) game { Game.swap(it, first, node) }
    }

    fun activate(set: Int) = game { Game.activate(it, set) }
    fun moveNode(node: Int, to: Point) = game { Game.move(it, node, to) }
    fun arrange() = game { Game.arrange(it) }
    fun undo() { dismiss(); game { Game.undo(it) } }
    fun redo() { dismiss(); game { Game.redo(it) } }
    fun clear() { dismiss(); game { Game.clear(it) } }
    fun select(index: Int) = game { Game.select(it, index) }
    fun tick(seconds: Double) {
        val s = _state.value
        // La prima volta che serve un conto si spiega la calcolatrice, quando il livello è davvero in vista.
        // Nella sfida no: il tempo non si ferma mai.
        if (s.game?.mode != Mode.DAILY && !s.progress.calculatorSeen && !s.explaining && s.screen == Screen.Play && s.game?.playing == true && Calculator.helps(s.game.level)) explainCalculator()
        if (!_state.value.explaining || s.game?.mode == Mode.DAILY) game { Game.tick(it, seconds, clock()) }
    }

    // --- Calcolatrice -----------------------------------------------------------------------

    fun explainCalculator() = _state.update { it.copy(explaining = true) }
    fun calculatorExplained(open: Boolean) {
        _state.update { it.copy(explaining = false, calculating = open || it.calculating) }
        if (!_state.value.progress.calculatorSeen) updateProgress { it.copy(calculatorSeen = true) }
    }
    fun calculator(open: Boolean) { cue(Cue.TAP); _state.update { it.copy(calculating = open) } }
    fun press(key: Char) { cue(Cue.TAP); _state.update { it.copy(sums = it.sums.press(key)) } }
    fun insert(number: Int) { cue(Cue.TAP); _state.update { it.copy(sums = it.sums.insert(number)) } }

    // --- Suggerimenti -----------------------------------------------------------------------

    /** Il mondo a cui si contano i suggerimenti; 0 fuori dal viaggio. */
    private fun hintWorld(g: GameState) = if (g.mode == Mode.CAMPAIGN) Content.worldOf(g.level.id) else 0
    fun hintsLeft(): Int = _state.value.let { s -> s.game?.let { s.progress.hintsLeft(today(), hintWorld(it)) } ?: 0 }

    private fun dismiss() = _state.update { it.copy(message = null, picked = 0) }

    fun probe() {
        _state.update { it.copy(message = Message.Probing) }
        game { Game.probe(it) }
    }

    fun hint() {
        val g = _state.value.game?.takeIf { it.playing } ?: return
        if (hintsLeft() == 0) return
        viewModelScope.launch {
            val h = withContext(background) { Coach.nextHint(g) }
            // Il grafo può essere cambiato mentre il risolutore lavorava.
            if (_state.value.game?.let { it.edges != g.edges || it.marks != g.marks } != false) return@launch
            _state.update { it.copy(message = h?.let(Message::Hinting) ?: Message.AllGood) }
            // "Tutto a posto" non è un suggerimento: non si conta.
            if (h != null) {
                game { Game.hint(it, h) }
                updateProgress { it.hintUsed(today(), hintWorld(g)) }
            }
        }
    }

    fun verify() {
        _state.update { it.copy(picked = 0) }
        game { Game.verify(it) }
        val g = _state.value.game ?: return
        if (g.playing) {
            cue(Cue.FAIL)
            _state.update { it.copy(message = Message.Wrong(g.checks.orEmpty().count { c -> !c.ok }, g.attemptsLeft)) }
        }
    }

    private fun finish(g: GameState) {
        val (progress, outcome) = Scoring.record(_state.value.progress, g)
        cue(if (g.status == Status.WON) Cue.WIN else Cue.FAIL)
        // Gli sblocchi di una partita si leggono nel risultato.
        updateProgress(announce = false) { progress }
        _state.update { it.copy(
                // Un avviso non ancora sparito passa nel risultato, così non ricompare dopo.
                outcome = outcome.copy(news = (outcome.news + it.news.filter { u -> u !is Unlock.Award }).distinct()),
                news = emptyList(), resultVisible = true, message = null, picked = 0,
            )
        }
        saveGame(null)
        submitScores()
        if (g.mode == Mode.SERIES && g.status == Status.WON)
            nextSeries = progress.seriesRun to seriesLevel(Challenges.seriesStep(progress.seriesTier, progress.seriesRun), progress.pool)
    }

    fun showResult(visible: Boolean) = _state.update { it.copy(resultVisible = visible) }

    fun reveal() {
        game { Game.reveal(it) }
        _state.update { it.copy(resultVisible = false, message = Message.Solution) }
    }

    // --- Schede -----------------------------------------------------------------------------

    fun openCard(metric: Metric, origin: CardOrigin, queue: List<Metric> = emptyList()) {
        val t = Content.tutorials.getValue(metric)
        _state.update {
            val game = t.level?.let(Game::review)
            it.copy(screen = Screen.Card, card = CardState(metric, t.edges, game?.positions ?: Layout.initial(t.shape), origin, queue, game = game))
        }
    }

    fun cardTap(node: Int) {
        val c = _state.value.card ?: return
        if (c.game != null && Game.oneTap(c.game.level)) return cardAct(c, Game.touch(c.game, node))
        when (c.picked) {
            0 -> _state.update { it.copy(card = c.copy(picked = node)) }
            node -> _state.update { it.copy(card = c.copy(picked = 0)) }
            else -> cardLink(c.picked, node)
        }
    }

    fun cardLink(a: Int, b: Int) {
        val c = _state.value.card ?: return
        if (c.game != null) return cardAct(c, Game.pair(c.game, a, b))
        val shape = Content.tutorials.getValue(c.metric).shape
        if (!shape.allows(a, b)) {
            cue(Cue.BLOCKED)
            _state.update { it.copy(card = c.copy(picked = 0)) }
            return
        }
        val e = shape.edge(a, b)
        val adding = e !in c.edges
        cue(if (adding) Cue.LINK else Cue.UNLINK)
        _state.update { it.copy(card = c.copy(edges = if (adding) c.edges + e else c.edges - e, picked = 0)) }
    }

    private fun cardAct(c: CardState, result: Triple<GameState, Move, Puzzle.Refusal?>) {
        cue(when (result.second) { Move.DONE -> Cue.LINK; Move.UNDONE -> Cue.UNLINK; else -> Cue.BLOCKED })
        _state.update { it.copy(card = c.copy(game = result.first, picked = 0)) }
    }

    fun cardCell(row: Int, col: Int) = cardGame { Game.cell(it, row, col) }
    fun cardAnswer(value: Int) = cardGame { Game.answer(it, value) }
    fun cardHead(node: Int) {
        val c = _state.value.card ?: return
        if (c.picked == 0 || c.picked == node) { cue(Cue.TAP); _state.update { it.copy(card = c.copy(picked = if (c.picked == 0) node else 0)) } }
        else cardGame { Game.swap(it, c.picked, node) }
    }

    private fun cardGame(change: (GameState) -> GameState) {
        cue(Cue.TAP)
        _state.update { s -> s.copy(card = s.card?.let { it.copy(game = it.game?.let(change), picked = 0) }) }
    }

    fun cardUndo() = _state.update { s -> s.copy(card = s.card?.let { it.copy(game = it.game?.let(Game::undo), picked = 0) }) }
    fun cardSet(set: Int) = _state.update { s -> s.copy(card = s.card?.let { it.copy(game = it.game?.let { g -> Game.activate(g, set) }) }) }

    fun cardMove(node: Int, to: Point) = _state.update { s ->
        val c = s.card ?: return@update s
        s.copy(card = c.copy(positions = c.positions.moved(node, to)))
    }

    /** Chiude la scheda: passa alla successiva, al livello o al quaderno. */
    fun closeCard() {
        val c = _state.value.card ?: return
        updateProgress { it.copy(seen = it.seen + c.metric) }
        if (c.queue.isNotEmpty()) return openCard(c.queue.first(), c.origin, c.queue.drop(1))
        _state.update {
            it.copy(card = null, screen = if (c.origin == CardOrigin.NOTEBOOK) Screen.MetricPage(c.metric) else Screen.Play)
        }
    }

    // --- Laboratorio ------------------------------------------------------------------------

    private fun lab(change: (LabState) -> LabState) = _state.update { s -> s.copy(lab = change(s.lab).let { it.copy(bench = Workshop.fit(it.shape.n, it.edges, it.bench)) }) }

    /** Cambia modalità. Fuori da misure e matrici si lavora su reti non dirette. */
    fun labTool(tool: LabTool) {
        if (!tool.isOpen(_state.value.progress)) return
        if (tool != LabTool.MEASURES && tool != LabTool.MATRICES && _state.value.lab.shape.kind != GraphKind.UNDIRECTED) labShape(GraphKind.UNDIRECTED, _state.value.lab.shape.n)
        lab { it.copy(picked = 0, bench = it.bench.copy(tool = tool, drawing = false)) }
        updateProgress {
            val next = it.copy(tools = it.tools + tool)
            if (next.tools.size == LabTool.entries.size) next.copy(achievements = next.achievements + Achievement.EXPLORER) else next
        }
    }

    fun labBench(change: (Bench) -> Bench) { cue(Cue.TAP); lab { it.copy(bench = change(it.bench)) } }
    fun labSplit(how: Splitter) = labBench { b -> b.copy(groups = _state.value.lab.let { Workshop.split(Graph(it.shape, it.edges), how) }) }
    fun labFollow() = labBench { b -> b.copy(opinions = _state.value.lab.let { Workshop.follow(Graph(it.shape, it.edges), Workshop.opinions(it.shape.n, b)) }) }
    fun labTimes() = labBench { b -> b.copy(times = Workshop.shuffle(_state.value.lab.edges) { kotlin.random.Random.nextInt(9) }) }

    fun labShape(kind: GraphKind, n: Int) = lab {
        val size = n.coerceIn(3, 10)
        val shape = when (kind) {
            GraphKind.UNDIRECTED -> Shape(size, typeB = if (it.shape.typeB.isEmpty()) emptySet() else secondHalf(size))
            GraphKind.DIRECTED -> Shape(size, directed = true)
            GraphKind.BIPARTITE -> Shape(size, sideA = (1..(size + 1) / 2).toSet())
        }
        val kept = it.edges.filter { e -> shape.allows(e.u, e.v) }.map { e -> shape.edge(e.u, e.v) }.distinct()
        LabState(shape, kept, bench = it.bench)
    }

    private fun secondHalf(n: Int) = (n / 2 + 1..n).toSet()

    /** Divide i nodi in due tipi, o li rende di nuovo uguali. */
    fun labTypes(on: Boolean) = lab { it.copy(shape = it.shape.copy(typeB = if (on) secondHalf(it.shape.n) else emptySet())) }

    fun labTap(node: Int) {
        val l = _state.value.lab
        // Dove si agisce sugli archi, i nodi servono a indicarli: un estremo, poi l'altro.
        if (l.acts && !l.bench.tool.onEdges) { cue(Cue.TAP); return lab { it.copy(bench = Workshop.touch(it.shape.n, it.bench, node)) } }
        when (l.picked) {
            0 -> { cue(Cue.TAP); lab { it.copy(picked = node) } }
            node -> lab { it.copy(picked = 0) }
            else -> labLink(l.picked, node)
        }
    }

    fun labLink(a: Int, b: Int) {
        val l = _state.value.lab
        if (!l.shape.allows(a, b)) return cue(Cue.BLOCKED).also { lab { it.copy(picked = b) } }
        val e = l.shape.edge(a, b)
        // Dove gli archi hanno un segno o uno strato, toccarli li cambia invece di toglierli.
        if (l.acts && e in l.edges) Workshop.touchEdge(l.bench, e)?.let { next -> cue(Cue.TAP); return lab { it.copy(bench = next, picked = 0) } }
        val adding = e !in l.edges
        cue(if (adding) Cue.LINK else Cue.UNLINK)
        lab { it.copy(edges = if (adding) it.edges + e else it.edges - e, picked = 0, undo = it.undo + listOf(it.edges)) }
    }

    fun labMove(node: Int, to: Point) = lab { it.copy(positions = it.positions.moved(node, to)) }
    fun labArrange() = lab { it.copy(positions = Layout.arrange(it.shape, it.edges)) }
    fun labClear() = lab { it.copy(edges = emptyList(), undo = it.undo + listOf(it.edges)) }
    fun labUndo() = lab { l -> l.undo.lastOrNull()?.let { l.copy(edges = it, undo = l.undo.dropLast(1)) } ?: l }
    fun labRandom() = lab {
        val all = it.shape.allowedEdges.shuffled()
        val edges = all.take((it.shape.n * 1.3).toInt().coerceAtMost(all.size))
        it.copy(edges = edges, positions = Layout.arrange(it.shape, edges), undo = it.undo + listOf(it.edges))
    }

    // --- Impostazioni e salvataggio ---------------------------------------------------------

    fun settings(change: (Settings) -> Settings) = updateProgress { it.copy(settings = change(it.settings)) }
    fun unlockAll(on: Boolean) = updateProgress { it.copy(unlockAll = on) }
    fun reset() = updateProgress { Progress(settings = it.settings.copy(look = Settings().look, board = Settings().board), profile = it.profile) }

    private fun updateProgress(announce: Boolean = true, change: (Progress) -> Progress) {
        _state.update {
            val next = change(it.progress)
            val news = Unlock.between(it.progress, next)
            it.copy(progress = next.copy(fresh = next.fresh + news.map { u -> u.key }), news = if (announce) (it.news + news).distinct() else it.news)
        }
        val p = _state.value.progress
        viewModelScope.launch { store.save(p) }
    }

    fun persistGame() = saveGame(_state.value.game?.takeIf { it.playing })

    private fun saveGame(g: GameState?) {
        viewModelScope.launch { store.save(g) }
    }
}

private fun List<Point>.moved(node: Int, to: Point) =
    mapIndexed { i, p -> if (i == node - 1) Point(to.x.coerceIn(0f, 1f), to.y.coerceIn(0f, 1f)) else p }
