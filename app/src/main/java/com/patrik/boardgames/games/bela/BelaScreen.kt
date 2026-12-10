package com.patrik.boardgames.games.bela

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel

private val PadRed = Color(0xFFEF5350)
private val TARGETS = listOf(501, 701, 1001, 1501)
private val ZVANJA = listOf(20, 50, 100, 150, 200)

/** Which hand is open in the entry screen: a new one, or an earlier one being corrected. */
private sealed interface Editing {
    data object New : Editing
    data class Existing(val index: Int) : Editing
}

@Composable
fun BelaScreen(onBack: () -> Unit, vm: BelaViewModel = viewModel(factory = BelaViewModel.Factory)) {
    var editing by remember { mutableStateOf<Editing?>(null) }

    Surface(color = MaterialTheme.colorScheme.background) {
        Box(Modifier.fillMaxSize().safeDrawingPadding()) {
            when (val e = editing) {
                null -> ScoreSheet(vm, onBack, onNewHand = { editing = Editing.New }, onEdit = { editing = Editing.Existing(it) })
                Editing.New -> {
                    BackHandler { editing = null }
                    HandEntry(
                        number = vm.game.hands.size + 1,
                        initial = null,
                        onCancel = { editing = null },
                        onSave = { vm.addHand(it); editing = null },
                        onDelete = null,
                    )
                }
                is Editing.Existing -> {
                    BackHandler { editing = null }
                    HandEntry(
                        number = e.index + 1,
                        initial = vm.game.hands[e.index],
                        onCancel = { editing = null },
                        onSave = { vm.replaceHand(e.index, it); editing = null },
                        onDelete = { vm.deleteHand(e.index); editing = null },
                    )
                }
            }
        }
    }
}

// ---------------------------------------------------------------- score sheet

