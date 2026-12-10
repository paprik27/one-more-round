package com.patrik.boardgames.games.sevenwonders

import org.junit.Assert.assertEquals
import org.junit.Test

class ScoringTest {
    @Test fun scienceSetsAndSquares() {
        assertEquals(0, Science().points())
        assertEquals(7 + 3, Science(1, 1, 1).points())          // one set + 1+1+1
        assertEquals(9 + 4 + 1 + 7, Science(3, 2, 1).points())
        assertEquals(16, Science(4, 0, 0).points())
    }

    @Test fun wildSymbolGoesWhereItScoresMost() {
        // 2,2,1 + wild: completing a second set (2,2,2 = 12+14 = 26) beats 3,2,1 (9+4+1+7 = 21)
        assertEquals(26, Science(2, 2, 1, wild = 1).points())
        // 4,0,0 + wild: 5,0,0 = 25 beats 4,1,0 = 17
        assertEquals(25, Science(4, 0, 0, wild = 1).points())
    }

    @Test fun coinsAndDebt() {
        assertEquals(2, Category.COINS.points(8))
        assertEquals(-3, Category.DEBT.points(3))
    }

    @Test fun tiesBrokenByCoins() {
        val a = Player(1, "A", mapOf(Category.CIVILIAN to 10, Category.COINS to 3))   // 11
        val b = Player(2, "B", mapOf(Category.CIVILIAN to 9, Category.COINS to 5))    // 10
        val c = Player(3, "C", mapOf(Category.CIVILIAN to 10, Category.COINS to 5))   // 11, more coins
        val s = standings(listOf(a, b, c), emptySet())
        assertEquals(listOf("C", "A", "B"), s.map { it.player.name })
        assertEquals(listOf(1, 2, 3), s.map { it.rank })
    }

    @Test fun expansionRowsOnlyCountWhenOn() {
        val p = Player(1, "A", mapOf(Category.LEADERS to 6, Category.WONDER to 3))
        assertEquals(3, p.total(emptySet()))
        assertEquals(9, p.total(setOf(Expansion.LEADERS)))
    }
}
