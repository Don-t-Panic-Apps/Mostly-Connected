package com.dontpanicapps.mostlyconnected.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.dontpanicapps.mostlyconnected.game.GameState
import com.dontpanicapps.mostlyconnected.game.Progress
import kotlinx.coroutines.flow.first

interface Store {
    suspend fun load(): Pair<Progress, GameState?>
    suspend fun save(progress: Progress)
    /** Null cancella la partita in corso. */
    suspend fun save(game: GameState?)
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
}
