package com.patrik.boardgames.games.sevenwonders

/** Expansions that add score rows. Armada etc. can be added here later. */
enum class Expansion(val label: String) {
    LEADERS("Leaders"),
    CITIES("Cities"),
}

/**
 * One row of the score pad. [input] is what the player types in; [points] turns it into points
 * (most rows are "points as written", coins are divided by 3, debt is negative).
 */
enum class Category(
    val label: String,
    val hint: String,
    val color: Long,
    val expansion: Expansion? = null,
    val allowNegative: Boolean = false,
) {
    MILITARY("Military", "Sum of conflict tokens", 0xFFEF5350, allowNegative = true),
    COINS("Coins", "Number of coins (3 coins = 1 point)", 0xFFFDD835),
    DEBT("Debt", "Debt tokens (each = -1 point)", 0xFF9E9E9E, expansion = Expansion.CITIES),
    WONDER("Wonder", "Points from built wonder stages", 0xFFBCAAA4),
    CIVILIAN("Civilian", "Blue cards", 0xFF64B5F6),
    COMMERCIAL("Commercial", "Yellow cards", 0xFFFFB74D),
    GUILDS("Guilds", "Purple cards", 0xFFBA68C8),
    CITY_CARDS("City cards", "Black cards", 0xFFE0E0E0, expansion = Expansion.CITIES),
    LEADERS("Leaders", "Leader cards", 0xFFCFD8DC, expansion = Expansion.LEADERS);

    fun points(input: Int): Int = when (this) {
        COINS -> input / 3
        DEBT -> -input
        else -> input
    }

    companion object {
        fun active(expansions: Set<Expansion>): List<Category> =
            entries.filter { it.expansion == null || it.expansion in expansions }
    }
}

/** Green-card symbols plus "wild" symbols (Scientists Guild, Babylon, etc.) that count as any one symbol. */
data class Science(
    val tablets: Int = 0,
    val gears: Int = 0,
    val compasses: Int = 0,
    val wild: Int = 0,
) {
    /** Best possible score, placing each wild symbol where it is worth the most. */
    fun points(): Int {
        var best = 0
        for (a in 0..wild) for (b in 0..(wild - a)) {
            val c = wild - a - b
            best = maxOf(best, rawPoints(tablets + a, gears + b, compasses + c))
        }
        return best
    }

    companion object {
        /** Each kind scores its count squared; each complete set of three different symbols adds 7. */
        fun rawPoints(t: Int, g: Int, c: Int): Int = t * t + g * g + c * c + 7 * minOf(t, g, c)
    }
}

data class Player(
    val id: Int,
    val name: String,
    val inputs: Map<Category, Int> = emptyMap(),
    val science: Science = Science(),
) {
    fun input(c: Category): Int = inputs[c] ?: 0

    fun points(c: Category): Int = c.points(input(c))

    fun total(expansions: Set<Expansion>): Int =
        Category.active(expansions).sumOf { points(it) } + science.points()
}

data class Standing(val player: Player, val total: Int, val rank: Int)

/**
 * Ranks players by total. Ties are broken by the most coins left (official rule);
 * players still tied share the rank.
 */
fun standings(players: List<Player>, expansions: Set<Expansion>): List<Standing> {
    val sorted = players.sortedWith(
        compareByDescending<Player> { it.total(expansions) }.thenByDescending { it.input(Category.COINS) }
    )
    val result = mutableListOf<Standing>()
    sorted.forEachIndexed { i, p ->
        val total = p.total(expansions)
        val prev = result.lastOrNull()
        val rank = if (prev != null && prev.total == total &&
            prev.player.input(Category.COINS) == p.input(Category.COINS)
        ) prev.rank else i + 1
        result += Standing(p, total, rank)
    }
    return result
}
