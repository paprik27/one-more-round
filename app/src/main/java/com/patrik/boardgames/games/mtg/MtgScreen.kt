package com.patrik.boardgames.games.mtg

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.delay

/** Seat colours, generic and easy to tell apart on a dark screen. */
private val SeatColors = listOf(
    Color(0xFFE53935), Color(0xFF1E88E5), Color(0xFF43A047), Color(0xFFFFB300), Color(0xFF8E24AA),
    Color(0xFF00ACC1), Color(0xFFF4511E), Color(0xFFD81B60), Color(0xFF5E35B1), Color(0xFF7CB342),
)

private fun seatColor(i: Int) = SeatColors[i % SeatColors.size]

/** A player's place on the board and which way their tile faces (0 = phone's bottom edge). */
private data class Seat(val index: Int, val rotation: Int)

/**
 * Two players face each other across the phone. With more, players sit along the left and
 * right sides (tiles turned to face them); an odd player out sits at the bottom edge.
 */
private fun seatRows(n: Int): List<List<Seat>> = when {
    n <= 2 -> listOf(listOf(Seat(1, 180)), listOf(Seat(0, 0)))
    else -> buildList {
        for (r in 0 until n / 2) add(listOf(Seat(2 * r, 90), Seat(2 * r + 1, 270)))
        if (n % 2 == 1) add(listOf(Seat(n - 1, 0)))
    }
}

/**
 * Turns the content by 0/90/180/270° and, for 90/270, also swaps its width and height so it
 * fills the slot sideways (plain rotate() would only spin the drawing). Taps follow the turn.
 */
private fun Modifier.turned(degrees: Int): Modifier = when ((degrees % 360 + 360) % 360) {
    0 -> this
    180 -> this.rotate(180f)
    else -> this.layout { measurable, c ->
        val p = measurable.measure(Constraints(c.minHeight, c.maxHeight, c.minWidth, c.maxWidth))
        layout(p.height, p.width) {
            p.placeWithLayer((p.height - p.width) / 2, (p.width - p.height) / 2) { rotationZ = degrees.toFloat() }
        }
    }
}

