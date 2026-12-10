package com.patrik.boardgames.games.poker

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import kotlinx.coroutines.delay
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel

private enum class NumberPrompt(
    val title: String,
    val label: String,
    val presets: List<Int> = emptyList(),
) {
    Bet("Set bet", "Bet"),
    BuyIn("Buy in", "Chips to buy", presets = listOf(1, 2, 5, 10, 20)),
    Pot("You won!", "Whole pot (your bet included)"),
}

/**
 * One phone per player. The bottom half is yours; the top half shows the same numbers
 * rotated 180° so the players across the table can read your bet and stack.
 */
@Composable
fun PokerScreen(onBack: () -> Unit, vm: PokerViewModel = viewModel(factory = PokerViewModel.Factory)) {
    val s = vm.stack
    var prompt by remember { mutableStateOf<NumberPrompt?>(null) }
    var menuOpen by remember { mutableStateOf(false) }
    var confirmNewGame by remember { mutableStateOf(false) }


    // Surface supplies the light text/icon colour for the dark theme.
    Surface(color = MaterialTheme.colorScheme.background) {
    Column(
        Modifier
            .fillMaxSize()
            .safeDrawingPadding()
    ) {
        // Table side: upside down for the other players.
        Box(
            Modifier
                .weight(0.8f)
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .rotate(180f),
            contentAlignment = Alignment.Center,
        ) {
            // Only the bet, as big as fits: shrink a little for long numbers.
            val betSize = when ("${s.bet}".length) {
                in 0..2 -> 180.sp
                3 -> 140.sp
                4 -> 110.sp
                else -> 80.sp
            }
            BigNumber("Bet", s.bet, betSize, MaterialTheme.colorScheme.primary)
        }
        HorizontalDivider()

        // Your side.
        Column(
            Modifier.weight(1.2f).fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
                Text("Poker", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                TextButton(onClick = vm::undo, enabled = vm.canUndo) { Text("Undo") }
                Box {
                    IconButton(onClick = { menuOpen = true }) {
                        Icon(Icons.Filled.MoreVert, contentDescription = "More")
                    }
                    DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                        DropdownMenuItem(
                            text = { Text("Reset stack to 0") },
                            onClick = { menuOpen = false; confirmNewGame = true },
                        )
                    }
                }
            }

            Row(
                Modifier.fillMaxWidth().weight(1f),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BigNumber("Stack", s.behind, 44.sp, MaterialTheme.colorScheme.onBackground)
                BigNumber(
                    "Bet (tap to type)", s.bet, 44.sp, MaterialTheme.colorScheme.primary,
                    Modifier.clickable { prompt = NumberPrompt.Bet },
                )
            }
            Text(
                "Total ${s.total} · bought in ${s.boughtIn} · " +
                    (if (s.profit >= 0) "+${s.profit}" else "−${-s.profit}"),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(8.dp))

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Chip("+1") { vm.addToBet(1) }
                Chip("+2") { vm.addToBet(2) }
                Chip("+5") { vm.addToBet(5) }
                Chip("+10") { vm.addToBet(10) }
            }
            Spacer(Modifier.height(6.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Chip("Clear", vm::clearBet)
                Chip("All in", vm::allIn)
                Chip("Buy in") { prompt = NumberPrompt.BuyIn }
            }
            Spacer(Modifier.height(12.dp))

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ResultButton("Won…", Color(0xFF2E7D32), s.bet > 0) { prompt = NumberPrompt.Pot }
                ResultButton("Lost −${s.bet}", Color(0xFFC62828), s.bet > 0, vm::lost)
            }
        }
    }
    }

    prompt?.let { p ->
        NumberDialog(
            prompt = p,
            initial = when (p) {
                NumberPrompt.Bet -> s.bet
                NumberPrompt.BuyIn -> vm.lastBuyIn
                NumberPrompt.Pot -> null
            },
            onDismiss = { prompt = null },
            onConfirm = { value ->
                when (p) {
                    NumberPrompt.Bet -> vm.setBet(value)
                    NumberPrompt.BuyIn -> vm.buyIn(value)
                    NumberPrompt.Pot -> vm.wonPot(value)
                }
                prompt = null
            },
        )
    }

    if (confirmNewGame) {
        AlertDialog(
            onDismissRequest = { confirmNewGame = false },
            title = { Text("Reset stack to 0?") },
            text = { Text("Your stack is kept between games and app restarts. This sets it back to 0 so you buy in again. Undo can bring it back.") },
            confirmButton = {
                TextButton(onClick = { vm.newGame(); confirmNewGame = false }) { Text("Reset") }
            },
            dismissButton = { TextButton(onClick = { confirmNewGame = false }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun BigNumber(
    label: String,
    value: Int,
    size: androidx.compose.ui.unit.TextUnit,
    color: Color,
    modifier: Modifier = Modifier,
) {
    Column(modifier.padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label.uppercase(), style = MaterialTheme.typography.labelLarge, color = color)
        Text("$value", fontSize = size, lineHeight = size, fontWeight = FontWeight.Bold, color = color, maxLines = 1)
    }
}

@Composable
private fun RowScope.Chip(text: String, onClick: () -> Unit) {
    FilledTonalButton(onClick = onClick, modifier = Modifier.weight(1f)) { Text(text) }
}

@Composable
private fun RowScope.ResultButton(text: String, color: Color, enabled: Boolean, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        enabled = enabled,
        colors = ButtonDefaults.buttonColors(containerColor = color, contentColor = Color.White),
        modifier = Modifier.weight(1f).height(64.dp),
    ) { Text(text, fontSize = 20.sp, fontWeight = FontWeight.Bold) }
}

@Composable
private fun NumberDialog(
    prompt: NumberPrompt,
    initial: Int?,
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit,
) {
    var text by remember { mutableStateOf(initial?.toString() ?: "") }
    val focus = remember { FocusRequester() }
    // With quick picks, keep the keyboard closed so the buttons stay visible.
    val keyboard = LocalSoftwareKeyboardController.current
    if (prompt.presets.isEmpty()) LaunchedEffect(Unit) {
        // A dialog's window isn't ready on the first frame: wait a moment, then focus the
        // field and explicitly open the number keyboard (focus alone doesn't show it).
        delay(150)
        focus.requestFocus()
        keyboard?.show()
    }
    val value = text.toIntOrNull()
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(prompt.title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (prompt.presets.isNotEmpty()) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        prompt.presets.forEach { amount ->
                            val selected = value == amount
                            FilledTonalButton(
                                onClick = { text = amount.toString() },
                                contentPadding = PaddingValues(0.dp),
                                colors = if (selected) ButtonDefaults.buttonColors() else ButtonDefaults.filledTonalButtonColors(),
                                modifier = Modifier.weight(1f),
                            ) { Text("$amount") }
                        }
                    }
                }
                OutlinedTextField(
                    value = text,
                    onValueChange = { new -> text = new.filter(Char::isDigit).take(9) },
                    label = { Text(prompt.label) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.focusRequester(focus),
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { value?.let(onConfirm) }, enabled = value != null) { Text("OK") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
