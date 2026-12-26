package com.patrik.boardgames.games.jamb

import kotlin.random.Random

/** The columns of the sheet, left to right. Add or remove one here to change the sheet. */
enum class JambColumn(val label: String) {
    Down("Dolje"),
    Up("Gore"),
    Free("Slobodno"),
    Announce("Najava"),
}

/** The boxes of one column, top to bottom. [face] is set for the number boxes. */
enum class JambRow(val label: String, val face: Int? = null) {
    Ones("1", 1), Twos("2", 2), Threes("3", 3), Fours("4", 4), Fives("5", 5), Sixes("6", 6),
    Max("Max"), Min("Min"),
    Tris("Tris"), Skala("Skala"), Full("Full"), Poker("Poker"), Jamb("Jamb");

    companion object {
        val numbers = entries.filter { it.face != null }
        val lower = listOf(Tris, Skala, Full, Poker, Jamb)
    }
}

/** Point values that differ from table to table, all in one place. */
object JambRules {
    /** Ones to sixes: this many points or more earns [NUMBERS_BONUS]. */
    const val BONUS_FROM = 60
    const val NUMBERS_BONUS = 30
    const val TRIS = 10
    const val SMALL_SKALA = 35
    const val BIG_SKALA = 45
    const val FULL = 30
    const val POKER = 40
    const val JAMB = 50

    /** However many dice are thrown, only this many count for a box. */
    const val COUNTED_DICE = 5
    const val NORMAL_DICE = 5
    const val EASY_DICE = 6
    const val ROLLS = 3
    const val MAX_PLAYERS = 6
}

/** Points [dice] are worth in [row], using the best five when there are six. 0 if the combination is missing. */
fun jambScore(row: JambRow, dice: List<Int>): Int {
    val counts = dice.groupingBy { it }.eachCount()
    /** Highest face that is there at least [n] times. */
    fun highest(n: Int, except: Int? = null) = counts.filter { it.value >= n && it.key != except }.keys.maxOrNull()
    fun ofAKind(n: Int, bonus: Int) = highest(n)?.let { it * n + bonus } ?: 0
    return when (row) {
        JambRow.Max -> dice.sortedDescending().take(JambRules.COUNTED_DICE).sum()
        JambRow.Min -> dice.sorted().take(JambRules.COUNTED_DICE).sum()
        JambRow.Tris -> ofAKind(3, JambRules.TRIS)
        JambRow.Skala -> when {
            counts.keys.containsAll((2..6).toList()) -> JambRules.BIG_SKALA
            counts.keys.containsAll((1..5).toList()) -> JambRules.SMALL_SKALA
            else -> 0
        }
        // With six dice there can be two ways to make a full (e.g. 3 + 3), so take the better one.
        JambRow.Full -> counts.filter { it.value >= 3 }.keys.mapNotNull { three ->
            highest(2, except = three)?.let { pair -> three * 3 + pair * 2 + JambRules.FULL }
        }.maxOrNull() ?: 0
        JambRow.Poker -> ofAKind(4, JambRules.POKER)
        JambRow.Jamb -> ofAKind(5, JambRules.JAMB)
        else -> row.face!! * (counts[row.face] ?: 0).coerceAtMost(JambRules.COUNTED_DICE)
    }
}

/** One score you can pick when playing with real dice; [hint] says which dice give it. */
data class JambOption(val points: Int, val hint: String)

/** Every score that can go in [row], so nothing has to be typed or added up wrong. */
fun jambOptions(row: JambRow): List<JambOption> {
    fun ofAKind(n: Int, bonus: Int) = (1..6).map { JambOption(it * n + bonus, "$n × $it") }
    val made = when (row) {
        JambRow.Max, JambRow.Min -> return (5..30).map { JambOption(it, "") }
        JambRow.Tris -> ofAKind(3, JambRules.TRIS)
        JambRow.Skala -> listOf(JambOption(JambRules.SMALL_SKALA, "1–5"), JambOption(JambRules.BIG_SKALA, "2–6"))
        JambRow.Full -> (1..6).flatMap { a -> (1..6).filter { it != a }.map { b -> a * 3 + b * 2 } }
            .distinct().sorted().map { JambOption(it + JambRules.FULL, "zbroj $it") }
        JambRow.Poker -> ofAKind(4, JambRules.POKER)
        JambRow.Jamb -> ofAKind(5, JambRules.JAMB)
        else -> (1..5).map { JambOption(it * row.face!!, "$it × ${row.face}") }
    }
    return listOf(JambOption(0, "križaj")) + made
}

data class JambBox(val column: JambColumn, val row: JambRow)

/** One player's sheet. */
data class JambSheet(val scores: Map<JambBox, Int> = emptyMap()) {
    operator fun get(column: JambColumn, row: JambRow): Int? = scores[JambBox(column, row)]

    fun with(box: JambBox, points: Int) = JambSheet(scores + (box to points))

