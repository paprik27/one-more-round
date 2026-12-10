package com.patrik.boardgames.settings

import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.provider.Settings

/**
 * Turns on Do Not Disturb (alarms only) while a game is open, and puts back whatever the phone had before.
 * What the phone had is written down, so if the app is killed mid-game it is still restored on the next launch.
 */
class GameDnd(context: Context) {
    private val app = context.applicationContext
    private val nm = app.getSystemService(NotificationManager::class.java)
    private val prefs = app.getSharedPreferences("dnd", Context.MODE_PRIVATE)

    val hasPermission: Boolean get() = nm.isNotificationPolicyAccessGranted

    /** Opens the phone's "Do Not Disturb access" list, where the user allows this app. */
    fun openPermissionScreen(context: Context) {
        context.startActivity(
            Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    }

    fun start() {
        if (!hasPermission || prefs.contains(KEY_PREVIOUS)) return
        val previous = nm.currentInterruptionFilter
        // Already silenced by the user: leave it alone and don't touch it on the way out either.
        if (previous == NotificationManager.INTERRUPTION_FILTER_ALARMS ||
            previous == NotificationManager.INTERRUPTION_FILTER_NONE
        ) return
        prefs.edit().putInt(KEY_PREVIOUS, previous).commit()
        nm.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_ALARMS)
    }

    fun stop() {
        if (!prefs.contains(KEY_PREVIOUS)) return
        val previous = prefs.getInt(KEY_PREVIOUS, NotificationManager.INTERRUPTION_FILTER_ALL)
        // Only restore if Do Not Disturb is still the way we left it; the user may have changed it themselves.
        if (hasPermission && nm.currentInterruptionFilter == NotificationManager.INTERRUPTION_FILTER_ALARMS) {
            nm.setInterruptionFilter(previous)
        }
        prefs.edit().remove(KEY_PREVIOUS).commit()
    }

    private companion object {
        const val KEY_PREVIOUS = "previousFilter"
    }
}
