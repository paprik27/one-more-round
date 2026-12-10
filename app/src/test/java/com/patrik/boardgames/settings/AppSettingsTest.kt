package com.patrik.boardgames.settings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test

class AppSettingsTest {
    private val ids = listOf("seven_wonders", "poker", "dice")

    @Test fun defaultOrderIsRegistryOrder() {
        assertEquals(ids, AppSettings().orderedIds(ids))
    }

    @Test fun moveUpAndDown() {
        val s = AppSettings().move("dice", -1, ids)
        assertEquals(listOf("seven_wonders", "dice", "poker"), s.orderedIds(ids))
        assertEquals(listOf("seven_wonders", "poker", "dice"), s.move("dice", +1, ids).orderedIds(ids))
    }

    @Test fun moveOffTheEndDoesNothing() {
        val s = AppSettings()
        assertSame(s, s.move("seven_wonders", -1, ids))
        assertSame(s, s.move("dice", +1, ids))
    }

    @Test fun newGamesAppendAndRemovedGamesDrop() {
        val s = AppSettings(gameOrder = listOf("dice", "gone", "poker"))
        assertEquals(listOf("dice", "poker", "seven_wonders"), s.orderedIds(ids))
    }

    @Test fun hiddenGamesLeaveHomeButKeepTheirPlace() {
        val s = AppSettings(gameOrder = listOf("dice", "poker", "seven_wonders")).setHidden("poker", true)
        assertEquals(listOf("dice", "seven_wonders"), s.visibleIds(ids))
        assertEquals(listOf("dice", "poker", "seven_wonders"), s.setHidden("poker", false).visibleIds(ids))
    }
}