@Composable
private fun ScoreSheet(vm: BelaViewModel, onBack: () -> Unit, onNewHand: () -> Unit, onEdit: (Int) -> Unit) {
    val game = vm.game
    val results = game.results
    var menuOpen by remember { mutableStateOf(false) }
    var askTarget by remember { mutableStateOf(false) }
    var confirmNew by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize().padding(horizontal = 12.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Natrag") }
            Text("Bela", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
            TextButton(onClick = { askTarget = true }) { Text("do ${game.target}") }
            Box {
                IconButton(onClick = { menuOpen = true }) { Icon(Icons.Filled.MoreVert, contentDescription = "Više") }
                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                    DropdownMenuItem(text = { Text("Nova igra") }, onClick = { menuOpen = false; confirmNew = true })
                    DropdownMenuItem(text = { Text("Igra do…") }, onClick = { menuOpen = false; askTarget = true })
                    if (vm.previous != null) {
                        DropdownMenuItem(text = { Text("Vrati prošlu igru") }, onClick = { menuOpen = false; vm.restorePrevious() })
                    }
                }
            }
        }

        // Running totals, as big as fits.
        Row(Modifier.fillMaxWidth()) {
            Team.entries.forEach { team ->
                val total = game.total(team)
                val won = game.winner == team
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        team.label.uppercase(),
                        style = MaterialTheme.typography.titleMedium,
                        color = if (won) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        "$total",
                        fontSize = 72.sp, lineHeight = 72.sp, fontWeight = FontWeight.Bold,
                        color = if (won) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                    )
                    Text(
                        if (won) "POBJEDA!" else "još ${(game.target - total).coerceAtLeast(0)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (won) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        HorizontalDivider()

        // Hands, newest on top, so the last one is always visible. Tap one to correct it.
        if (results.isEmpty()) {
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Text(
                    "Još nema ruku.\nNakon svake ruke stisni „Nova ruka“.",
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            LazyColumn(Modifier.weight(1f).fillMaxWidth()) {
                val rows = results.indices.reversed().toList()
                itemsIndexed(rows) { _, i -> HandRow(i + 1, game.hands[i], results[i]) { onEdit(i) } }
            }
        }

        HorizontalDivider()
        Spacer(Modifier.height(8.dp))
        if (game.winner != null) {
            Button(onClick = { confirmNew = true }, modifier = Modifier.fillMaxWidth().height(64.dp)) {
                Text("Nova igra", fontSize = 22.sp, fontWeight = FontWeight.Bold)
            }
        } else {
            Button(onClick = onNewHand, modifier = Modifier.fillMaxWidth().height(64.dp)) {
                Text("+ Nova ruka", fontSize = 22.sp, fontWeight = FontWeight.Bold)
            }
        }
        Spacer(Modifier.height(8.dp))
    }

    if (askTarget) {
        AlertDialog(
            onDismissRequest = { askTarget = false },
            title = { Text("Igra do") },
            text = {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TARGETS.forEach { t ->
                        val selected = t == game.target
                        Button(
                            onClick = { vm.setTarget(t); askTarget = false },
                            colors = if (selected) ButtonDefaults.buttonColors() else ButtonDefaults.filledTonalButtonColors(),
                            contentPadding = PaddingValues(0.dp),
                            modifier = Modifier.weight(1f),
                        ) { Text("$t") }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { askTarget = false }) { Text("Zatvori") } },
        )
    }

    if (confirmNew) {
        AlertDialog(
            onDismissRequest = { confirmNew = false },
            title = { Text("Nova igra?") },
            text = { Text("Rezultat se briše i kreće se od 0 : 0. Prošlu igru možeš vratiti iz izbornika.") },
            confirmButton = { TextButton(onClick = { vm.newGame(); confirmNew = false }) { Text("Nova igra") } },
            dismissButton = { TextButton(onClick = { confirmNew = false }) { Text("Odustani") } },
        )
    }
}

@Composable
private fun HandRow(number: Int, h: HandInput, r: HandResult, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("$number.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.width(32.dp))
        Team.entries.forEach { team ->
            val fell = r.pad && h.called == team
            Row(Modifier.weight(1f), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                // A dot marks the team that called trumps.
                Text(
                    if (h.called == team) "● " else "",
                    color = MaterialTheme.colorScheme.primary, fontSize = 12.sp,
                )
                Text(
                    "${r.points(team)}",
                    fontSize = 26.sp, fontWeight = FontWeight.SemiBold,
                    color = if (fell) PadRed else MaterialTheme.colorScheme.onBackground,
                )
                val tag = when {
                    fell -> " pad"
                    r.stiglja == team -> " štiglja"
                    else -> ""
                }
                if (tag.isNotEmpty()) {
                    Text(tag, style = MaterialTheme.typography.labelMedium, color = if (fell) PadRed else MaterialTheme.colorScheme.primary)
                }
            }
        }
        Spacer(Modifier.width(32.dp))
    }
}

// ---------------------------------------------------------------- one hand

@Composable
private fun HandEntry(
    number: Int,
    initial: HandInput?,
    onCancel: () -> Unit,
    onSave: (HandInput) -> Unit,
    onDelete: (() -> Unit)?,
) {
    var called by remember { mutableStateOf(initial?.called) }
    // Card points are typed into one box; the other team's box shows the rest of 162.
    var selected by remember { mutableStateOf(Team.Mi) }
    var typed by remember { mutableStateOf(initial?.takeIf { it.stiglja == null }?.miCards?.toString() ?: "") }
    var fresh by remember { mutableStateOf(initial != null) }
    var miZv by remember { mutableStateOf(initial?.miZvanja ?: 0) }
    var viZv by remember { mutableStateOf(initial?.viZvanja ?: 0) }
    var bela by remember { mutableStateOf(initial?.bela) }
    var stiglja by remember { mutableStateOf(initial?.stiglja) }
    var confirmDelete by remember { mutableStateOf(false) }

    val typedValue = typed.toIntOrNull()
    val miCards: Int? = when {
        stiglja == Team.Mi -> HAND_POINTS
        stiglja == Team.Vi -> 0
        typedValue == null -> null
        selected == Team.Mi -> typedValue
        else -> HAND_POINTS - typedValue
    }
    val input = if (called != null && miCards != null) {
        HandInput(called!!, miCards, miZv, viZv, bela, stiglja)
    } else null

    fun press(digit: Int) {
        if (stiglja != null) stiglja = null
        val next = if (fresh) "$digit" else (typed + digit).trimStart('0').ifEmpty { "0" }
        fresh = false
        if ((next.toIntOrNull() ?: 999) <= HAND_POINTS) typed = next
    }
    fun select(team: Team) {
        if (team == selected) return
        // Keep the same split, now typed from the other side.
        miCards?.takeIf { stiglja == null }?.let { typed = (if (team == Team.Mi) it else HAND_POINTS - it).toString() }
        selected = team
        fresh = true
    }

    Column(Modifier.fillMaxSize().padding(horizontal = 12.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onCancel) { Icon(Icons.Filled.Close, contentDescription = "Odustani") }
            Text("Ruka $number", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
            if (onDelete != null) TextButton(onClick = { confirmDelete = true }) { Text("Obriši", color = PadRed) }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Zvali:", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(end = 12.dp))
            SingleChoiceSegmentedButtonRow(Modifier.weight(1f)) {
                Team.entries.forEachIndexed { i, team ->
                    SegmentedButton(
                        selected = called == team,
                        onClick = { called = team },
                        shape = SegmentedButtonDefaults.itemShape(i, Team.entries.size),
                    ) { Text(team.label, fontSize = 18.sp) }
                }
            }
        }
        Spacer(Modifier.height(8.dp))

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Team.entries.forEach { team ->
                val cards = miCards?.let { if (team == Team.Mi) it else HAND_POINTS - it }
                TeamColumn(
                    team = team,
                    cards = cards,
                    selected = selected == team && stiglja == null,
                    onSelect = { stiglja = null; select(team) },
                    zvanja = if (team == Team.Mi) miZv else viZv,
                    onZvanja = { if (team == Team.Mi) miZv = it else viZv = it },
                    bela = bela == team,
                    onBela = { bela = if (bela == team) null else team },
                    stiglja = stiglja == team,
                    onStiglja = { stiglja = if (stiglja == team) null else team },
                )
            }
        }
        Spacer(Modifier.height(6.dp))

        // Live result, so pad is visible before saving.
        val preview = input?.let(::score)
        Text(
            when {
                called == null -> "Odaberi tko je zvao"
                preview == null -> "Upiši bodove"
                preview.pad -> "PAD! ${called!!.other.label} dobivaju ${preview.points(called!!.other)}"
                else -> "Mi ${preview.mi}  :  Vi ${preview.vi}"
            },
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = if (preview?.pad == true) PadRed else MaterialTheme.colorScheme.primary,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(6.dp))

        Keypad(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            onDigit = ::press,
            onClear = { typed = ""; fresh = false },
            onBackspace = { typed = if (fresh) "" else typed.dropLast(1); fresh = false },
        )
        Spacer(Modifier.height(8.dp))
        Button(
            onClick = { input?.let(onSave) },
            enabled = input != null,
            modifier = Modifier.fillMaxWidth().height(60.dp),
        ) { Text("Spremi", fontSize = 22.sp, fontWeight = FontWeight.Bold) }
        Spacer(Modifier.height(8.dp))
    }

    if (confirmDelete && onDelete != null) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Obrisati ruku $number?") },
            confirmButton = { TextButton(onClick = { confirmDelete = false; onDelete() }) { Text("Obriši", color = PadRed) } },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Odustani") } },
        )
    }
}