    /** Can this empty box be filled next? Down goes top to bottom, Up bottom to top, the rest in any order. */
    fun isOpen(box: JambBox): Boolean = when (box.column) {
        JambColumn.Down -> box.row == JambRow.entries.firstOrNull { this[box.column, it] == null }
        JambColumn.Up -> box.row == JambRow.entries.lastOrNull { this[box.column, it] == null }
        else -> scores[box] == null
    }

    val isFull: Boolean get() = scores.size == JambColumn.entries.size * JambRow.entries.size

    /** True when the only empty boxes are in the announce column, so the player has to announce. */
    val mustAnnounce: Boolean
        get() = !isFull && JambColumn.entries.all { c ->
            c == JambColumn.Announce || JambRow.entries.all { this[c, it] != null }
        }

    private fun sum(column: JambColumn, rows: List<JambRow>) = rows.sumOf { this[column, it] ?: 0 }

    fun hasBonus(column: JambColumn): Boolean = sum(column, JambRow.numbers) >= JambRules.BONUS_FROM

    /** Ones to sixes, with the bonus. */
    fun upper(column: JambColumn): Int =
        sum(column, JambRow.numbers) + if (hasBonus(column)) JambRules.NUMBERS_BONUS else 0

    /** (Max − Min) × ones. Null until all three boxes are filled. */
    fun middle(column: JambColumn): Int? {
        val ones = this[column, JambRow.Ones] ?: return null
        val max = this[column, JambRow.Max] ?: return null
        val min = this[column, JambRow.Min] ?: return null
        return (max - min) * ones
    }

    fun lower(column: JambColumn): Int = sum(column, JambRow.lower)

    val total: Int get() = JambColumn.entries.sumOf { upper(it) + (middle(it) ?: 0) + lower(it) }
}

/** The virtual dice in the current turn. Empty [dice] means nothing has been thrown yet. */
data class JambTurn(
    val dice: List<Int> = emptyList(),
    val held: Set<Int> = emptySet(),
    val rolls: Int = 0,
    val announced: JambRow? = null,
) {
    val started: Boolean get() = rolls > 0

    fun toggleHold(index: Int): JambTurn = when {
        !started || rolls >= JambRules.ROLLS || index !in dice.indices -> this
        index in held -> copy(held = held - index)
        else -> copy(held = held + index)
    }

    fun roll(diceCount: Int, random: Random = Random.Default): JambTurn = copy(
        dice = if (!started) List(diceCount) { random.nextInt(1, 7) }
        else dice.mapIndexed { i, d -> if (i in held) d else random.nextInt(1, 7) },
        rolls = rolls + 1,
    )
}

/** What the player picks in the Jamb settings. */
data class JambSettings(
    val virtualDice: Boolean = false,
    /** Easy version: throw one extra die, the best five count. */
    val extraDie: Boolean = false,
    val players: Int = 1,
) {
    val diceCount: Int get() = if (extraDie) JambRules.EASY_DICE else JambRules.NORMAL_DICE
}

/** A whole game. There is always a sheet for every possible player, so changing their number loses nothing. */
data class JambGame(
    val sheets: List<JambSheet> = List(JambRules.MAX_PLAYERS) { JambSheet() },
    val current: Int = 0,
    val turn: JambTurn = JambTurn(),
) {
    val sheet: JambSheet get() = sheets[current]

    fun isOver(players: Int): Boolean = sheets.take(players).all { it.isFull }

    fun canRoll(): Boolean = !sheet.isFull && turn.rolls < JambRules.ROLLS &&
        (!turn.started || turn.held.size < turn.dice.size) &&
        !(needsAnnouncement())

    /** After the first throw with only the announce column left, a box must be announced before going on. */
    fun needsAnnouncement(): Boolean = turn.started && turn.announced == null && sheet.mustAnnounce

    /** Virtual dice: may this box be announced now? Only straight after the first throw. */
    fun canAnnounce(box: JambBox): Boolean =
        box.column == JambColumn.Announce && sheet.isOpen(box) && turn.rolls == 1 && turn.announced == null

    /** Virtual dice: may the thrown dice be written in this box now? */
    fun canScore(box: JambBox): Boolean = turn.started && sheet.isOpen(box) &&
        if (turn.announced != null) box == JambBox(JambColumn.Announce, turn.announced)
        else box.column != JambColumn.Announce

    /** Writes the score and passes the turn to the next player who still has empty boxes. */
    fun enter(box: JambBox, points: Int, players: Int): JambGame {
        val next = sheets.mapIndexed { i, s -> if (i == current) s.with(box, points) else s }
        val player = (1..players).map { (current + it) % players }.firstOrNull { !next[it].isFull } ?: current
        return JambGame(next, player)
    }

    /** Fixes a score that is already on the sheet; the turn stays where it was. */
    fun correct(box: JambBox, points: Int): JambGame =
        copy(sheets = sheets.mapIndexed { i, s -> if (i == current) s.with(box, points) else s })
}
