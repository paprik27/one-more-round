package com.patrik.boardgames.games.jamb

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class JambTest {
    private fun box(c: JambColumn, r: JambRow) = JambBox(c, r)
    private fun column(c: JambColumn, points: Int = 5) = JambRow.entries.associate { box(c, it) to points }

    @Test fun combinationsWithFiveDice() {
        assertEquals(6, jambScore(JambRow.Twos, listOf(2, 2, 2, 4, 6)))
        assertEquals(22, jambScore(JambRow.Tris, listOf(4, 4, 4, 2, 1)))
        assertEquals(35, jambScore(JambRow.Skala, listOf(5, 4, 3, 2, 1)))
        assertEquals(45, jambScore(JambRow.Skala, listOf(2, 3, 4, 5, 6)))
        assertEquals(0, jambScore(JambRow.Skala, listOf(1, 2, 3, 4, 6)))
        assertEquals(49, jambScore(JambRow.Full, listOf(3, 3, 3, 5, 5)))
        assertEquals(0, jambScore(JambRow.Full, listOf(3, 3, 3, 3, 3)))
        assertEquals(60, jambScore(JambRow.Poker, listOf(5, 5, 5, 5, 6)))
        assertEquals(70, jambScore(JambRow.Jamb, listOf(4, 4, 4, 4, 4)))
        assertEquals(0, jambScore(JambRow.Jamb, listOf(4, 4, 4, 4, 5)))
    }

    @Test fun sixDiceCountTheBestFive() {
        assertEquals(30, jambScore(JambRow.Sixes, List(6) { 6 }))
        assertEquals(25, jambScore(JambRow.Max, listOf(6, 6, 6, 1, 4, 3)))
        assertEquals(14, jambScore(JambRow.Min, listOf(6, 5, 1, 1, 4, 3)))
        assertEquals(45, jambScore(JambRow.Skala, listOf(1, 2, 3, 4, 5, 6)))
        assertEquals(6 * 3 + 2 * 2 + 30, jambScore(JambRow.Full, listOf(2, 2, 2, 6, 6, 6)).also { assertEquals(52, it) })
        assertEquals(80, jambScore(JambRow.Jamb, listOf(6, 6, 6, 6, 6, 1)))
    }

    @Test fun pickerOffersExactlyWhatDiceCanScore() {
        for (n in 5..6) {
            var throws = listOf(emptyList<Int>())
            repeat(n) { throws = throws.flatMap { t -> ((t.lastOrNull() ?: 1)..6).map { t + it } } }
            for (row in JambRow.entries) {
                val offered = jambOptions(row).map { it.points }
                val possible = throws.map { jambScore(row, it) }.toSet()
                assertEquals("no duplicates in $row", offered.size, offered.toSet().size)
                assertTrue("$row with $n dice", offered.containsAll(possible))
                // Five dice give every offered score (0 in a number box means none of that face).
                if (n == 5) assertEquals("$row", offered.toSet(), possible)
            }
        }
    }

    @Test fun downAndUpGoInOrderFreeDoesNot() {
        var s = JambSheet()
        assertTrue(s.isOpen(box(JambColumn.Down, JambRow.Ones)))
        assertFalse(s.isOpen(box(JambColumn.Down, JambRow.Twos)))
        assertTrue(s.isOpen(box(JambColumn.Up, JambRow.Jamb)))
        assertFalse(s.isOpen(box(JambColumn.Up, JambRow.Ones)))
        assertTrue(s.isOpen(box(JambColumn.Free, JambRow.Max)))
        s = s.with(box(JambColumn.Down, JambRow.Ones), 0)
        assertTrue(s.isOpen(box(JambColumn.Down, JambRow.Twos)))
        assertFalse(s.isOpen(box(JambColumn.Down, JambRow.Ones)))
    }

    @Test fun totals() {
        val c = JambColumn.Free
        var s = JambSheet()
        JambRow.numbers.forEach { s = s.with(box(c, it), it.face!! * 3) } // 63 + 30
        assertEquals(93, s.upper(c))
        assertNull(s.middle(c))
        s = s.with(box(c, JambRow.Max), 28).with(box(c, JambRow.Min), 8)
        assertEquals((28 - 8) * 3, s.middle(c))
        s = s.with(box(c, JambRow.Jamb), 80)
        assertEquals(93 + 60 + 80, s.total)
    }

    @Test fun bonusStartsAtSixty() {
        val c = JambColumn.Free
        fun with(sixes: Int) = JambSheet(mapOf(box(c, JambRow.Fives) to 25, box(c, JambRow.Fours) to 5, box(c, JambRow.Sixes) to sixes))
        assertEquals(59, with(29).upper(c))
        assertEquals(90, with(30).upper(c))
    }

    @Test fun announcedBoxIsTheOnlyOneThatCanBeScored() {
        val vm = JambViewModel(InMemoryJambStore(settings = JambSettings(virtualDice = true)), Random(1))
        val tris = box(JambColumn.Announce, JambRow.Tris)
        assertFalse(vm.game.canAnnounce(tris))
        vm.roll()
        vm.tapWithDice(tris)
        assertEquals(JambRow.Tris, vm.game.turn.announced)
        vm.tapWithDice(box(JambColumn.Free, JambRow.Max))
        assertTrue(vm.game.sheet.scores.isEmpty())
        vm.roll()
        vm.tapWithDice(tris)
        assertEquals(setOf(tris), vm.game.sheet.scores.keys)
        assertFalse(vm.game.turn.started)
    }

    @Test fun announcingIsOnlyPossibleAfterTheFirstThrow() {
        val vm = JambViewModel(InMemoryJambStore(settings = JambSettings(virtualDice = true)), Random(1))
        vm.roll(); vm.roll()
        vm.tapWithDice(box(JambColumn.Announce, JambRow.Tris))
        assertNull(vm.game.turn.announced)
        assertTrue(vm.game.sheet.scores.isEmpty())
    }

    @Test fun mustAnnounceWhenOnlyThatColumnIsLeft() {
        val full = JambSheet(column(JambColumn.Down) + column(JambColumn.Up) + column(JambColumn.Free))
        val game = JambGame(sheets = listOf(full) + List(5) { JambSheet() })
        val vm = JambViewModel(InMemoryJambStore(game, JambSettings(virtualDice = true)), Random(1))
        vm.roll()
        assertTrue(vm.game.needsAnnouncement())
        assertFalse(vm.game.canRoll())
        vm.tapWithDice(box(JambColumn.Announce, JambRow.Max))
        assertTrue(vm.game.canRoll())
    }

    @Test fun heldDiceStayAndThereAreThreeThrows() {
        val vm = JambViewModel(InMemoryJambStore(settings = JambSettings(virtualDice = true, extraDie = true)), Random(7))
        vm.roll()
        assertEquals(6, vm.game.turn.dice.size)
        val first = vm.game.turn.dice
        vm.toggleHold(0); vm.toggleHold(3)
        repeat(5) { vm.roll() }
        assertEquals(3, vm.game.turn.rolls)
        assertEquals(first[0], vm.game.turn.dice[0])
        assertEquals(first[3], vm.game.turn.dice[3])
    }

    @Test fun undoBringsBackTheDiceButNotAfterThrowing() {
        val vm = JambViewModel(InMemoryJambStore(settings = JambSettings(virtualDice = true, players = 2)), Random(3))
        vm.roll()
        val before = vm.game
        vm.tapWithDice(box(JambColumn.Free, JambRow.Max))
        assertEquals(1, vm.game.current)
        vm.undo()
        assertEquals(before, vm.game)
        vm.tapWithDice(box(JambColumn.Free, JambRow.Max))
        vm.roll()
        assertFalse(vm.canUndo)
    }

    @Test fun realDiceEntryCorrectionAndNextPlayer() {
        val vm = JambViewModel(InMemoryJambStore(settings = JambSettings(players = 2)))
        val ones = box(JambColumn.Down, JambRow.Ones)
        vm.enter(ones, 3)
        assertEquals(1, vm.game.current)
        vm.showPlayer(0)
        vm.enter(ones, 4)
        assertEquals(0, vm.game.current)
        assertEquals(4, vm.game.sheet.total)
        vm.enter(box(JambColumn.Down, JambRow.Sixes), 6) // not its turn yet
        assertEquals(4, vm.game.sheet.total)
    }

    @Test fun wholeVirtualGameReachesTheEnd() {
        val vm = JambViewModel(InMemoryJambStore(settings = JambSettings(virtualDice = true, players = 3)), Random(11))
        var turns = 0
        while (!vm.game.isOver(3)) {
            vm.roll()
            val boxes = JambColumn.entries.flatMap { c -> JambRow.entries.map { box(c, it) } }
            if (vm.game.needsAnnouncement()) vm.tapWithDice(boxes.first { vm.game.canAnnounce(it) })
            vm.tapWithDice(boxes.first { vm.game.canScore(it) })
            turns++
        }
        assertEquals(3 * 52, turns)
        assertFalse(vm.game.canRoll())
    }

    @Test fun gameSurvivesSaving() {
        val sheet = JambSheet(mapOf(box(JambColumn.Down, JambRow.Ones) to 3, box(JambColumn.Announce, JambRow.Jamb) to 0))
        assertEquals(sheet, decodeSheet(encodeSheet(sheet)))
        assertEquals(JambSheet(), decodeSheet(""))
        val turn = JambTurn(listOf(1, 2, 3, 4, 5), setOf(0, 2), 2, JambRow.Skala)
        assertEquals(turn, decodeTurn(encodeTurn(turn)))
        assertEquals(JambTurn(), decodeTurn(encodeTurn(JambTurn())))
        assertEquals(JambTurn(), decodeTurn(""))
    }
}
