package com.patrik.boardgames.settings

import android.content.Context

/** Where app settings are kept between launches. */
interface SettingsStore {
    fun load(): AppSettings
    fun save(settings: AppSettings)
}

/** Saved in the app's private preferences, so settings survive closing the app or rebooting the phone. */
class PrefsSettingsStore(context: Context) : SettingsStore {
    private val prefs = context.applicationContext.getSharedPreferences("settings", Context.MODE_PRIVATE)

    override fun load(): AppSettings {
        val d = AppSettings()
        return AppSettings(
            font = enumOr(prefs.getString("font", null), d.font),
            textSize = enumOr(prefs.getString("textSize", null), d.textSize),
            accent = enumOr(prefs.getString("accent", null), d.accent),
            background = enumOr(prefs.getString("background", null), d.background),
            keepAwake = prefs.getBoolean("keepAwake", d.keepAwake),
            blockNotifications = prefs.getBoolean("blockNotifications", d.blockNotifications),
            gameOrder = prefs.getString("gameOrder", null)?.split(',')?.filter { it.isNotBlank() } ?: emptyList(),
            hiddenGames = prefs.getStringSet("hiddenGames", null)?.toSet() ?: emptySet(),
        )
    }

    override fun save(settings: AppSettings) {
        prefs.edit()
            .putString("font", settings.font.name)
            .putString("textSize", settings.textSize.name)
            .putString("accent", settings.accent.name)
            .putString("background", settings.background.name)
            .putBoolean("keepAwake", settings.keepAwake)
            .putBoolean("blockNotifications", settings.blockNotifications)
            .putString("gameOrder", settings.gameOrder.joinToString(","))
            .putStringSet("hiddenGames", settings.hiddenGames)
            .apply()
    }

    private inline fun <reified E : Enum<E>> enumOr(name: String?, default: E): E =
        enumValues<E>().firstOrNull { it.name == name } ?: default
}
