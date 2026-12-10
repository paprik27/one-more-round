package com.patrik.boardgames.games.bela

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BelaScoringTest {
    @Test fun plainHandSplits162() {
        val r = score(HandInput(Team.Mi, miCards = 92))
        assertEquals(HandResult(92, 70, pad = false, stiglja = null), r)
    }

    @Test fun zvanjaAndBelaAreAdded() {
        val r = score(HandInput(Team.Vi, miCards = 60, miZvanja = 20, viZvanja = 50, bela = Team.Vi))
        assertEquals(80, r.mi)
        assertEquals(102 + 50 + 20, r.vi)
        assertFalse(r.pad)
    }

    @Test fun callerWithFewerPointsFallsAndOpponentsTakeEverything() {
        val r = score(HandInput(Team.Mi, miCards = 70, miZvanja = 20, viZvanja = 0, bela = Team.Mi))
        // Mi 110 vs Vi 92 -> passes
        assertFalse(r.pad)
        val fell = score(HandInput(Team.Mi, miCards = 60, miZvanja = 20, viZvanja = 50))
        assertTrue(fell.pad)
        assertEquals(0, fell.mi)
        assertEquals(162 + 20 + 50, fell.vi)
    }

    @Test fun tieIsPad() {
        val r = score(HandInput(Team.Vi, miCards = 81))
        assertTrue(r.pad)
        assertEquals(162, r.mi)
        assertEquals(0, r.vi)
    }

    @Test fun stigljaGives252PlusZvanjaAndOpponentsZvanjaAreLost() {
        val r = score(HandInput(Team.Mi, miCards = 0, miZvanja = 50, viZvanja = 100, stiglja = Team.Mi))
        assertEquals(162 + 90 + 50, r.mi)
        assertEquals(0, r.vi)
        assertFalse(r.pad)
    }

    @Test fun gameWinnerNeedsTargetAndHigherTotal() {
        val g = BelaGame(target = 501, hands = List(3) { HandInput(Team.Mi, 162, miZvanja = 50) })
        assertEquals(636, g.mi)
        assertEquals(Team.Mi, g.winner)
        assertNull(BelaGame(target = 1001, hands = g.hands).winner)
    }

    @Test fun handsSurviveEncoding() {
        val hands = listOf(
            HandInput(Team.Mi, 92, 20, 0, Team.Vi, null),
            HandInput(Team.Vi, 0, 0, 50, null, Team.Vi),
        )
        assertEquals(hands, decodeHands(encodeHands(hands)))
        assertEquals(emptyList<HandInput>(), decodeHands(""))
    }
}
