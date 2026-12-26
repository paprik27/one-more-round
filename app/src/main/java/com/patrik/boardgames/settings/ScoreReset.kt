package com.patrik.boardgames.settings

import android.content.Context
import java.io.File

/**
 * Wipes every game's saved scores and state. Each game keeps its own SharedPreferences file, so this clears
 * all of them except the app's own settings, which means new games are covered without being listed here.
 */
object ScoreReset {
    /** Preference files that are not scores and must survive a reset. */
    private val KEEP = setOf("settings", "dnd", "jamb_settings")

    fun resetAll(context: Context) {
        val dir = File(context.applicationInfo.dataDir, "shared_prefs")
        val names = dir.listFiles().orEmpty()
            .map { it.name }
            .filter { it.endsWith(".xml") }
            .map { it.removeSuffix(".xml") }
        for (name in names) {
            if (name in KEEP) continue
            context.getSharedPreferences(name, Context.MODE_PRIVATE).edit().clear().commit()
        }
    }
}
