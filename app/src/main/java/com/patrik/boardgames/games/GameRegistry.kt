package com.patrik.boardgames.games

import androidx.compose.runtime.Composable
import com.patrik.boardgames.home.GameIcon
import com.patrik.boardgames.games.bela.BelaScreen
import com.patrik.boardgames.games.counter.CounterScreen
import com.patrik.boardgames.games.dice.DiceScreen
import com.patrik.boardgames.games.jamb.JambScreen
import com.patrik.boardgames.games.mtg.MtgScreen
import com.patrik.boardgames.games.poker.PokerScreen
import com.patrik.boardgames.games.sevenwonders.SevenWondersScreen
import com.patrik.boardgames.games.waterdeep.WaterdeepScreen

/** One entry on the home screen: a game helper or a tool such as a dice roller. */
class GameEntry(
    val id: String,
    val title: String,
    val subtitle: String,
    val content: @Composable (onBack: () -> Unit) -> Unit,
    /** Small generic symbol shown on the home screen tile. */
    val icon: GameIcon = GameIcon.Generic,
)

/** Add new games or tools here and they show up on the home screen. */
object GameRegistry {
    val all: List<GameEntry> = listOf(
        GameEntry(
            id = "seven_wonders",
            title = "7 Wonders",
            subtitle = "End-of-game score counter",
            content = { onBack -> SevenWondersScreen(onBack = onBack) },
            icon = GameIcon.Pyramid,
        ),
        GameEntry(
            id = "poker",
            title = "Poker",
            subtitle = "Chip counter: buy in, bet, won or lost",
            content = { onBack -> PokerScreen(onBack = onBack) },
            icon = GameIcon.Chip,
        ),
        GameEntry(
            id = "dice",
            title = "Dice",
            subtitle = "Coin, d4, d6, d8, d10, d12, d20, d100",
            content = { onBack -> DiceScreen(onBack = onBack) },
            icon = GameIcon.Die,
        ),
        GameEntry(
            id = "bela",
            title = "Bela",
            subtitle = "Mi : Vi, zvanja, pad i štiglja",
            content = { onBack -> BelaScreen(onBack = onBack) },
            icon = GameIcon.Cards,
        ),
        GameEntry(
            id = "jamb",
            title = "Jamb",
            subtitle = "Dolje, gore, slobodno, najava",
            content = { onBack -> JambScreen(onBack = onBack) },
            icon = GameIcon.Sheet,
        ),
        GameEntry(
            id = "mtg_life",
            title = "Magic the Gathering",
            subtitle = "Life counter: 2–10 players, poison, commander damage",
            content = { onBack -> MtgScreen(onBack = onBack) },
            icon = GameIcon.Heart,
        ),
        GameEntry(
            id = "waterdeep",
            title = "Lords of Waterdeep",
            subtitle = "Adventurers, gold, VP, quests, rounds, final scoring",
            content = { onBack -> WaterdeepScreen(onBack = onBack) },
            icon = GameIcon.Tower,
        ),
        GameEntry(
            id = "counter",
            title = "Counter",
            subtitle = "One big number: −10 −5 −1 +1 +5 +10",
            content = { onBack -> CounterScreen(onBack = onBack) },
            icon = GameIcon.Tally,
        ),
        // Next: other games...
    )

    fun byId(id: String): GameEntry? = all.firstOrNull { it.id == id }
}
