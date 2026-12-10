package com.patrik.boardgames.games.bela

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory

class BelaViewModel(private val store: BelaStore = InMemoryBelaStore()) : ViewModel() {
    /** Saved after every change. */
    var game by mutableStateOf(store.load())
        private set

    /** The game before the last "Nova igra", so it can be brought back. Not saved. */
    var previous by mutableStateOf<BelaGame?>(null)
        private set

    fun addHand(h: HandInput) = set(game.copy(hands = game.hands + h))

    fun replaceHand(index: Int, h: HandInput) =
        set(game.copy(hands = game.hands.toMutableList().also { it[index] = h }))

    fun deleteHand(index: Int) =
        set(game.copy(hands = game.hands.toMutableList().also { it.removeAt(index) }))

    fun setTarget(target: Int) = set(game.copy(target = target))

    fun newGame() {
        previous = game
        set(BelaGame(target = game.target))
    }

    fun restorePrevious() {
        previous?.let { set(it) }
        previous = null
    }

    private fun set(next: BelaGame) {
        game = next
        store.save(next)
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY]!!
                BelaViewModel(PrefsBelaStore(app))
            }
        }
    }
}
