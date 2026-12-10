package com.patrik.boardgames.games.counter

import com.patrik.boardgames.games.GameRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

class CounterTest {
    @Test fun counterIsInRegistry() {
        assertNotNull(GameRegistry.byId("counter"))
    }

    @Test fun numberShrinksAsItGetsLonger() {
        assertEquals(160, counterTextSize(0))
        assertEquals(160, counterTextSize(-99))
        assertEquals(128, counterTextSize(1000))
        assertEquals(72, counterTextSize(-1_000_000))
    }
}
