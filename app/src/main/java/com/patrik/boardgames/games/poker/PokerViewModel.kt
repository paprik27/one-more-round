package com.patrik.boardgames.games.poker

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory

class PokerViewModel(private val store: PokerStore = InMemoryPokerStore()) : ViewModel() {
    private val initial = store.load()

    /** Every change is saved right away, so the stack is still there after closing the app. */
    var stack by mutableStateOf(initial.stack)
        private set

    /** Last buy-in amount, offered again in the Buy in dialog. */
    var lastBuyIn by mutableStateOf(initial.lastBuyIn)
        private set

    /** Earlier states for Undo (results, buy-ins and resets; not each bet tap). Not saved. */
    private val history = ArrayDeque<PokerStack>()
    var canUndo by mutableStateOf(false)
        private set

    fun addToBet(delta: Int) = set(stack.addToBet(delta))
    fun setBet(amount: Int) = set(stack.withBet(amount))
    fun allIn() = set(stack.allIn())
    fun clearBet() = set(stack.withBet(0))

    fun buyIn(amount: Int) {
        lastBuyIn = amount
        record(stack.buyIn(amount))
    }

    fun wonPot(pot: Int) = record(stack.wonPot(pot))
    fun lost() = record(stack.lost())

    /** Explicit reset: back to 0, buy in again. */
    fun newGame() = record(PokerStack())

    fun undo() {
        history.removeLastOrNull()?.let { set(it) }
        canUndo = history.isNotEmpty()
    }

    private fun record(next: PokerStack) {
        history.addLast(stack)
        if (history.size > 50) history.removeFirst()
        set(next)
        canUndo = true
    }

    private fun set(next: PokerStack) {
        stack = next
        store.save(PokerStore.Saved(stack, lastBuyIn))
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY]!!
                PokerViewModel(PrefsPokerStore(app))
            }
        }
    }
}
