package com.patrik.boardgames.games.waterdeep

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel


/** The colour of the thing being counted: cube colours, gold, VP, and a tint for the rest. */
private fun Stat.color(): Color = when (this) {
    Stat.Cleric -> Color(0xFFF5F5F5)
    Stat.Wizard -> Color(0xFF9C4DCC)
    Stat.Fighter -> Color(0xFFFF8F00)
    Stat.Rogue -> Color(0xFF151515)
    Stat.Gold -> Color(0xFFFFD54F)
    Stat.VP -> Color(0xFF66BB6A)
    Stat.Intrigue -> Color(0xFFB0BEC5)
    Stat.Buildings -> Color(0xFF8D6E63)
    Stat.Agents -> Color(0xFF90A4AE)
    Stat.Arcana -> Color(0xFF7986CB)
    Stat.Commerce -> Color(0xFFFFCA28)
    Stat.Piety -> Color(0xFFE0E0E0)
    Stat.Skullduggery -> Color(0xFF757575)
    Stat.Warfare -> Color(0xFFE57373)
}

/** Tile background: a dark shade of the colour; the black rogues get a cool grey so they still show. */
private fun Stat.tileBackground(): Color =
    if (this == Stat.Rogue) Color(0xFF2B2F36) else lerp(color(), Color.Black, 0.72f)

@Composable
fun WaterdeepScreen(onBack: () -> Unit, vm: WaterdeepViewModel = viewModel(factory = WaterdeepViewModel.Factory)) {
    val game = vm.game
    var setup by remember { mutableStateOf(!game.started) }
    var scoring by rememberSaveable { mutableStateOf(false) }


    when {
        setup || !game.started -> {
            if (game.started) BackHandler { setup = false }
            SetupScreen(
                initialPlayers = game.players.takeIf { it > 0 } ?: 4,
                initialSeat = game.seat,
                canContinue = game.started,
                onBack = if (game.started) ({ setup = false }) else onBack,
                onStart = { players, seat -> vm.newGame(players, seat); setup = false; scoring = false },
            )
        }
        scoring -> {
            BackHandler { scoring = false }
            ScoringScreen(game.me, onLord = vm::setLord, onClose = { scoring = false })
        }
        else -> Board(vm, onScoring = { scoring = true }, onNewGame = { setup = true }, onExit = onBack)
    }
}

