package com.dontpanicapps.mostlyconnected.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.dontpanicapps.mostlyconnected.game.GameState
import com.dontpanicapps.mostlyconnected.game.Log
import com.dontpanicapps.mostlyconnected.game.Progress
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File

interface Store {
    suspend fun load(): Pair<Progress, GameState?>
    suspend fun save(progress: Progress)
    /** Null cancella la partita in corso. */
    suspend fun save(game: GameState?)

    /** Il registro delle partite: una riga per volta, solo su questo telefono. */
    suspend fun log(row: String) = Unit
    suspend fun readLog(): List<String> = emptyList()
    suspend fun clearLog() = Unit
}

private val Context.dataStore by preferencesDataStore("mostlyconnected")

class DeviceStore(private val context: Context) : Store {
    private val progressKey = stringPreferencesKey("progress")
    private val gameKey = stringPreferencesKey("game")

    override suspend fun load(): Pair<Progress, GameState?> {
        val p = context.dataStore.data.first()
        return Codec.progress(p[progressKey]) to Codec.game(p[gameKey])
    }

    override suspend fun save(progress: Progress) {
        context.dataStore.edit { it[progressKey] = Codec.encode(progress) }
    }

    override suspend fun save(game: GameState?) {
        context.dataStore.edit { if (game == null) it.remove(gameKey) else it[gameKey] = Codec.encode(game) }
    }

    // Fuori dai backup: sono dati di gioco grezzi, non progressi.
    private val logFile get() = File(context.filesDir, "partite.csv")
    private val turn = Mutex()

    override suspend fun log(row: String) = turn.withLock {
        withContext(Dispatchers.IO) {
            val all = if (logFile.exists()) logFile.readLines() else emptyList()
            if (all.size >= Log.MAX_ROWS) logFile.writeText(all.drop(all.size - Log.MAX_ROWS + 1).joinToString("") { it + "\n" })
            logFile.appendText(row + "\n")
        }
    }

    override suspend fun readLog() = turn.withLock { withContext(Dispatchers.IO) { if (logFile.exists()) logFile.readLines() else emptyList() } }
    override suspend fun clearLog() = turn.withLock { withContext(Dispatchers.IO) { logFile.delete(); Unit } }
}
