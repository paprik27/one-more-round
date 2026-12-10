package com.patrik.boardgames.games.poker

/**
 * One player's chips. [total] is everything they own; [bet] is the part split off for the
 * current hand, so [behind] = total - bet is what is left in front of them.
 * Every game starts at 0: players add chips with [buyIn], and [boughtIn] tracks how much
 * they paid in so the screen can show their profit.
 */
data class PokerStack(val total: Int = 0, val bet: Int = 0, val boughtIn: Int = 0) {
    val behind: Int get() = total - bet
    val profit: Int get() = total - boughtIn

    /** Sets the bet, clamped between 0 and the whole stack (all in). */
    fun withBet(amount: Int): PokerStack = copy(bet = amount.coerceIn(0, total.coerceAtLeast(0)))

    fun addToBet(delta: Int): PokerStack = withBet(bet + delta)

    fun allIn(): PokerStack = withBet(total)

    fun buyIn(amount: Int): PokerStack {
        val a = amount.coerceAtLeast(0)
        return copy(total = total + a, boughtIn = boughtIn + a)
    }

    /** Won a pot of [pot] chips in total (your own bet included). */
    fun wonPot(pot: Int): PokerStack = copy(total = total - bet + pot.coerceAtLeast(0), bet = 0)

    fun lost(): PokerStack = copy(total = total - bet, bet = 0)
}
