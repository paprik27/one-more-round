package com.patrik.boardgames.games.bela

import android.content.Context

/** Where the current Bela game is kept, so it survives closing the app. */
interface BelaStore {
    fun load(): BelaGame
    fun save(game: BelaGame)
}

/** One hand as "called,miCards,miZvanja,viZvanja,bela,stiglja"; hands joined with ';'. */
internal fun encodeHands(hands: List<HandInput>): String = hands.joinToString(";") { h ->
    listOf(h.called.name, h.miCards, h.miZvanja, h.viZvanja, h.bela?.name ?: "-", h.stiglja?.name ?: "-")
        .joinToString(",")
}

internal fun decodeHands(text: String): List<HandInput> = text.split(';').mapNotNull { part ->
    val f = part.split(',')
    if (f.size != 6) return@mapNotNull null
    runCatching {
        HandInput(
            called = Team.valueOf(f[0]),
            miCards = f[1].toInt(),
            miZvanja = f[2].toInt(),
            viZvanja = f[3].toInt(),
            bela = f[4].takeIf { it != "-" }?.let(Team::valueOf),
            stiglja = f[5].takeIf { it != "-" }?.let(Team::valueOf),
        )
    }.getOrNull()
}

class PrefsBelaStore(context: Context) : BelaStore {
    private val prefs = context.applicationContext.getSharedPreferences("bela", Context.MODE_PRIVATE)

    override fun load() = BelaGame(
        hands = decodeHands(prefs.getString("hands", "") ?: ""),
        target = prefs.getInt("target", 1001),
    )

    override fun save(game: BelaGame) {
        prefs.edit().putString("hands", encodeHands(game.hands)).putInt("target", game.target).apply()
    }
}

class InMemoryBelaStore(var game: BelaGame = BelaGame()) : BelaStore {
    override fun load() = game
    override fun save(game: BelaGame) { this.game = game }
}
