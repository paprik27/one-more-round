package com.patrik.boardgames.games.dice

import kotlin.random.Random

/** The dice you can add to the pool. A coin is a 2-sided "die": 1 = heads, 2 = tails. */
enum class DieType(val label: String, val sides: Int) {
    COIN("Coin", 2),
    D4("d4", 4),
    D6("d6", 6),
    D8("d8", 8),
    D10("d10", 10),
    D12("d12", 12),
    D20("d20", 20),
    D100("d100", 100);

    val isCoin: Boolean get() = this == COIN
}

/** One die after rolling. Numbered dice give 1..sides (a d10 gives 1-10, a d100 gives 1-100). */
data class DieRoll(val type: DieType, val value: Int) {
    val isHeads: Boolean get() = type.isCoin && value == 1
    val text: String get() = if (type.isCoin) (if (isHeads) "Heads" else "Tails") else value.toString()
}

/** Everything one press of Roll produced. Coins are listed but never added to the total. */
data class RollResult(val rolls: List<DieRoll>) {
    val numbered: List<DieRoll> get() = rolls.filterNot { it.type.isCoin }
    val coins: List<DieRoll> get() = rolls.filter { it.type.isCoin }
    val total: Int get() = numbered.sumOf { it.value }
    val heads: Int get() = coins.count { it.isHeads }
    val tails: Int get() = coins.size - heads

    /** What was rolled, e.g. "3× d4 + 1× d20". */
    fun describe(): String = byType.joinToString(" + ") { (t, r) -> "${r.size}× ${t.label}" }

    /** Rolls grouped by die type, in button order. */
    val byType: List<Pair<DieType, List<DieRoll>>>
        get() = DieType.entries.mapNotNull { t ->
            rolls.filter { it.type == t }.takeIf { it.isNotEmpty() }?.let { t to it }
        }
}

/** The dice waiting to be rolled, e.g. 3 x d4 + 1 x d20. Immutable: every change returns a new pool. */
data class DicePool(val counts: Map<DieType, Int> = emptyMap()) {
    val isEmpty: Boolean get() = size == 0
    val size: Int get() = counts.values.sum()

    fun count(type: DieType): Int = counts[type] ?: 0

    fun add(type: DieType): DicePool =
        if (size >= MAX_DICE) this else copy(counts = counts + (type to count(type) + 1))

    fun removeOne(type: DieType): DicePool {
        val n = count(type)
        return when {
            n <= 0 -> this
            n == 1 -> copy(counts = counts - type)
            else -> copy(counts = counts + (type to n - 1))
        }
    }

    fun clear(): DicePool = DicePool()

    /** Types in the pool, in button order. */
    val entries: List<Pair<DieType, Int>>
        get() = DieType.entries.mapNotNull { t -> count(t).takeIf { it > 0 }?.let { t to it } }

    /** "3× d4 + 1× d20" */
    fun describe(): String = entries.joinToString(" + ") { (t, n) -> "$n× ${t.label}" }

    fun roll(random: Random = Random.Default): RollResult = RollResult(
        entries.flatMap { (t, n) -> List(n) { DieRoll(t, random.nextInt(1, t.sides + 1)) } },
    )

    companion object {
        /** Keeps every result readable on one screen without scrolling. */
        const val MAX_DICE = 30
    }
}
