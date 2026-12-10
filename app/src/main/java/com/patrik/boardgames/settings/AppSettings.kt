package com.patrik.boardgames.settings

/** Font style for the whole app. These are the phone's built-in font families, so no download is needed. */
enum class FontChoice(val label: String) {
    Standard("Standard"),
    Serif("Serif"),
    Typewriter("Typewriter"),
    Handwritten("Handwritten"),
}

/** How big text is, on top of the phone's own font size setting. */
enum class TextSizeChoice(val label: String, val scale: Float) {
    Small("Small", 0.9f),
    Normal("Normal", 1f),
    Large("Large", 1.15f),
    ExtraLarge("Extra large", 1.3f),
}

/** Accent colour for buttons, highlights and switches. [argb] is null for "follow the phone's wallpaper colours". */
enum class AccentChoice(val label: String, val argb: Long?) {
    Phone("Phone colours", null),
    Gold("Gold", 0xFFF0BD7A),
    Blue("Blue", 0xFF8AB4F8),
    Green("Green", 0xFF81C995),
    Red("Red", 0xFFF28B82),
    Purple("Purple", 0xFFC58AF9),
    Teal("Teal", 0xFF78D9EC),
    Pink("Pink", 0xFFFF8BCB),
}

/** The app always stays dark; this only picks how dark the background is. */
enum class BackgroundChoice(val label: String) {
    Dark("Dark"),
    Black("Pure black"),
}

data class AppSettings(
    val font: FontChoice = FontChoice.Standard,
    val textSize: TextSizeChoice = TextSizeChoice.Normal,
    val accent: AccentChoice = AccentChoice.Phone,
    val background: BackgroundChoice = BackgroundChoice.Dark,
    /** Keep the screen from turning off while a game is open. */
    val keepAwake: Boolean = true,
    /** Turn on Do Not Disturb while a game is open (needs the phone's permission). */
    val blockNotifications: Boolean = false,
    /** Game ids in the order the user picked. Ids not listed go at the end in registry order. */
    val gameOrder: List<String> = emptyList(),
    val hiddenGames: Set<String> = emptySet(),
) {
    /** All known game ids in display order: saved order first (unknown ids dropped), new games appended. */
    fun orderedIds(allIds: List<String>): List<String> {
        val known = gameOrder.filter { it in allIds }.distinct()
        return known + allIds.filter { it !in known }
    }

    fun visibleIds(allIds: List<String>): List<String> = orderedIds(allIds).filter { it !in hiddenGames }

    /** Moves [id] one place up (delta = -1) or down (delta = +1) in the full order. */
    fun move(id: String, delta: Int, allIds: List<String>): AppSettings {
        val order = orderedIds(allIds).toMutableList()
        val from = order.indexOf(id)
        val to = from + delta
        if (from < 0 || to !in order.indices) return this
        order.removeAt(from)
        order.add(to, id)
        return copy(gameOrder = order)
    }

    fun setHidden(id: String, hidden: Boolean): AppSettings =
        copy(hiddenGames = if (hidden) hiddenGames + id else hiddenGames - id)
}
