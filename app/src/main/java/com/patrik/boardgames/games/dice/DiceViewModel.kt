package com.patrik.boardgames.games.dice

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel

class DiceViewModel : ViewModel() {
    var pool by mutableStateOf(DicePool())
        private set
    var result by mutableStateOf<RollResult?>(null)
        private set

    /** Counts rolls so the screen can animate even when two rolls give the same numbers. */
    var rollCount by mutableStateOf(0)
        private set

    fun add(type: DieType) { pool = pool.add(type) }
    fun removeOne(type: DieType) { pool = pool.removeOne(type) }

    /** Rolls the picked dice, then empties the pool so the next throw starts fresh. */
    fun roll() {
        if (pool.isEmpty) return
        result = pool.roll()
        pool = pool.clear()
        rollCount++
    }
}
