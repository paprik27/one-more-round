package com.patrik.boardgames.games.sevenwonders

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SevenWondersScreen(onBack: () -> Unit, vm: SevenWondersViewModel = viewModel()) {
    val players = vm.players
    // Tabs: one per player, then "Results".
    var tab by rememberSaveable { mutableIntStateOf(0) }
    if (tab > players.size) tab = players.size
    var menuOpen by remember { mutableStateOf(false) }
    var confirmReset by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("7 Wonders scores") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(
                        onClick = { vm.addPlayer(); tab = vm.players.size - 1 },
                        enabled = players.size < MAX_PLAYERS,
                    ) { Icon(Icons.Filled.Add, contentDescription = "Add player") }
                    Box {
                        IconButton(onClick = { menuOpen = true }) {
                            Icon(Icons.Filled.MoreVert, contentDescription = "More")
                        }
                        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                            Expansion.entries.forEach { e ->
                                DropdownMenuItem(
                                    text = { Text(e.label) },
                                    leadingIcon = {
                                        Checkbox(checked = e in vm.expansions, onCheckedChange = null)
                                    },
                                    onClick = { vm.toggleExpansion(e) },
                                )
                            }
                            HorizontalDivider()
                            DropdownMenuItem(
                                text = { Text("New game (clear scores)") },
                                onClick = { menuOpen = false; confirmReset = true },
                            )
                        }
                    }
                },
            )
        },
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            PrimaryScrollableTabRow(selectedTabIndex = tab, edgePadding = 8.dp) {
                players.forEachIndexed { i, p ->
                    Tab(
                        selected = tab == i,
                        onClick = { tab = i },
                        text = { Text("${p.name.ifBlank { "?" }} · ${p.total(vm.expansions)}") },
                    )
                }
                Tab(
                    selected = tab == players.size,
                    onClick = { tab = players.size },
                    text = { Text("Results", fontWeight = FontWeight.Bold) },
                )
            }
            if (tab < players.size) {
                PlayerSheet(
                    player = players[tab],
                    expansions = vm.expansions,
                    canRemove = players.size > MIN_PLAYERS,
                    vm = vm,
                    onNext = { tab++ },
                )
            } else {
                Results(players, vm.expansions)
            }
        }
    }

    if (confirmReset) {
        AlertDialog(
            onDismissRequest = { confirmReset = false },
            title = { Text("Start a new game?") },
            text = { Text("All scores are cleared. Player names stay.") },
            confirmButton = {
                TextButton(onClick = { vm.newGame(); tab = 0; confirmReset = false }) { Text("Clear") }
            },
            dismissButton = { TextButton(onClick = { confirmReset = false }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun PlayerSheet(
    player: Player,
    expansions: Set<Expansion>,
    canRemove: Boolean,
    vm: SevenWondersViewModel,
    onNext: () -> Unit,
) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = player.name,
                onValueChange = { vm.rename(player.id, it) },
                label = { Text("Name") },
                singleLine = true,
                modifier = Modifier.weight(1f),
            )
            if (canRemove) {
                IconButton(onClick = { vm.removePlayer(player.id) }) {
                    Icon(Icons.Filled.Delete, contentDescription = "Remove player")
                }
            }
        }

        Category.active(expansions).forEach { c ->
            val pointsNote = when (c) {
                Category.COINS -> "= ${player.points(c)} pts"
                Category.DEBT -> "= ${player.points(c)} pts"
                else -> null
            }
            ScoreRow(
                color = Color(c.color),
                label = c.label,
                hint = c.hint,
                value = player.input(c),
                note = pointsNote,
                allowNegative = c.allowNegative,
                onChange = { vm.setInput(player.id, c, it) },
            )
        }

        ScienceCard(player.science) { vm.setScience(player.id, it) }

        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
            Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Total", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                Text(
                    "${player.total(expansions)}",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
        TextButton(onClick = onNext, modifier = Modifier.align(Alignment.End)) { Text("Next →") }
    }
}

@Composable
private fun ScoreRow(
    color: Color,
    label: String,
    hint: String,
    value: Int,
    note: String?,
    allowNegative: Boolean,
    onChange: (Int) -> Unit,
) {
    Card {
        Row(Modifier.fillMaxWidth().height(72.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.width(8.dp).fillMaxHeight().background(color))
            Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                Text(label, style = MaterialTheme.typography.titleMedium)
                Text(note ?: hint, style = MaterialTheme.typography.bodySmall)
            }
            Stepper(value, allowNegative, onChange)
            Spacer(Modifier.width(8.dp))
        }
    }
}

