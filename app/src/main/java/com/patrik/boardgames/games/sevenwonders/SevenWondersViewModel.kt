package com.patrik.boardgames.games.sevenwonders

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel

const val MIN_PLAYERS = 2
const val MAX_PLAYERS = 8

class SevenWondersViewModel : ViewModel() {
    private var nextId = 1

    var players by mutableStateOf(List(3) { newPlayer() })
        private set
    var expansions by mutableStateOf(emptySet<Expansion>())
        private set

    private fun newPlayer() = Player(id = nextId, name = "Player ${nextId++}")

    fun addPlayer() {
        if (players.size < MAX_PLAYERS) players = players + newPlayer()
    }

    fun removePlayer(id: Int) {
        if (players.size > MIN_PLAYERS) players = players.filterNot { it.id == id }
    }

    fun rename(id: Int, name: String) = update(id) { it.copy(name = name) }

    fun setInput(id: Int, category: Category, value: Int) = update(id) {
        val v = if (category.allowNegative) value else value.coerceAtLeast(0)
        it.copy(inputs = it.inputs + (category to v))
    }

    fun setScience(id: Int, science: Science) = update(id) {
        it.copy(
            science = science.copy(
                tablets = science.tablets.coerceAtLeast(0),
                gears = science.gears.coerceAtLeast(0),
                compasses = science.compasses.coerceAtLeast(0),
                wild = science.wild.coerceIn(0, 5),
            )
        )
    }

    fun toggleExpansion(e: Expansion) {
        expansions = if (e in expansions) expansions - e else expansions + e
    }

    /** Clears all scores but keeps the players' names. */
    fun newGame() {
        players = players.map { Player(id = it.id, name = it.name) }
    }

    private fun update(id: Int, f: (Player) -> Player) {
        players = players.map { if (it.id == id) f(it) else it }
    }
}
