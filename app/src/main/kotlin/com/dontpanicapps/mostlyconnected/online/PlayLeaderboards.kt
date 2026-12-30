package com.dontpanicapps.mostlyconnected.online

import android.app.Activity
import android.app.Application
import android.content.Context
import com.dontpanicapps.mostlyconnected.R
import com.google.android.gms.games.LeaderboardsClient
import com.google.android.gms.games.PlayGames
import com.google.android.gms.games.PlayGamesSdk
import com.google.android.gms.games.leaderboard.LeaderboardVariant
import com.google.android.gms.tasks.Task
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.suspendCancellableCoroutine
import java.lang.ref.WeakReference
import kotlin.coroutines.resume

/** Classifiche di Google Play Giochi. */
class PlayLeaderboards(private val app: Application) : Leaderboards {
    private var activity = WeakReference<Activity>(null)
    private var started = false

    override val available = true

    /** Le finestre di Play Giochi si aprono sopra l'attività in primo piano. */
    fun attach(a: Activity) { activity = WeakReference(a) }

    override fun start() {
        if (!started) PlayGamesSdk.initialize(app)
        started = true
    }

    override suspend fun connected() = started && attempt { PlayGames.getGamesSignInClient(it).isAuthenticated() }?.isAuthenticated == true

    override suspend fun connect(): Boolean {
        start()
        return connected() || attempt { PlayGames.getGamesSignInClient(it).signIn() }?.isAuthenticated == true
    }

    override suspend fun playerName(): String? = attempt { PlayGames.getPlayersClient(it).currentPlayer }?.displayName

    // Senza rete Play Giochi conserva i punteggi e li invia più tardi.
    override fun submit(scores: Map<Board, Long>) {
        val client = client() ?: return
        for ((board, score) in scores) client.submitScore(id(app, board), score)
    }

    override suspend fun load(board: Board, span: Span): List<Entry>? {
        val time = when (span) {
            Span.TODAY -> LeaderboardVariant.TIME_SPAN_DAILY
            Span.WEEK -> LeaderboardVariant.TIME_SPAN_WEEKLY
            Span.ALL -> LeaderboardVariant.TIME_SPAN_ALL_TIME
        }
        val id = id(app, board)
        val me = attempt { PlayGames.getPlayersClient(it).currentPlayerId } ?: return null
        val scores = attempt { client(it).loadTopScores(id, time, LeaderboardVariant.COLLECTION_PUBLIC, TOP) }?.get() ?: return null
        val top = try {
            scores.scores.map { Entry(it.displayRank, it.scoreHolderDisplayName, it.rawScore, it.scoreHolder?.playerId == me) }
        } finally {
            scores.release()
        }
        if (top.any { it.me }) return top
        val own = attempt { client(it).loadCurrentPlayerLeaderboardScore(id, time, LeaderboardVariant.COLLECTION_PUBLIC) }?.get() ?: return top
        return top + Entry(own.displayRank, own.scoreHolderDisplayName, own.rawScore, me = true)
    }

    @Suppress("DEPRECATION") // Play Giochi vuole sapere da quale attività arriva la richiesta.
    override fun open(board: Board) {
        val a = activity.get() ?: return
        client(a).getLeaderboardIntent(id(app, board)).addOnSuccessListener { a.startActivityForResult(it, REQUEST) }
    }

    private fun client(a: Activity): LeaderboardsClient = PlayGames.getLeaderboardsClient(a)
    private fun client() = activity.get()?.takeIf { started }?.let(::client)

    /** Il risultato dell'operazione, o nulla se non riesce: le classifiche non devono mai fermare il gioco. */
    private suspend fun <T> attempt(task: (Activity) -> Task<T>): T? {
        val a = activity.get()?.takeIf { started } ?: return null
        return try {
            suspendCancellableCoroutine { c -> task(a).addOnCompleteListener { t -> if (c.isActive) c.resume(if (t.isSuccessful) t.result else null) } }
        } catch (e: CancellationException) {
            throw e
        } catch (_: RuntimeException) {
            null
        }
    }

    companion object {
        private const val TOP = 25
        private const val REQUEST = 9001

        private fun id(c: Context, b: Board) = c.getString(
            when (b) {
                Board.POINTS -> R.string.board_id_points
                Board.SERIES -> R.string.board_id_series
                Board.DAILY_BEGINNERS -> R.string.board_id_daily_beginners
                Board.DAILY_EXPLORERS -> R.string.board_id_daily_explorers
                Board.DAILY_NAVIGATORS -> R.string.board_id_daily_navigators
                Board.DAILY_STRATEGISTS -> R.string.board_id_daily_strategists
                Board.DAILY_MASTERS -> R.string.board_id_daily_masters
                Board.DAILY_RESEARCHERS -> R.string.board_id_daily_researchers
                Board.DAILY_PIONEERS -> R.string.board_id_daily_pioneers
            },
        )

        /** Le classifiche si accendono solo quando tutti gli identificativi sono compilati. */
        fun configured(c: Context) = c.getString(R.string.play_games_app_id).isNotBlank() && Board.entries.all { id(c, it).isNotBlank() }
    }
}
