package com.patrik.boardgames.games.waterdeep

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test

class WaterdeepGameTest {
    @Test
    fun newGameGivesGoldBySeatAndAgentsByPlayerCount() {
        val g = WdGame.newGame(players = 3, seat = 2)
        assertEquals(5, g.me[Stat.Gold])
        assertEquals(2, g.me[Stat.Intrigue])
        assertEquals(3, g.me[Stat.Agents])
        assertEquals(4, WdGame.newGame(2, 1).me[Stat.Agents])
        assertEquals(4, WdGame.newGame(2, 1).me[Stat.Gold])
        assertEquals(2, WdGame.newGame(5, 5).me[Stat.Agents])
        assertEquals(8, WdGame.newGame(5, 5).me[Stat.Gold])
        assertEquals(3, WdGame.newGame(3, 9).seat) // seat can't be past the last player
        assertFalse(WdGame().started)
    }

    @Test
    fun roundFiveAddsAnAgentAndGoingBackRemovesIt() {
        var g = WdGame.newGame(4, 1).setRound(4)
        assertEquals(2, g.me[Stat.Agents])
        g = g.setRound(5)
        assertEquals(3, g.me[Stat.Agents])
        g = g.setRound(8).setRound(9)
        assertEquals(8, g.round)
        assertEquals(3, g.me[Stat.Agents])
        g = g.setRound(4)
        assertEquals(2, g.me[Stat.Agents])
    }

    @Test
    fun finalScoreAddsLordCubesAndHalfGold() {
        val g = WdGame.newGame(2, 1)
            .adjust(Stat.VP, 50).adjust(Stat.Gold, 3) // 7 gold -> 3 VP
            .adjust(Stat.Cleric, 2).adjust(Stat.Rogue, 3)
            .adjust(Stat.Arcana, 2).adjust(Stat.Warfare, 1).adjust(Stat.Piety, 4)
            .setLord(Lord().toggle(QuestType.Arcana).toggle(QuestType.Warfare))
        assertEquals(12, g.me.lordBonus)
        assertEquals(50 + 12 + 5 + 3, g.me.finalScore)

        val b = g.adjust(Stat.Buildings, 2).setLord(Lord().toggleBuildings())
        assertEquals(12, b.me.lordBonus)
    }

    @Test
    fun countersNeverGoBelowZero() {
        assertEquals(0, WdGame.newGame(2, 1).adjust(Stat.Wizard, -5).me[Stat.Wizard])
    }

    @Test
    fun lordKeepsAtMostTwoTypes() {
        val l = Lord().toggle(QuestType.Arcana).toggle(QuestType.Piety).toggle(QuestType.Commerce)
        assertEquals(setOf(QuestType.Piety, QuestType.Commerce), l.types)
        assertEquals(Lord(buildings = true), l.toggleBuildings())
        assertEquals(setOf(QuestType.Arcana), Lord(buildings = true).toggle(QuestType.Arcana).types)
    }

    @Test
    fun saveRoundTrips() {
        val a = WdGame.newGame(3, 2).adjust(Stat.Fighter, 7).setLord(Lord().toggle(QuestType.Skullduggery)).me
        assertEquals(a, decodeWdPlayer(encodeWdPlayer(a)))
        val b = a.copy(lord = Lord(buildings = true))
        assertEquals(b, decodeWdPlayer(encodeWdPlayer(b)))
        assertNull(decodeWdPlayer("garbage"))
    }
}
