package com.patrik.boardgames.games.mtg

import android.content.Context

/** Where the current life-counter game is kept, so it survives closing the app. */
interface MtgStore {
    fun load(): MtgGame
    fun save(game: MtgGame)
}

class PrefsMtgStore(context: Context) : MtgStore {
    private val prefs = context.applicationContext.getSharedPreferences("mtg", Context.MODE_PRIVATE)

    override fun load() = MtgGame(
        startingLife = prefs.getInt("startingLife", 20),
        players = decodePlayers(prefs.getString("players", "") ?: ""),
    )

    override fun save(game: MtgGame) {
        prefs.edit()
            .putInt("startingLife", game.startingLife)
            .putString("players", encodePlayers(game.players))
            .apply()
    }
}

class InMemoryMtgStore(var game: MtgGame = MtgGame()) : MtgStore {
    override fun load() = game
    override fun save(game: MtgGame) { this.game = game }
}
