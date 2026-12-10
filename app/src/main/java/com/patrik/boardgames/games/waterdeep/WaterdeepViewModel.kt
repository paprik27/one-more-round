package com.patrik.boardgames.games.waterdeep

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory

/** Where the current game is kept, so it survives closing the app. */
interface WaterdeepStore {
    fun load(): WdGame
    fun save(game: WdGame)
}

class PrefsWaterdeepStore(context: Context) : WaterdeepStore {
    private val prefs = context.applicationContext.getSharedPreferences("waterdeep", Context.MODE_PRIVATE)

    override fun load(): WdGame {
        val me = decodeWdPlayer(prefs.getString("me", "") ?: "") ?: return WdGame()
        val players = prefs.getInt("playerCount", 0)
        if (players !in WD_MIN_PLAYERS..WD_MAX_PLAYERS) return WdGame()
        return WdGame(
            players = players,
            seat = prefs.getInt("seat", 1).coerceIn(1, players),
            round = prefs.getInt("round", 1).coerceIn(1, WD_ROUNDS),
            me = me,
        )
    }

    override fun save(game: WdGame) {
        prefs.edit()
            .remove("players") // older multi-player save
            .putInt("playerCount", game.players)
            .putInt("seat", game.seat)
            .putInt("round", game.round)
            .putString("me", encodeWdPlayer(game.me))
            .apply()
    }
}

class InMemoryWaterdeepStore(var game: WdGame = WdGame()) : WaterdeepStore {
    override fun load() = game
    override fun save(game: WdGame) { this.game = game }
}

class WaterdeepViewModel(private val store: WaterdeepStore = InMemoryWaterdeepStore()) : ViewModel() {
    /** Every change is saved right away. */
    var game by mutableStateOf(store.load())
        private set

    fun adjust(s: Stat, delta: Int) = set(game.adjust(s, delta))
    fun setLord(lord: Lord) = set(game.setLord(lord))
    fun setRound(r: Int) = set(game.setRound(r))
    fun newGame(players: Int, seat: Int) = set(WdGame.newGame(players, seat))
    fun restart() = set(game.restart())

    private fun set(next: WdGame) {
        game = next
        store.save(next)
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY]!!
                WaterdeepViewModel(PrefsWaterdeepStore(app))
            }
        }
    }
}
