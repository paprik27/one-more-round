package com.patrik.boardgames.games.mtg

/** Extra counters a player can have. [step] is how much one tap adds; [lethal] knocks the player out. */
enum class MtgCounter(val label: String, val symbol: String, val step: Int = 1, val lethal: Int? = null) {
    Poison("Poison", "☠", lethal = 10),
    Energy("Energy", "⚡"),
    Experience("Experience", "★"),
    Radiation("Radiation", "☢"),
    Tax("Commander tax", "⟳", step = 2),
}

const val COMMANDER_LETHAL = 21
const val MIN_PLAYERS = 2
const val MAX_PLAYERS = 10

data class MtgPlayer(
    val name: String,
    val life: Int,
    val counters: Map<MtgCounter, Int> = emptyMap(),
    /** Damage taken from each player's commander, by that player's seat index (own seat stays 0). */
    val commanderDamage: List<Int>,
) {
    fun counter(c: MtgCounter): Int = counters[c] ?: 0

    /** Why this player is out of the game, or null while still alive. */
    val outReason: String?
        get() = when {
            life <= 0 -> "No life"
            MtgCounter.entries.any { c -> c.lethal != null && counter(c) >= c.lethal } -> "Poison"
            commanderDamage.any { it >= COMMANDER_LETHAL } -> "Commander"
            else -> null
        }
}

data class MtgGame(val startingLife: Int = 20, val players: List<MtgPlayer> = emptyList()) {
    val started: Boolean get() = players.isNotEmpty()

    fun adjustLife(i: Int, delta: Int) = update(i) { copy(life = life + delta) }

    fun adjustCounter(i: Int, c: MtgCounter, delta: Int) =
        update(i) { copy(counters = counters + (c to (counter(c) + delta).coerceAtLeast(0))) }

    /** Commander damage is real damage, so it also comes off (or goes back onto) the player's life. */
    fun adjustCommander(i: Int, from: Int, delta: Int) = update(i) {
        val now = commanderDamage[from]
        val next = (now + delta).coerceAtLeast(0)
        copy(
            commanderDamage = commanderDamage.toMutableList().also { it[from] = next },
            life = life - (next - now),
        )
    }

    fun rename(i: Int, name: String) = update(i) { copy(name = cleanName(name)) }

    /** Same seats and names, everything else back to the start. */
    fun restart() = newGame(players.size, startingLife, players.map { it.name })

    private fun update(i: Int, change: MtgPlayer.() -> MtgPlayer): MtgGame =
        if (i !in players.indices) this
        else copy(players = players.toMutableList().also { it[i] = it[i].change() })

    companion object {
        fun newGame(count: Int, startingLife: Int, names: List<String> = emptyList()): MtgGame {
            val n = count.coerceIn(MIN_PLAYERS, MAX_PLAYERS)
            return MtgGame(
                startingLife = startingLife,
                players = List(n) { i ->
                    MtgPlayer(
                        name = names.getOrNull(i) ?: "P${i + 1}",
                        life = startingLife,
                        commanderDamage = List(n) { 0 },
                    )
                },
            )
        }

        fun cleanName(name: String) = name.filter { it != '\t' && it != '\n' }.take(14)
    }
}

/** One player per line: name, life, counters in [MtgCounter] order, commander damage; fields tab-separated. */
internal fun encodePlayers(players: List<MtgPlayer>): String = players.joinToString("\n") { p ->
    listOf(
        MtgGame.cleanName(p.name),
        p.life.toString(),
        MtgCounter.entries.joinToString(",") { p.counter(it).toString() },
        p.commanderDamage.joinToString(","),
    ).joinToString("\t")
}

internal fun decodePlayers(text: String): List<MtgPlayer> {
    if (text.isBlank()) return emptyList()
    val players = text.split('\n').map { line ->
        val f = line.split('\t')
        if (f.size != 4) return emptyList()
        runCatching {
            val counts = f[2].split(',').map(String::toInt)
            MtgPlayer(
                name = f[0],
                life = f[1].toInt(),
                counters = MtgCounter.entries.mapIndexedNotNull { i, c -> counts.getOrNull(i)?.takeIf { it != 0 }?.let { c to it } }.toMap(),
                commanderDamage = f[3].split(',').map(String::toInt),
            )
        }.getOrElse { return emptyList() }
    }
    // Damage lists must match the seat count, otherwise the save is broken: start over.
    return if (players.size in MIN_PLAYERS..MAX_PLAYERS && players.all { it.commanderDamage.size == players.size }) players
    else emptyList()
}
