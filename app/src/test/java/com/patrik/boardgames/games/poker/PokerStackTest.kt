package com.patrik.boardgames.games.poker

import org.junit.Assert.assertEquals
import org.junit.Test

class PokerStackTest {
    @Test fun startsAtZeroAndBetIsCappedUntilBuyIn() {
        val s = PokerStack()
        assertEquals(0, s.total)
        assertEquals(0, s.addToBet(5).bet)
        val bought = s.buyIn(100)
        assertEquals(100, bought.total)
        assertEquals(100, bought.boughtIn)
    }

    @Test fun betSplitsOffTheTotal() {
        val s = PokerStack().buyIn(100).addToBet(10).addToBet(5).addToBet(2).addToBet(1)
        assertEquals(18, s.bet)
        assertEquals(82, s.behind)
        assertEquals(100, s.total)
    }

    @Test fun betIsClampedToStack() {
        assertEquals(30, PokerStack().buyIn(30).addToBet(50).bet)
        assertEquals(0, PokerStack(total = 30, bet = 1).addToBet(-5).bet)
        assertEquals(30, PokerStack().buyIn(30).allIn().bet)
    }

    @Test fun wonPotReplacesBetWithPotAndLostRemovesBet() {
        val s = PokerStack().buyIn(100).withBet(20)
        assertEquals(PokerStack(total = 160, boughtIn = 100), s.wonPot(80))
        assertEquals(PokerStack(total = 80, boughtIn = 100), s.lost())
        assertEquals(60, s.wonPot(80).profit)
    }

    @Test fun undoAndNewGame() {
        val vm = PokerViewModel()
        vm.buyIn(50)
        vm.addToBet(10)
        vm.lost()
        assertEquals(40, vm.stack.total)
        vm.undo()
        assertEquals(PokerStack(total = 50, bet = 10, boughtIn = 50), vm.stack)
        vm.newGame()
        assertEquals(PokerStack(), vm.stack)
    }
}

class PokerPersistenceTest {
    @Test fun stackSurvivesANewViewModel() {
        val store = InMemoryPokerStore()
        PokerViewModel(store).apply {
            buyIn(20)
            addToBet(5)
            wonPot(15)
        }
        val reopened = PokerViewModel(store)
        assertEquals(PokerStack(total = 30, bet = 0, boughtIn = 20), reopened.stack)
        assertEquals(20, reopened.lastBuyIn)
    }
}
