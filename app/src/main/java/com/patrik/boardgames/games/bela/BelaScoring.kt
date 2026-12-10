package com.patrik.boardgames.games.bela

/** The two teams at the table, named the way they are on a Bela score sheet. */
enum class Team(val label: String) {
    Mi("Mi"), Vi("Vi");

    val other: Team get() = if (this == Mi) Vi else Mi
}

/** Card points in one hand: 152 in the cards plus 10 for the last trick. */
const val HAND_POINTS = 162

/** Extra points for taking every trick (štiglja). */
const val STIGLJA_BONUS = 90

/** Bela: king and queen of trumps in one hand. */
const val BELA_POINTS = 20

/**
 * What the players enter for one hand.
 * [miCards] are Mi's card points (last trick included); Vi gets the rest of 162.
 * [miZvanja]/[viZvanja] are declarations without bela, which is [bela] (the team that had it, if any).
 */
data class HandInput(
    val called: Team,
    val miCards: Int,
    val miZvanja: Int = 0,
    val viZvanja: Int = 0,
    val bela: Team? = null,
    val stiglja: Team? = null,
) {
    fun zvanja(team: Team) = if (team == Team.Mi) miZvanja else viZvanja
}

data class HandResult(val mi: Int, val vi: Int, val pad: Boolean, val stiglja: Team?) {
    fun points(team: Team) = if (team == Team.Mi) mi else vi
}

/**
 * Scores one hand.
 * - Štiglja: that team takes all 162 plus 90; the other team took no trick, so its zvanja don't count.
 * - Pad: the team that called trumps must end with more than the other team (zvanja and bela included).
 *   With the same or fewer points it falls, and the other team gets everything in the hand.
 */
fun score(h: HandInput): HandResult {
    val cards = when (h.stiglja) {
        Team.Mi -> HAND_POINTS
        Team.Vi -> 0
        null -> h.miCards.coerceIn(0, HAND_POINTS)
    }
    fun raw(team: Team): Int {
        if (h.stiglja == team.other) return 0
        val teamCards = if (team == Team.Mi) cards else HAND_POINTS - cards
        val bonus = if (h.stiglja == team) STIGLJA_BONUS else 0
        val bela = if (h.bela == team) BELA_POINTS else 0
        return teamCards + bonus + h.zvanja(team) + bela
    }
    val mi = raw(Team.Mi)
    val vi = raw(Team.Vi)
    val callerPoints = if (h.called == Team.Mi) mi else vi
    val otherPoints = if (h.called == Team.Mi) vi else mi
    if (callerPoints <= otherPoints) {
        val all = mi + vi
        return if (h.called == Team.Mi) HandResult(0, all, pad = true, h.stiglja)
        else HandResult(all, 0, pad = true, h.stiglja)
    }
    return HandResult(mi, vi, pad = false, h.stiglja)
}

/** A whole game: the hands played so far and the score to reach. */
data class BelaGame(val hands: List<HandInput> = emptyList(), val target: Int = 1001) {
    val results: List<HandResult> get() = hands.map(::score)
    val mi: Int get() = results.sumOf { it.mi }
    val vi: Int get() = results.sumOf { it.vi }
    fun total(team: Team) = if (team == Team.Mi) mi else vi

    /** Game ends once a team reaches the target; if both do, the higher total wins (a tie plays on). */
    val winner: Team?
        get() = when {
            mi < target && vi < target -> null
            mi > vi -> Team.Mi
            vi > mi -> Team.Vi
            else -> null
        }
}
