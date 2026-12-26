package com.patrik.boardgames.games.jamb

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlin.random.Random

class JambViewModel(
    private val store: JambStore = InMemoryJambStore(),
    private val random: Random = Random.Default,
) : ViewModel() {
    var settings by mutableStateOf(store.loadSettings())
        private set

    /** Saved after every change. */
    var game by mutableStateOf(store.loadGame().let { if (it.current < settings.players) it else it.copy(current = 0) })
        private set

    /** Whose sheet is on screen. Differs from the player on turn only while peeking during a virtual turn. */
    var viewing by mutableIntStateOf(game.current)
        private set

    /** Goes up with every virtual throw; drives the dice animation. */
    var rollCount by mutableIntStateOf(0)
        private set

    /** Earlier states for undo. Not saved. */
    private var history by mutableStateOf(emptyList<JambGame>())
    val canUndo: Boolean get() = history.isNotEmpty()

    fun showPlayer(player: Int) {
        // Dice on the table belong to the player who threw them; the others can only look.
        if (!(settings.virtualDice && game.turn.started)) set(game.copy(current = player))
        viewing = player
    }

    fun roll() {
        if (!game.canRoll()) return
        // Undo is for slips, not for taking back a throw.
        history = emptyList()
        set(game.copy(turn = game.turn.roll(settings.diceCount, random)))
        viewing = game.current
        rollCount++
    }

    fun toggleHold(index: Int) = set(game.copy(turn = game.turn.toggleHold(index)))

    /** Virtual dice: a tap on a box announces it or writes the thrown dice in it. */
    fun tapWithDice(box: JambBox) {
        if (viewing != game.current) return
        when {
            game.canAnnounce(box) -> {
                remember()
                set(game.copy(turn = game.turn.copy(announced = box.row)))
            }
            game.canScore(box) -> {
                remember()
                set(game.enter(box, jambScore(box.row, game.turn.dice), settings.players))
                viewing = game.current
            }
        }
    }

    /** Real dice: writes the picked score, or corrects the one that is there. */
    fun enter(box: JambBox, points: Int) {
        val filled = game.sheet.scores[box] != null
        if (!filled && !game.sheet.isOpen(box)) return
        remember()
        set(if (filled) game.correct(box, points) else game.enter(box, points, settings.players))
        viewing = game.current
    }

    fun undo() {
        val last = history.lastOrNull() ?: return
        history = history.dropLast(1)
        set(last)
        viewing = game.current
    }

    fun change(next: JambSettings) {
        // An undo could otherwise bring back a player who is no longer at the table.
        if (next.players != settings.players) history = emptyList()
        settings = next
        store.saveSettings(next)
        if (game.current >= next.players) {
            set(game.copy(current = 0, turn = JambTurn()))
        }
        viewing = game.current
    }

    fun newGame() {
        remember()
        set(JambGame())
        viewing = 0
    }

    private fun remember() { history = history + game }

    private fun set(next: JambGame) {
        game = next
        store.saveGame(next)
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY]!!
                JambViewModel(PrefsJambStore(app))
            }
        }
    }
}