/** −  [number]  +  ; the number can also be typed. */
@Composable
private fun Stepper(value: Int, allowNegative: Boolean, onChange: (Int) -> Unit) {
    // Text being typed; kept separately so "-" or "" can be typed mid-edit.
    var text by remember(value) { mutableStateOf(if (value == 0) "" else value.toString()) }
    Row(verticalAlignment = Alignment.CenterVertically) {
        FilledTonalIconButton(onClick = { onChange(value - 1) }, modifier = Modifier.size(40.dp)) {
            Text("−", style = MaterialTheme.typography.titleLarge)
        }
        OutlinedTextField(
            value = text,
            onValueChange = { new ->
                val cleaned = new.filterIndexed { i, ch -> ch.isDigit() || (allowNegative && ch == '-' && i == 0) }.take(4)
                text = cleaned
                cleaned.toIntOrNull()?.let(onChange) ?: run { if (cleaned.isEmpty()) onChange(0) }
            },
            placeholder = { Text("0", textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth()) },
            singleLine = true,
            textStyle = MaterialTheme.typography.titleMedium.copy(textAlign = TextAlign.Center),
            keyboardOptions = KeyboardOptions(
                keyboardType = if (allowNegative) KeyboardType.Text else KeyboardType.Number,
            ),
            modifier = Modifier.width(72.dp).padding(horizontal = 4.dp),
        )
        FilledTonalIconButton(onClick = { onChange(value + 1) }, modifier = Modifier.size(40.dp)) {
            Text("+", style = MaterialTheme.typography.titleLarge)
        }
    }
}

@Composable
private fun ScienceCard(science: Science, onChange: (Science) -> Unit) {
    Card {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "Science",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color(0xFF81C784),
                    modifier = Modifier.weight(1f),
                )
                Text("${science.points()} pts", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            Text(
                "Count each symbol on green cards. Wild = Scientists Guild / Babylon etc., placed for the best score.",
                style = MaterialTheme.typography.bodySmall,
            )
            ScienceLine("Tablets", science.tablets) { onChange(science.copy(tablets = it)) }
            ScienceLine("Gears", science.gears) { onChange(science.copy(gears = it)) }
            ScienceLine("Compasses", science.compasses) { onChange(science.copy(compasses = it)) }
            ScienceLine("Wild", science.wild) { onChange(science.copy(wild = it)) }
        }
    }
}

@Composable
private fun ScienceLine(label: String, value: Int, onChange: (Int) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, modifier = Modifier.weight(1f))
        Stepper(value, allowNegative = false, onChange = onChange)
    }
}

@Composable
private fun Results(players: List<Player>, expansions: Set<Expansion>) {
    val standings = standings(players, expansions)
    val cats = Category.active(expansions)
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        val winners = standings.filter { it.rank == 1 }
        val anyScore = standings.any { it.total != 0 }
        if (anyScore) {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
                Column(Modifier.fillMaxWidth().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("🏆", style = MaterialTheme.typography.displaySmall)
                    Text(
                        if (winners.size == 1) "${winners[0].player.name} wins!"
                        else "Shared victory: ${winners.joinToString { it.player.name }}",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                    )
                    Text("${winners[0].total} points", style = MaterialTheme.typography.titleMedium)
                }
            }
        }

        standings.forEach { s ->
            Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("${s.rank}.", modifier = Modifier.width(32.dp), style = MaterialTheme.typography.titleMedium)
                Text(s.player.name, modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                Text("${s.total}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
        }
        if (standings.zipWithNext().any { (a, b) -> a.total == b.total }) {
            Text("Ties are broken by most coins.", style = MaterialTheme.typography.bodySmall)
        }

        Spacer(Modifier.height(8.dp))
        Text("Breakdown", style = MaterialTheme.typography.titleMedium)
        // Score-pad style table: categories down, players across.
        val ordered = standings.map { it.player }
        Row(Modifier.horizontalScroll(rememberScrollState())) {
            Column {
                TableCell("", header = true, width = 96)
                cats.forEach { TableCell(it.label, color = Color(it.color), width = 96) }
                TableCell("Science", color = Color(0xFF81C784), width = 96)
                TableCell("Total", header = true, width = 96)
            }
            ordered.forEach { p ->
                Column {
                    TableCell(p.name, header = true)
                    cats.forEach { TableCell("${p.points(it)}") }
                    TableCell("${p.science.points()}")
                    TableCell("${p.total(expansions)}", header = true)
                }
            }
        }
    }
}

@Composable
private fun TableCell(text: String, header: Boolean = false, color: Color? = null, width: Int = 72) {
    Row(Modifier.width(width.dp).height(36.dp), verticalAlignment = Alignment.CenterVertically) {
        if (color != null) {
            Box(Modifier.size(10.dp).background(color, RoundedCornerShape(2.dp)))
            Spacer(Modifier.width(6.dp))
        }
        Text(
            text,
            maxLines = 1,
            fontWeight = if (header) FontWeight.Bold else FontWeight.Normal,
            textAlign = if (color == null) TextAlign.Center else TextAlign.Start,
            modifier = Modifier.weight(1f),
        )
    }
}
