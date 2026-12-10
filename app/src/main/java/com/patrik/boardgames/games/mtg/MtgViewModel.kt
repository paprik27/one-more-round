package com.patrik.boardgames.games.mtg

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory

class MtgViewModel(private val store: MtgStore = InMemoryMtgStore()) : ViewModel() {
    /** Every change is saved right away. */
    var game by mutableStateOf(store.load())
        private set

    /** Goes up on every new game or restart, so the board forgets its "+3" change bubbles. */
    var gameNumber by mutableIntStateOf(0)
        private set

    fun adjustLife(i: Int, delta: Int) = set(game.adjustLife(i, delta))
    fun adjustCounter(i: Int, c: MtgCounter, delta: Int) = set(game.adjustCounter(i, c, delta))
    fun adjustCommander(i: Int, from: Int, delta: Int) = set(game.adjustCommander(i, from, delta))
    fun rename(i: Int, name: String) = set(game.rename(i, name))

    fun newGame(players: Int, startingLife: Int) {
        // Keep names people already typed for the seats that stay.
        set(MtgGame.newGame(players, startingLife, game.players.map { it.name }))
        gameNumber++
    }

    fun restart() {
        set(game.restart())
        gameNumber++
    }

    private fun set(next: MtgGame) {
        game = next
        store.save(next)
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY]!!
                MtgViewModel(PrefsMtgStore(app))
            }
        }
    }
}