@Composable
fun MtgScreen(onBack: () -> Unit, vm: MtgViewModel = viewModel(factory = MtgViewModel.Factory)) {
    val game = vm.game
    var setup by remember { mutableStateOf(!game.started) }


    if (setup || !game.started) {
        if (game.started) BackHandler { setup = false }
        SetupScreen(
            initialPlayers = game.players.size.takeIf { it > 0 } ?: 4,
            initialLife = game.startingLife,
            canContinue = game.started,
            onBack = if (game.started) ({ setup = false }) else onBack,
            onStart = { players, life -> vm.newGame(players, life); setup = false },
        )
    } else {
        key(vm.gameNumber) {
            Board(vm, onNewGame = { setup = true }, onExit = onBack)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun SetupScreen(
    initialPlayers: Int,
    initialLife: Int,
    canContinue: Boolean,
    onBack: () -> Unit,
    onStart: (players: Int, life: Int) -> Unit,
) {
    var players by remember { mutableIntStateOf(initialPlayers) }
    var life by remember { mutableIntStateOf(initialLife) }
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Magic the Gathering") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
            )
        },
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text("Players", style = MaterialTheme.typography.titleMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                (MIN_PLAYERS..MAX_PLAYERS).forEach { n ->
                    FilterChip(
                        selected = players == n,
                        onClick = { players = n },
                        label = { Text("$n", fontSize = 20.sp, modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp)) },
                    )
                }
            }

            Text("Starting life", style = MaterialTheme.typography.titleMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                listOf(20 to "20", 25 to "25", 30 to "30", 40 to "40 · Commander").forEach { (v, label) ->
                    FilterChip(
                        selected = life == v,
                        onClick = { life = v },
                        label = { Text(label, fontSize = 18.sp, modifier = Modifier.padding(vertical = 6.dp)) },
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                FilledTonalButton(onClick = { life = (life - 1).coerceAtLeast(1) }) { Text("−1", fontSize = 18.sp) }
                Text("$life", fontSize = 48.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                FilledTonalButton(onClick = { life = (life + 1).coerceAtMost(999) }) { Text("+1", fontSize = 18.sp) }
            }

            Spacer(Modifier.weight(1f))
            Text(
                "Tap the left or right half of a tile for −1 / +1, hold for −10 / +10. " +
                    "Tap a player's name for poison, energy and other counters, and commander damage.",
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
            Button(onClick = { onStart(players, life) }, modifier = Modifier.fillMaxWidth().height(60.dp)) {
                Text("Start $players players at $life", fontSize = 20.sp)
            }
        }
    }
}

@Composable
private fun Board(vm: MtgViewModel, onNewGame: () -> Unit, onExit: () -> Unit) {
    val game = vm.game
    var open by remember { mutableStateOf<Seat?>(null) }
    var menu by remember { mutableStateOf(false) }
    var confirmRestart by remember { mutableStateOf(false) }

    Surface(color = MaterialTheme.colorScheme.background) {
        BoxWithConstraints(Modifier.fillMaxSize().safeDrawingPadding()) {
            val rows = seatRows(game.players.size)
            // The menu button sits on the seam under the first row, clear of everyone's name.
            val rowHeight = (maxHeight - 6.dp - 3.dp * (rows.size - 1)) / rows.size
            Column(Modifier.fillMaxSize().padding(3.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                rows.forEach { row ->
                    Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                        row.forEach { seat ->
                            Box(Modifier.weight(1f).fillMaxHeight()) {
                                LifeTile(
                                    player = game.players[seat.index],
                                    color = seatColor(seat.index),
                                    onLife = { vm.adjustLife(seat.index, it) },
                                    onOpen = { open = seat },
                                    modifier = Modifier.turned(seat.rotation).fillMaxSize(),
                                )
                            }
                        }
                    }
                }
            }

            // The one shared button: new game, restart, leave.
            // With 2 or 3 players a name sits mid-seam, so the button moves to the left end of it.
            val nameOnSeam = game.players.size <= 3
            Box(
                Modifier
                    .align(if (nameOnSeam) Alignment.TopStart else Alignment.TopCenter)
                    .offset(x = if (nameOnSeam) 16.dp else 0.dp, y = 3.dp + rowHeight + 1.5.dp - 22.dp),
            ) {
                FilledIconButton(
                    onClick = { menu = true },
                    shape = CircleShape,
                    modifier = Modifier.size(44.dp).border(3.dp, MaterialTheme.colorScheme.background, CircleShape),
                ) { Icon(Icons.Filled.Menu, contentDescription = "Menu") }
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    DropdownMenuItem(text = { Text("Restart (same players)") }, onClick = { menu = false; confirmRestart = true })
                    DropdownMenuItem(text = { Text("New game…") }, onClick = { menu = false; onNewGame() })
                    DropdownMenuItem(text = { Text("Back to games") }, onClick = { menu = false; onExit() })
                }
            }

            open?.let { seat ->
                BackHandler { open = null }
                PlayerPanel(
                    game = game,
                    index = seat.index,
                    onCounter = { c, d -> vm.adjustCounter(seat.index, c, d) },
                    onCommander = { from, d -> vm.adjustCommander(seat.index, from, d) },
                    onLife = { vm.adjustLife(seat.index, it) },
                    onRename = { vm.rename(seat.index, it) },
                    onClose = { open = null },
                    modifier = Modifier.turned(seat.rotation).fillMaxSize(),
                )
            }
        }
    }

    if (confirmRestart) {
        AlertDialog(
            onDismissRequest = { confirmRestart = false },
            title = { Text("Restart?") },
            text = { Text("Everyone goes back to ${game.startingLife} life and all counters and commander damage are cleared. Names stay.") },
            confirmButton = { TextButton(onClick = { vm.restart(); confirmRestart = false }) { Text("Restart") } },
            dismissButton = { TextButton(onClick = { confirmRestart = false }) { Text("Cancel") } },
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun LifeTile(
    player: MtgPlayer,
    color: Color,
    onLife: (Int) -> Unit,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val out = player.outReason
    // Recent change bubble ("−3"): adds up quick taps, fades after a moment.
    var shownDelta by remember { mutableIntStateOf(0) }
    var lastLife by remember { mutableIntStateOf(player.life) }
    LaunchedEffect(player.life) {
        val d = player.life - lastLife
        lastLife = player.life
        if (d != 0) {
            shownDelta += d
            delay(1600)
            shownDelta = 0
        }
    }

    BoxWithConstraints(
        modifier
            .clip(RoundedCornerShape(14.dp))
            .background(lerp(color, Color.Black, if (out != null) 0.85f else 0.55f)),
    ) {
        val density = LocalDensity.current
        val digits = player.life.toString().length.coerceAtLeast(2)
        val lifeSize = with(density) {
            minOf(maxHeight * 0.42f, maxWidth * 0.85f / (digits * 0.6f)).toSp()
        }
        val small = with(density) { (minOf(maxWidth, maxHeight) * 0.12f).coerceIn(12.dp, 22.dp).toSp() }

        // Tap zones: left half takes life, right half gives it back.
        Row(Modifier.fillMaxSize()) {
            listOf(-1, 1).forEach { sign ->
                Box(
                    Modifier.weight(1f).fillMaxHeight().combinedClickable(
                        onClick = { onLife(sign) },
                        onLongClick = { onLife(sign * 10) },
                    ),
                    contentAlignment = if (sign < 0) Alignment.CenterStart else Alignment.CenterEnd,
                ) {
                    Text(
                        if (sign < 0) "−" else "+",
                        fontSize = small * 1.6f,
                        color = Color.White.copy(alpha = 0.35f),
                        modifier = Modifier.padding(horizontal = 10.dp),
                    )
                }
            }
        }

        // Name at the top: opens this player's counters.
        Text(
            player.name,
            fontSize = small,
            fontWeight = FontWeight.SemiBold,
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 6.dp)
                .clip(RoundedCornerShape(50))
                .background(Color.Black.copy(alpha = 0.35f))
                .clickable(onClick = onOpen)
                .padding(horizontal = 14.dp, vertical = 4.dp),
        )

        Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                if (shownDelta == 0) " " else if (shownDelta > 0) "+$shownDelta" else "−${-shownDelta}",
                fontSize = small,
                fontWeight = FontWeight.Bold,
                color = if (shownDelta >= 0) Color(0xFFA5D6A7) else Color(0xFFEF9A9A),
            )
            Text(
                "${player.life}",
                style = MaterialTheme.typography.displayLarge.copy(fontSize = lifeSize, lineHeight = lifeSize),
                fontWeight = FontWeight.Bold,
                color = Color.White.copy(alpha = if (out != null) 0.5f else 1f),
                maxLines = 1,
            )
            if (out != null) {
                Text("OUT · $out", fontSize = small, fontWeight = FontWeight.Bold, color = Color(0xFFEF9A9A))
            }
        }

        // Counters that are in play, also a way into the panel.
        val badges = buildList {
            MtgCounter.entries.forEach { c -> player.counter(c).takeIf { it > 0 }?.let { add("${c.symbol}$it") } }
            player.commanderDamage.maxOrNull()?.takeIf { it > 0 }?.let { add("⚔$it") }
        }
        Text(
            if (badges.isEmpty()) "☠ ⚡ ⚔" else badges.joinToString("  "),
            fontSize = small,
            color = Color.White.copy(alpha = if (badges.isEmpty()) 0.45f else 1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 6.dp)
                .clip(RoundedCornerShape(50))
                .background(Color.Black.copy(alpha = 0.35f))
                .clickable(onClick = onOpen)
                .padding(horizontal = 14.dp, vertical = 4.dp),
        )
    }
}

/** Full-screen sheet for one player, turned to face them: name, counters, commander damage per opponent. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PlayerPanel(
    game: MtgGame,
    index: Int,
    onCounter: (MtgCounter, Int) -> Unit,
    onCommander: (from: Int, delta: Int) -> Unit,
    onLife: (Int) -> Unit,
    onRename: (String) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val player = game.players[index]
    val color = seatColor(index)
    Surface(modifier, color = MaterialTheme.colorScheme.background) {
        BoxWithConstraints(Modifier.padding(12.dp)) {
            val wide = maxWidth > maxHeight
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                // Header: name (editable) and done.
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    var name by remember(index) { mutableStateOf(player.name) }
                    val focus = LocalFocusManager.current
                    Box(Modifier.size(18.dp).clip(CircleShape).background(color))
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = MtgGame.cleanName(it); onRename(name) },
                        singleLine = true,
                        label = { Text("Name") },
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = { focus.clearFocus() }),
                        modifier = Modifier.weight(1f),
                    )
                    Button(onClick = onClose) { Text("Done", fontSize = 18.sp) }
                }

                val counters: @Composable (Modifier) -> Unit = { m ->
                    Column(m.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        SectionTitle("Counters")
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("♥  Life", fontSize = 17.sp, modifier = Modifier.weight(1f))
                            StepControl("${player.life}", onMinus = { onLife(-1) }, onPlus = { onLife(1) })
                        }
                        MtgCounter.entries.forEach { c ->
                            val v = player.counter(c)
                            val lethal = c.lethal?.let { v >= it } == true
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    "${c.symbol}  ${c.label}" + (c.lethal?.let { " (out at $it)" } ?: ""),
                                    fontSize = 17.sp,
                                    color = if (lethal) Color(0xFFEF9A9A) else MaterialTheme.colorScheme.onBackground,
                                    modifier = Modifier.weight(1f),
                                )
                                StepControl("$v", onMinus = { onCounter(c, -c.step) }, onPlus = { onCounter(c, c.step) })
                            }
                        }
                    }
                }
                val commander: @Composable (Modifier) -> Unit = { m ->
                    Column(m.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        SectionTitle("Commander damage taken (out at $COMMANDER_LETHAL, also lowers life)")
                        val others = game.players.indices.filter { it != index }
                        // Two columns once there are many opponents, so it still fits without scrolling.
                        val perRow = if (others.size > 4) 2 else 1
                        others.chunked(perRow).forEach { pair ->
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                pair.forEach { from ->
                                    val v = player.commanderDamage[from]
                                    Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                                        Box(Modifier.size(12.dp).clip(CircleShape).background(seatColor(from)))
                                        Text(
                                            game.players[from].name,
                                            fontSize = 16.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            color = if (v >= COMMANDER_LETHAL) Color(0xFFEF9A9A) else MaterialTheme.colorScheme.onBackground,
                                            modifier = Modifier.weight(1f).padding(start = 6.dp),
                                        )
                                        StepControl("$v", onMinus = { onCommander(from, -1) }, onPlus = { onCommander(from, 1) })
                                    }
                                }
                                if (pair.size < perRow) Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }

                if (wide) {
                    Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                        counters(Modifier.weight(0.85f))
                        commander(Modifier.weight(1.15f))
                    }
                } else {
                    counters(Modifier)
                    commander(Modifier)
                }
            }
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(text, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
}

/** "−  value  +" with large, easy-to-hit buttons. */
@Composable
private fun StepControl(value: String, onMinus: () -> Unit, onPlus: () -> Unit, big: Boolean = false) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        FilledTonalButton(onClick = onMinus, modifier = Modifier.size(44.dp), contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)) {
            Text("−", fontSize = 22.sp)
        }
        Text(
            value,
            fontSize = if (big) 30.sp else 22.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            modifier = Modifier.width(if (big) 64.dp else 44.dp),
        )
        FilledTonalButton(onClick = onPlus, modifier = Modifier.size(44.dp), contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)) {
            Text("+", fontSize = 22.sp)
        }
    }
}
