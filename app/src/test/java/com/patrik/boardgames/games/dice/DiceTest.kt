package com.patrik.boardgames.games.dice

import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DiceTest {
    @Test
    fun tappingD4ThreeTimesGivesThreeD4() {
        val pool = DicePool().add(DieType.D4).add(DieType.D4).add(DieType.D4).add(DieType.D20)
        assertEquals(3, pool.count(DieType.D4))
        assertEquals(4, pool.size)
        assertEquals("3× d4 + 1× d20", pool.describe())
    }

    @Test
    fun removeOneAndClear() {
        val pool = DicePool().add(DieType.D6).add(DieType.D6).removeOne(DieType.D6)
        assertEquals(1, pool.count(DieType.D6))
        assertTrue(pool.removeOne(DieType.D6).isEmpty)
        assertTrue(pool.removeOne(DieType.D8).count(DieType.D8) == 0)
        assertTrue(pool.clear().isEmpty)
    }

    @Test
    fun rollsStayInRangeAndCountMatches() {
        var pool = DicePool()
        DieType.entries.forEach { t -> repeat(5) { pool = pool.add(t) } }
        val random = Random(42)
        repeat(200) {
            val r = pool.roll(random)
            assertEquals(pool.size, r.rolls.size)
            r.rolls.forEach { assertTrue(it.value in 1..it.type.sides) }
        }
    }

    @Test
    fun coinsAreNotInTotal() {
        val r = RollResult(
            listOf(
                DieRoll(DieType.COIN, 1),
                DieRoll(DieType.COIN, 2),
                DieRoll(DieType.D6, 4),
                DieRoll(DieType.D20, 17),
            ),
        )
        assertEquals(21, r.total)
        assertEquals(1, r.heads)
        assertEquals(1, r.tails)
        assertEquals("Heads", r.coins[0].text)
    }

    @Test
    fun rollingEmptiesThePoolAndKeepsTheResult() {
        val vm = DiceViewModel()
        repeat(3) { vm.add(DieType.D4) }
        vm.add(DieType.D20)
        vm.roll()
        assertTrue(vm.pool.isEmpty)
        assertEquals(4, vm.result!!.rolls.size)
        assertEquals("3× d4 + 1× d20", vm.result!!.describe())
    }

    @Test
    fun poolIsCapped() {
        var pool = DicePool()
        repeat(DicePool.MAX_DICE + 10) { pool = pool.add(DieType.D6) }
        assertEquals(DicePool.MAX_DICE, pool.size)
    }
}
