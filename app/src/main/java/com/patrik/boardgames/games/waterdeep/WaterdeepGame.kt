package com.patrik.boardgames.games.waterdeep

/** Quest types; a Lord card scores bonus points for two of them. */
enum class QuestType(val label: String) {
    Arcana("Arcana"), Commerce("Commerce"), Piety("Piety"), Skullduggery("Skulldug."), Warfare("Warfare"),
}

/** Everything the player keeps count of. Order matters: it is the save format. */
enum class Stat(val label: String) {
    Cleric("Clerics"), Wizard("Wizards"), Fighter("Fighters"), Rogue("Rogues"),
    Gold("Gold"), VP("Victory points"),
    Intrigue("Intrigue"), Buildings("Buildings"), Agents("Agents"),
    Arcana("Arcana"), Commerce("Commerce"), Piety("Piety"), Skullduggery("Skulldug."), Warfare("Warfare");

    companion object {
        val cubes = listOf(Cleric, Wizard, Fighter, Rogue)
        fun quest(t: QuestType): Stat = valueOf(t.name)
    }
}

const val WD_MIN_PLAYERS = 2
/** 5 in the base game, 6 with the Skullport expansion. */
const val WD_MAX_PLAYERS = 6
const val WD_ROUNDS = 8
const val EXTRA_AGENT_ROUND = 5
const val LORD_QUEST_VP = 4
const val LORD_BUILDING_VP = 6

/** Agents each player starts with (rules summary, as I found it: 2p 4, 3p 3, 4p+ 2). */
fun startingAgents(players: Int): Int = when {
    players <= 2 -> 4
    players == 3 -> 3
    else -> 2
}

/** Starting gold by turn position: first player 4, each next one 1 more. */
fun startingGold(seat: Int): Int = 3 + seat

/**
 * What the player's Lord card rewards: [LORD_QUEST_VP] per completed quest of up to two types,
 * or [LORD_BUILDING_VP] per building they own. Empty = not chosen yet.
 */
data class Lord(val types: Set<QuestType> = emptySet(), val buildings: Boolean = false) {
    fun toggle(t: QuestType): Lord = when {
        t in types -> copy(types = types - t)
        types.size >= 2 -> copy(types = setOf(types.last(), t), buildings = false)
        else -> copy(types = types + t, buildings = false)
    }

    fun toggleBuildings(): Lord = if (buildings) Lord() else Lord(buildings = true)
}

data class WdPlayer(val counts: List<Int> = List(Stat.entries.size) { 0 }, val lord: Lord = Lord()) {
    operator fun get(s: Stat): Int = counts.getOrElse(s.ordinal) { 0 }

    val cubes: Int get() = Stat.cubes.sumOf { this[it] }
    val quests: Int get() = QuestType.entries.sumOf { this[Stat.quest(it)] }

    // End-game bonus scoring: Lord card, 1 VP per adventurer, 1 VP per 2 gold.
    val lordBonus: Int
        get() = if (lord.buildings) LORD_BUILDING_VP * this[Stat.Buildings]
        else LORD_QUEST_VP * lord.types.sumOf { this[Stat.quest(it)] }
    val goldBonus: Int get() = this[Stat.Gold] / 2
    val finalScore: Int get() = this[Stat.VP] + lordBonus + cubes + goldBonus

    fun adjust(s: Stat, delta: Int) =
        copy(counts = counts.toMutableList().also { it[s.ordinal] = (it[s.ordinal] + delta).coerceIn(0, 999) })
}

/**
 * One player's game: each person tracks themselves on their own phone. [players] and [seat]
 * (turn position, 1 = first) only set the starting gold and agents. playerCount 0 = no game yet.
 */
data class WdGame(val players: Int = 0, val seat: Int = 1, val round: Int = 1, val me: WdPlayer = WdPlayer()) {
    val started: Boolean get() = players > 0

    fun adjust(s: Stat, delta: Int) = copy(me = me.adjust(s, delta))
    fun setLord(lord: Lord) = copy(me = me.copy(lord = lord))

    /** Moving into round 5 hands out the extra agent; moving back takes it away again. */
    fun setRound(r: Int): WdGame {
        val next = r.coerceIn(1, WD_ROUNDS)
        var g = copy(round = next)
        if (round < EXTRA_AGENT_ROUND && next >= EXTRA_AGENT_ROUND) g = g.adjust(Stat.Agents, 1)
        if (round >= EXTRA_AGENT_ROUND && next < EXTRA_AGENT_ROUND) g = g.adjust(Stat.Agents, -1)
        return g
    }

    /** Same table, fresh start. */
    fun restart() = newGame(players, seat)

    companion object {
        /** Setup from the rules: gold by turn position, 2 intrigue cards, agents by player count. */
        fun newGame(players: Int, seat: Int): WdGame {
            val n = players.coerceIn(WD_MIN_PLAYERS, WD_MAX_PLAYERS)
            val s = seat.coerceIn(1, n)
            val counts = MutableList(Stat.entries.size) { 0 }
            counts[Stat.Gold.ordinal] = startingGold(s)
            counts[Stat.Intrigue.ordinal] = 2
            counts[Stat.Agents.ordinal] = startingAgents(n)
            return WdGame(players = n, seat = s, round = 1, me = WdPlayer(counts))
        }
    }
}

/** counts, comma-separated \t lord ("B" or quest ordinals). */
internal fun encodeWdPlayer(p: WdPlayer): String =
    p.counts.joinToString(",") + "\t" +
        if (p.lord.buildings) "B" else p.lord.types.joinToString(",") { it.ordinal.toString() }

internal fun decodeWdPlayer(text: String): WdPlayer? {
    val f = text.split('\t')
    if (f.size != 2) return null
    return runCatching {
        val counts = f[0].split(',').map(String::toInt)
        if (counts.size != Stat.entries.size) return null
        val lord = when {
            f[1] == "B" -> Lord(buildings = true)
            f[1].isBlank() -> Lord()
            else -> Lord(types = f[1].split(',').map { QuestType.entries[it.toInt()] }.toSet())
        }
        WdPlayer(counts, lord)
    }.getOrNull()
}