@Composable
private fun RowScope.TeamColumn(
    team: Team,
    cards: Int?,
    selected: Boolean,
    onSelect: () -> Unit,
    zvanja: Int,
    onZvanja: (Int) -> Unit,
    bela: Boolean,
    onBela: () -> Unit,
    stiglja: Boolean,
    onStiglja: () -> Unit,
) {
    val accent = MaterialTheme.colorScheme.primary
    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
        // Card points box: tap to type into it.
        Column(
            Modifier
                .fillMaxWidth()
                .border(
                    BorderStroke(if (selected) 3.dp else 1.dp, if (selected) accent else MaterialTheme.colorScheme.outline),
                    RoundedCornerShape(12.dp),
                )
                .clickable(onClick = onSelect)
                .padding(vertical = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text("${team.label} · karte", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                cards?.toString() ?: "–",
                fontSize = 48.sp, lineHeight = 52.sp, fontWeight = FontWeight.Bold,
                color = if (selected) accent else MaterialTheme.colorScheme.onBackground,
            )
        }
        Spacer(Modifier.height(4.dp))
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.heightIn(min = 36.dp)) {
            Text(
                "Zvanja ${zvanja + if (bela) BELA_POINTS else 0}",
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.weight(1f),
                textAlign = TextAlign.Center,
            )
            if (zvanja > 0) {
                IconButton(onClick = { onZvanja(0) }, modifier = Modifier.height(36.dp).width(36.dp)) {
                    Icon(Icons.Filled.Close, contentDescription = "Poništi zvanja")
                }
            }
        }
        // Each tap adds one declaration.
        ChipGrid(listOf("+20", "+50", "+100", "+150", "+200")) { i -> onZvanja(zvanja + ZVANJA[i]) }
        Spacer(Modifier.height(4.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Toggle("Bela", bela, onBela)
            Toggle("Štiglja", stiglja, onStiglja)
        }
    }
}

@Composable
private fun ColumnScope.ChipGrid(labels: List<String>, onClick: (Int) -> Unit) {
    labels.chunked(3).forEachIndexed { row, chunk ->
        Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            chunk.forEachIndexed { col, label ->
                FilledTonalButton(
                    onClick = { onClick(row * 3 + col) },
                    contentPadding = PaddingValues(0.dp),
                    modifier = Modifier.weight(1f).height(40.dp),
                ) { Text(label) }
            }
            repeat(3 - chunk.size) { Spacer(Modifier.weight(1f)) }
        }
    }
}

@Composable
private fun RowScope.Toggle(label: String, on: Boolean, onClick: () -> Unit) {
    if (on) {
        Button(onClick = onClick, contentPadding = PaddingValues(0.dp), modifier = Modifier.weight(1f).height(40.dp)) { Text(label) }
    } else {
        OutlinedButton(onClick = onClick, contentPadding = PaddingValues(0.dp), modifier = Modifier.weight(1f).height(40.dp)) { Text(label) }
    }
}

@Composable
private fun Keypad(modifier: Modifier, onDigit: (Int) -> Unit, onClear: () -> Unit, onBackspace: () -> Unit) {
    val keys = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "C", "0", "⌫")
    Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        keys.chunked(3).forEach { row ->
            Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                row.forEach { k ->
                    FilledTonalButton(
                        onClick = {
                            when (k) {
                                "C" -> onClear()
                                "⌫" -> onBackspace()
                                else -> onDigit(k.toInt())
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(0.dp),
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                    ) { Text(k, fontSize = 26.sp, fontWeight = FontWeight.SemiBold) }
                }
            }
        }
    }
}