private fun ordinal(n: Int) = when (n) { 1 -> "1st"; 2 -> "2nd"; 3 -> "3rd"; else -> "${n}th" }

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun SetupScreen(
    initialPlayers: Int,
    initialSeat: Int,
    canContinue: Boolean,
    onBack: () -> Unit,
    onStart: (players: Int, seat: Int) -> Unit,
) {
    var players by remember { mutableIntStateOf(initialPlayers) }
    var seat by remember { mutableIntStateOf(initialSeat) }
    if (seat > players) seat = players
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Lords of Waterdeep") },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") }
                },
            )
        },
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text("Number of players", style = MaterialTheme.typography.titleMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                (WD_MIN_PLAYERS..WD_MAX_PLAYERS).forEach { n ->
                    FilterChip(
                        selected = players == n,
                        onClick = { players = n },
                        label = { Text("$n", fontSize = 20.sp, modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp)) },
                    )
                }
            }
            Text("Your turn position", style = MaterialTheme.typography.titleMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                (1..players).forEach { s ->
                    FilterChip(
                        selected = seat == s,
                        onClick = { seat = s },
                        label = { Text(ordinal(s), fontSize = 20.sp, modifier = Modifier.padding(vertical = 6.dp)) },
                    )
                }
            }

            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(MaterialTheme.colorScheme.surfaceContainerHigh).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text("You start with", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(horizontalArrangement = Arrangement.SpaceEvenly, modifier = Modifier.fillMaxWidth()) {
                    listOf(
                        "${startingGold(seat)}" to "gold",
                        "${startingAgents(players)}" to "agents",
                        "2" to "intrigue",
                    ).forEach { (v, l) ->
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(v, fontSize = 40.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                            Text(l, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }

            Spacer(Modifier.weight(1f))
            Text(
                "Tap the left or right half of a counter for −1 / +1, hold for −5 / +5. " +
                    "You get one more agent when round 5 starts.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (canContinue) {
                Text(
                    "Starting a new game replaces the one in progress.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Button(onClick = { onStart(players, seat) }, modifier = Modifier.fillMaxWidth().height(60.dp)) {
                Text("Start", fontSize = 20.sp)
            }
        }
    }
}

@Composable
private fun Board(vm: WaterdeepViewModel, onScoring: () -> Unit, onNewGame: () -> Unit, onExit: () -> Unit) {
    val game = vm.game
    val me = game.me
    var menu by remember { mutableStateOf(false) }
    var confirmRestart by remember { mutableStateOf(false) }

    Surface(color = MaterialTheme.colorScheme.background) {
        Column(Modifier.fillMaxSize().safeDrawingPadding().padding(horizontal = 6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            // Top: back, round tracker, menu.
            Row(Modifier.fillMaxWidth().height(60.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onExit) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") }
                RoundTracker(game.round, onRound = vm::setRound, modifier = Modifier.weight(1f))
                Box {
                    IconButton(onClick = { menu = true }) { Icon(Icons.Filled.MoreVert, contentDescription = "Menu") }
                    DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                        DropdownMenuItem(text = { Text("Final scoring") }, onClick = { menu = false; onScoring() })
                        DropdownMenuItem(text = { Text("Restart") }, onClick = { menu = false; confirmRestart = true })
                        DropdownMenuItem(text = { Text("New game…") }, onClick = { menu = false; onNewGame() })
                    }
                }
            }

            Column(Modifier.weight(1f).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(
                    listOf(Stat.Cleric, Stat.Wizard),
                    listOf(Stat.Fighter, Stat.Rogue),
                    listOf(Stat.Gold, Stat.VP),
                ).forEach { row ->
                    Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        row.forEach { s ->
                            CounterTile(s.label, me[s], s, adjust = { vm.adjust(s, it) }, modifier = Modifier.weight(1f).fillMaxHeight())
                        }
                    }
                }
                Row(Modifier.weight(0.62f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(Stat.Intrigue, Stat.Buildings, Stat.Agents).forEach { s ->
                        CounterTile(s.label, me[s], s, adjust = { vm.adjust(s, it) }, modifier = Modifier.weight(1f).fillMaxHeight())
                    }
                }
                Text(
                    "Completed quests: ${me.quests}",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 4.dp),
                )
                Row(Modifier.weight(0.55f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    QuestType.entries.forEach { t ->
                        val s = Stat.quest(t)
                        CounterTile(t.label, me[s], s, adjust = { vm.adjust(s, it) }, modifier = Modifier.weight(1f).fillMaxHeight())
                    }
                }
            }
            Spacer(Modifier.height(2.dp))
        }
    }

    if (confirmRestart) {
        AlertDialog(
            onDismissRequest = { confirmRestart = false },
            title = { Text("Restart?") },
            text = {
                Text("Back to round 1 with ${startingGold(game.seat)} gold, 2 intrigue cards and ${startingAgents(game.players)} agents; everything else cleared.")
            },
            confirmButton = { TextButton(onClick = { vm.restart(); confirmRestart = false }) { Text("Restart") } },
            dismissButton = { TextButton(onClick = { confirmRestart = false }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun RoundTracker(round: Int, onRound: (Int) -> Unit, modifier: Modifier = Modifier) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
        FilledTonalButton(onClick = { onRound(round - 1) }, enabled = round > 1) { Text("‹", fontSize = 22.sp) }
        Column(Modifier.padding(horizontal = 10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text("Round $round / $WD_ROUNDS", fontSize = 20.sp, fontWeight = FontWeight.Bold)
            val note = when (round) {
                EXTRA_AGENT_ROUND -> "everyone +1 agent"
                WD_ROUNDS -> "last round"
                else -> null
            }
            if (note != null) Text(note, fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)
        }
        FilledTonalButton(onClick = { onRound(round + 1) }, enabled = round < WD_ROUNDS) { Text("›", fontSize = 22.sp) }
    }
}

/** A counter: tap the left half for −1, the right half for +1; hold for ±5. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CounterTile(label: String, value: Int, stat: Stat, adjust: (Int) -> Unit, modifier: Modifier = Modifier) {
    BoxWithConstraints(modifier.clip(RoundedCornerShape(12.dp)).background(stat.tileBackground())) {
        val density = LocalDensity.current
        val digits = value.toString().length.coerceAtLeast(2)
        val numberSize = with(density) { minOf(maxHeight * 0.55f, maxWidth * 0.8f / (digits * 0.62f)).toSp() }
        val labelSize = with(density) { (minOf(maxWidth * 0.12f, maxHeight * 0.17f)).coerceIn(10.dp, 18.dp).toSp() }
        val signSize = with(density) { (maxHeight * 0.22f).coerceIn(14.dp, 30.dp).toSp() }
        val narrow = maxWidth < 90.dp

        Row(Modifier.fillMaxSize()) {
            listOf(-1, 1).forEach { sign ->
                Box(
                    Modifier.weight(1f).fillMaxHeight().combinedClickable(
                        onClick = { adjust(sign) },
                        onLongClick = { adjust(sign * 5) },
                    ),
                    contentAlignment = if (sign < 0) Alignment.CenterStart else Alignment.CenterEnd,
                ) {
                    if (!narrow) {
                        Text(
                            if (sign < 0) "−" else "+",
                            fontSize = signSize,
                            color = Color.White.copy(alpha = 0.3f),
                            modifier = Modifier.padding(horizontal = 10.dp),
                        )
                    }
                }
            }
        }

        Row(
            Modifier.align(Alignment.TopCenter).padding(top = 6.dp, start = 4.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (stat in Stat.cubes) {
                CubeMark(stat.color(), size = with(density) { labelSize.toDp() })
                Spacer(Modifier.width(6.dp))
            }
            Text(
                label,
                fontSize = labelSize,
                color = if (stat in Stat.cubes) Color.White.copy(alpha = 0.85f) else lerp(stat.color(), Color.White, 0.3f),
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Clip,
            )
        }
        Text(
            "$value",
            style = MaterialTheme.typography.displayLarge.copy(fontSize = numberSize, lineHeight = numberSize),
            fontWeight = FontWeight.Bold,
            color = Color.White,
            textAlign = TextAlign.Center,
            maxLines = 1,
            modifier = Modifier.align(Alignment.Center).padding(top = with(density) { labelSize.toDp() * 0.8f }),
        )
    }
}

/** A plain little cube square in the adventurer's colour. */
@Composable
private fun CubeMark(color: Color, size: Dp) {
    Box(
        Modifier
            .size(size)
            .clip(RoundedCornerShape(3.dp))
            .background(color)
            .border(1.dp, Color.White.copy(alpha = 0.6f), RoundedCornerShape(3.dp)),
    )
}


/** End of round 8: Lord card bonus + 1 VP per adventurer + 1 VP per 2 gold. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ScoringScreen(me: WdPlayer, onLord: (Lord) -> Unit, onClose: () -> Unit) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Final scoring") },
                navigationIcon = { IconButton(onClick = onClose) { Icon(Icons.Filled.Close, contentDescription = "Close") } },
            )
        },
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text("Your Lord rewards", style = MaterialTheme.typography.titleMedium)
            Text(
                "Pick two quest types (4 VP per completed quest) or Buildings (6 VP each).",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            val chips = QuestType.entries.map { t ->
                Triple("${t.label}\n${me[Stat.quest(t)]}", t in me.lord.types, Stat.quest(t).color()) to { onLord(me.lord.toggle(t)) }
            } + (Triple("Buildings\n${me[Stat.Buildings]}", me.lord.buildings, Stat.Buildings.color()) to { onLord(me.lord.toggleBuildings()) })
            chips.chunked(3).forEach { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    row.forEach { (c, click) ->
                        LordChip(c.first, on = c.second, color = c.third, onClick = click, modifier = Modifier.weight(1f))
                    }
                }
            }

            Spacer(Modifier.height(4.dp))
            listOf(
                "Victory points" to "${me[Stat.VP]}",
                "Lord bonus" to "+${me.lordBonus}",
                "Adventurers (${me.cubes} ${if (me.cubes == 1) "cube" else "cubes"})" to "+${me.cubes}",
                "Gold (${me[Stat.Gold]} ÷ 2)" to "+${me.goldBonus}",
            ).forEach { (label, v) ->
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(label, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                    Text(v, fontSize = 28.sp, fontWeight = FontWeight.SemiBold)
                }
            }
            Box(Modifier.fillMaxWidth().height(1.dp).background(MaterialTheme.colorScheme.outlineVariant))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("Final score", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.weight(1f))
                Text(
                    "${me.finalScore}",
                    style = MaterialTheme.typography.displayLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            Spacer(Modifier.weight(1f))
            Text(
                "Tie: the player with the most gold wins.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun LordChip(text: String, on: Boolean, color: Color, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier
            .height(64.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(if (on) color else Color.White.copy(alpha = 0.08f))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text,
            fontSize = 15.sp,
            fontWeight = if (on) FontWeight.Bold else FontWeight.Normal,
            color = if (on) Color.Black else Color.White.copy(alpha = 0.85f),
            maxLines = 2,
            overflow = TextOverflow.Clip,
            textAlign = TextAlign.Center,
        )
    }
}
