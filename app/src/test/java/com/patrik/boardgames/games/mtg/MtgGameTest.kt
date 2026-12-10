package com.patrik.boardgames.games.mtg

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MtgGameTest {
    @Test fun newGameClampsPlayersAndSetsLife() {
        val g = MtgGame.newGame(12, 40)
        assertEquals(10, g.players.size)
        assertEquals(40, g.players[9].life)
        assertEquals(10, g.players[0].commanderDamage.size)
        assertEquals(2, MtgGame.newGame(1, 20).players.size)
    }

    @Test fun commanderDamageAlsoLowersLifeAndKnocksOutAt21() {
        var g = MtgGame.newGame(4, 40)
        repeat(21) { g = g.adjustCommander(0, 2, 1) }
        assertEquals(19, g.players[0].life)
        assertEquals("Commander", g.players[0].outReason)
        g = g.adjustCommander(0, 2, -1)
        assertEquals(20, g.players[0].life)
        assertNull(g.players[0].outReason)
        // Never below 0, and life isn't touched then.
        g = MtgGame.newGame(2, 20).adjustCommander(0, 1, -1)
        assertEquals(0, g.players[0].commanderDamage[1])
        assertEquals(20, g.players[0].life)
    }

    @Test fun poisonTenIsOut() {
        var g = MtgGame.newGame(3, 20)
        repeat(10) { g = g.adjustCounter(1, MtgCounter.Poison, 1) }
        assertEquals("Poison", g.players[1].outReason)
        assertEquals(0, g.adjustCounter(2, MtgCounter.Energy, -1).players[2].counter(MtgCounter.Energy))
    }

    @Test fun lifeZeroIsOut() {
        val g = MtgGame.newGame(2, 20).adjustLife(1, -20)
        assertEquals("No life", g.players[1].outReason)
    }

    @Test fun restartKeepsNamesAndResetsEverything() {
        val g = MtgGame.newGame(3, 30).rename(0, "Ana").adjustLife(0, -5)
            .adjustCounter(0, MtgCounter.Tax, 2).restart()
        assertEquals("Ana", g.players[0].name)
        assertEquals(30, g.players[0].life)
        assertEquals(0, g.players[0].counter(MtgCounter.Tax))
    }

    @Test fun saveRoundTrip() {
        val g = MtgGame.newGame(5, 40).rename(2, "Tab\tName").adjustLife(1, -7)
            .adjustCounter(3, MtgCounter.Poison, 4).adjustCommander(4, 0, 6)
        val back = decodePlayers(encodePlayers(g.players))
        assertEquals(g.players.map { it.copy(name = MtgGame.cleanName(it.name)) }, back)
        assertEquals(emptyList<MtgPlayer>(), decodePlayers("garbage"))
        assertEquals(emptyList<MtgPlayer>(), decodePlayers(""))
    }
}
