package com.patrik.boardgames.games.jamb

import android.content.Context

/** Where the current Jamb game and the Jamb settings are kept, so both survive closing the app. */
interface JambStore {
    fun loadGame(): JambGame
    fun saveGame(game: JambGame)
    fun loadSettings(): JambSettings
    fun saveSettings(settings: JambSettings)
}

/** A sheet as "Down.Ones=3,Free.Max=28". */
internal fun encodeSheet(sheet: JambSheet): String =
    sheet.scores.entries.joinToString(",") { (box, points) -> "${box.column.name}.${box.row.name}=$points" }

internal fun decodeSheet(text: String): JambSheet = JambSheet(
    text.split(',').mapNotNull { part ->
        runCatching {
            val (box, points) = part.split('=')
            val (column, row) = box.split('.')
            JambBox(JambColumn.valueOf(column), JambRow.valueOf(row)) to points.toInt()
        }.getOrNull()
    }.toMap(),
)

/** A turn as "dice|held|rolls|announced", e.g. "3 3 5 1 6|0 1|2|Tris". */
internal fun encodeTurn(turn: JambTurn): String = listOf(
    turn.dice.joinToString(" "), turn.held.joinToString(" "), "${turn.rolls}", turn.announced?.name ?: "",
).joinToString("|")

internal fun decodeTurn(text: String): JambTurn = runCatching {
    fun ints(s: String) = s.split(' ').filter { it.isNotEmpty() }.map { it.toInt() }
    val (dice, held, rolls, announced) = text.split('|')
    JambTurn(ints(dice), ints(held).toSet(), rolls.toInt(), announced.takeIf { it.isNotEmpty() }?.let(JambRow::valueOf))
}.getOrDefault(JambTurn())

/** Scores and settings are in separate files, so "Reset all scores" clears the first and keeps the second. */
class PrefsJambStore(context: Context) : JambStore {
    private val scores = context.applicationContext.getSharedPreferences("jamb", Context.MODE_PRIVATE)
    private val options = context.applicationContext.getSharedPreferences("jamb_settings", Context.MODE_PRIVATE)

    override fun loadGame() = JambGame(
        sheets = List(JambRules.MAX_PLAYERS) { decodeSheet(scores.getString("sheet$it", "") ?: "") },
        current = scores.getInt("current", 0).coerceIn(0, JambRules.MAX_PLAYERS - 1),
        turn = decodeTurn(scores.getString("turn", "") ?: ""),
    )

    override fun saveGame(game: JambGame) {
        val edit = scores.edit()
        game.sheets.forEachIndexed { i, sheet -> edit.putString("sheet$i", encodeSheet(sheet)) }
        edit.putInt("current", game.current).putString("turn", encodeTurn(game.turn)).apply()
    }

    override fun loadSettings(): JambSettings {
        val d = JambSettings()
        return JambSettings(
            virtualDice = options.getBoolean("virtualDice", d.virtualDice),
            extraDie = options.getBoolean("extraDie", d.extraDie),
            players = options.getInt("players", d.players).coerceIn(1, JambRules.MAX_PLAYERS),
        )
    }

    override fun saveSettings(settings: JambSettings) {
        options.edit()
            .putBoolean("virtualDice", settings.virtualDice)
            .putBoolean("extraDie", settings.extraDie)
            .putInt("players", settings.players)
            .apply()
    }
}

class InMemoryJambStore(
    var game: JambGame = JambGame(),
    var settings: JambSettings = JambSettings(),
) : JambStore {
    override fun loadGame() = game
    override fun saveGame(game: JambGame) { this.game = game }
    override fun loadSettings() = settings
    override fun saveSettings(settings: JambSettings) { this.settings = settings }
}
