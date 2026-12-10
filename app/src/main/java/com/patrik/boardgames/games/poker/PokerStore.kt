package com.patrik.boardgames.games.poker

import android.content.Context

/** Where the poker stack is kept between app launches. */
interface PokerStore {
    fun load(): Saved
    fun save(saved: Saved)

    data class Saved(val stack: PokerStack = PokerStack(), val lastBuyIn: Int? = null)
}

/** Saved in the app's private preferences, so it survives closing the app or rebooting the phone. */
class PrefsPokerStore(context: Context) : PokerStore {
    private val prefs = context.applicationContext.getSharedPreferences("poker", Context.MODE_PRIVATE)

    override fun load(): PokerStore.Saved = PokerStore.Saved(
        stack = PokerStack(
            total = prefs.getInt("total", 0),
            bet = prefs.getInt("bet", 0),
            boughtIn = prefs.getInt("boughtIn", 0),
        ),
        lastBuyIn = prefs.getInt("lastBuyIn", -1).takeIf { it >= 0 },
    )

    override fun save(saved: PokerStore.Saved) {
        prefs.edit()
            .putInt("total", saved.stack.total)
            .putInt("bet", saved.stack.bet)
            .putInt("boughtIn", saved.stack.boughtIn)
            .putInt("lastBuyIn", saved.lastBuyIn ?: -1)
            .apply()
    }
}

/** Keeps nothing; for tests and previews. */
class InMemoryPokerStore(var saved: PokerStore.Saved = PokerStore.Saved()) : PokerStore {
    override fun load() = saved
    override fun save(saved: PokerStore.Saved) { this.saved = saved }
}
