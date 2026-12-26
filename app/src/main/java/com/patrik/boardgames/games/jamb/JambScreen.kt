package com.patrik.boardgames.games.jamb

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel

/** Header, 13 boxes, three subtotals and the total. */
private val ROW_COUNT = JambRow.entries.size + 5
private val CELL = RoundedCornerShape(5.dp)

@Composable
fun JambScreen(onBack: () -> Unit, vm: JambViewModel = viewModel(factory = JambViewModel.Factory)) {
    var showSettings by remember { mutableStateOf(false) }
    var picking by remember { mutableStateOf<JambBox?>(null) }
    val settings = vm.settings
    val sheet = vm.game.sheets[vm.viewing]

    Surface(color = MaterialTheme.colorScheme.background) {
        Column(Modifier.fillMaxSize().safeDrawingPadding().padding(horizontal = 8.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Natrag") }
                Text("Jamb", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                if (vm.canUndo) TextButton(onClick = vm::undo) { Text("Poništi") }
                IconButton(onClick = { showSettings = true }) {
                    Icon(Icons.Filled.Settings, contentDescription = "Postavke")
                }
            }
            if (settings.players > 1) PlayerTabs(vm)
            SheetTable(
                sheet = sheet,
                stateOf = { box -> boxState(vm, sheet, box) },
                onTap = { box -> if (settings.virtualDice) vm.tapWithDice(box) else picking = box },
                modifier = Modifier.weight(1f).fillMaxWidth(),
            )
            Spacer(Modifier.height(8.dp))
            if (vm.game.isOver(settings.players)) GameOver(vm) else if (settings.virtualDice) DiceArea(vm)
        }
    }

    picking?.let { box ->
        ScorePicker(
            box = box,
            current = sheet.scores[box],
            onPick = { vm.enter(box, it); picking = null },
            onDismiss = { picking = null },
        )
    }
    if (showSettings) JambSettingsDialog(vm, onDismiss = { showSettings = false })
}

// ---------------------------------------------------------------- players

@Composable
private fun PlayerTabs(vm: JambViewModel) {
    val colors = MaterialTheme.colorScheme
    Row(Modifier.fillMaxWidth().padding(bottom = 6.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        repeat(vm.settings.players) { i ->
            val shown = i == vm.viewing
            val onTurn = i == vm.game.current
            Column(
                Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (shown) colors.primaryContainer else colors.surfaceContainerHigh)
                    .clickable { vm.showPlayer(i) }
                    .padding(vertical = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                val fg = if (shown) colors.onPrimaryContainer else colors.onSurfaceVariant
                Text(
                    // A dot marks the player on turn.
                    (if (onTurn) "● " else "") + "Igr. ${i + 1}",
                    style = MaterialTheme.typography.labelMedium, color = fg, maxLines = 1,
                )
                Text(
                    "${vm.game.sheets[i].total}",
                    style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = fg, maxLines = 1,
                )
            }
        }
    }
}

// ---------------------------------------------------------------- the sheet

/** How a box looks and whether it can be tapped. [preview] is what the thrown dice would score there. */
private data class BoxState(
    val enabled: Boolean,
    val preview: String? = null,
    val announced: Boolean = false,
)

private fun boxState(vm: JambViewModel, sheet: JambSheet, box: JambBox): BoxState {
    val game = vm.game
    if (!vm.settings.virtualDice) return BoxState(enabled = sheet.scores[box] != null || sheet.isOpen(box))
    if (vm.viewing != game.current) return BoxState(enabled = false)
    val announced = box.column == JambColumn.Announce && game.turn.announced == box.row
    return when {
        game.canScore(box) -> BoxState(true, "${jambScore(box.row, game.turn.dice)}", announced)
        game.canAnnounce(box) -> BoxState(true, "N")
        else -> BoxState(enabled = false)
    }
}

/** The whole sheet, sized to fill the height so nothing scrolls on a phone held upright. */
@Composable
private fun SheetTable(
    sheet: JambSheet,
    stateOf: (JambBox) -> BoxState,
    onTap: (JambBox) -> Unit,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(modifier) {
        val rowHeight = (maxHeight / ROW_COUNT).coerceAtLeast(22.dp)
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
            TableRow(rowHeight, "") { c -> LabelCell(c.label, rowHeight) }
            JambRow.numbers.forEach { BoxRow(it, rowHeight, sheet, stateOf, onTap) }
            TableRow(rowHeight, "Zbroj") { c ->
                SumCell("${sheet.upper(c)}", rowHeight, highlight = sheet.hasBonus(c))
            }
            BoxRow(JambRow.Max, rowHeight, sheet, stateOf, onTap)
            BoxRow(JambRow.Min, rowHeight, sheet, stateOf, onTap)
            TableRow(rowHeight, "Razlika") { c -> SumCell(sheet.middle(c)?.toString() ?: "", rowHeight) }
            JambRow.lower.forEach { BoxRow(it, rowHeight, sheet, stateOf, onTap) }
            TableRow(rowHeight, "Zbroj") { c -> SumCell("${sheet.lower(c)}", rowHeight) }
            Row(
                Modifier.fillMaxWidth().height(rowHeight).padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val size = fit(rowHeight, 0.68f, 24.dp)
                Text("Ukupno", Modifier.weight(1f), fontSize = size, lineHeight = size, fontWeight = FontWeight.Bold)
                Text(
                    "${sheet.total}", fontSize = size, lineHeight = size, fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}

/** Text that follows the row height, not the phone's text size, so the sheet always fits. */
@Composable
private fun fit(rowHeight: Dp, share: Float, max: Dp) = with(LocalDensity.current) { min(rowHeight * share, max).toSp() }

@Composable
private fun TableRow(height: Dp, label: String, cell: @Composable RowScope.(JambColumn) -> Unit) {
    Row(Modifier.fillMaxWidth().height(height), verticalAlignment = Alignment.CenterVertically) {
        val size = fit(height, 0.5f, 16.dp)
        Text(
            label, Modifier.weight(0.8f).padding(start = 4.dp),
            fontSize = size, lineHeight = size, maxLines = 1, softWrap = false,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        JambColumn.entries.forEach { cell(it) }
    }
}

@Composable
private fun BoxRow(
    row: JambRow,
    height: Dp,
    sheet: JambSheet,
    stateOf: (JambBox) -> BoxState,
    onTap: (JambBox) -> Unit,
) = TableRow(height, row.label) { column ->
    val box = JambBox(column, row)
    ScoreCell("${column.label} ${row.label}", sheet[column, row], stateOf(box), height) { onTap(box) }
}

@Composable
private fun RowScope.ScoreCell(name: String, score: Int?, state: BoxState, height: Dp, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val open = state.enabled && score == null
    val background = when {
        state.announced -> colors.primaryContainer
        open -> colors.primary.copy(alpha = 0.2f).compositeOver(colors.surfaceContainerHigh)
        else -> colors.surfaceContainerHigh
    }
    Box(
        Modifier
            .weight(1f)
            .fillMaxHeight()
            .padding(1.5.dp)
            .clip(CELL)
            .background(background)
            .then(if (state.announced) Modifier.border(2.dp, colors.primary, CELL) else Modifier)
            .clickable(enabled = state.enabled, onClick = onClick)
            .semantics { contentDescription = name },
        contentAlignment = Alignment.Center,
    ) {
        val size = fit(height, 0.56f, 20.dp)
        Text(
            score?.toString() ?: state.preview ?: "",
            fontSize = size, lineHeight = size, maxLines = 1,
            fontWeight = if (score != null) FontWeight.Bold else FontWeight.Normal,
            color = when {
                score == 0 -> colors.onSurfaceVariant
                score != null -> colors.onSurface
                state.announced -> colors.onPrimaryContainer
                else -> colors.primary
            },
        )
    }
}

@Composable
private fun RowScope.LabelCell(text: String, height: Dp) {
    val size = fit(height, 0.45f, 14.dp)
    Text(
        text, Modifier.weight(1f), textAlign = TextAlign.Center,
        fontSize = size, lineHeight = size, maxLines = 1, softWrap = false,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

/** A subtotal. [highlight] marks a number section that earned its bonus. */
@Composable
private fun RowScope.SumCell(text: String, height: Dp, highlight: Boolean = false) {
    val size = fit(height, 0.5f, 18.dp)
    Text(
        text, Modifier.weight(1f), textAlign = TextAlign.Center,
        fontSize = size, lineHeight = size, maxLines = 1, fontWeight = FontWeight.SemiBold,
        color = if (highlight) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

// ---------------------------------------------------------------- virtual dice

@Composable
private fun DiceArea(vm: JambViewModel) {
    val game = vm.game
    val turn = game.turn
    val count = if (turn.started) turn.dice.size else vm.settings.diceCount
    val spin = remember { Animatable(0f) }
    LaunchedEffect(vm.rollCount) {
        if (vm.rollCount > 0) {
            spin.snapTo(-90f)
            spin.animateTo(0f)
        }
    }
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            repeat(count) { i ->
                val held = i in turn.held
                PipDie(
                    value = turn.dice.getOrNull(i),
                    held = held,
                    onClick = { vm.toggleHold(i) },
                    modifier = Modifier.weight(1f, fill = false).widthIn(max = 58.dp).rotate(if (held) 0f else spin.value),
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Button(
            onClick = vm::roll,
            enabled = game.canRoll(),
            modifier = Modifier.fillMaxWidth().height(52.dp),
        ) {
            Text(
                when {
                    !turn.started -> "Baci"
                    game.needsAnnouncement() -> "Najavi polje"
                    turn.rolls >= JambRules.ROLLS -> "Odaberi polje"
                    else -> "Baci ponovno (još ${JambRules.ROLLS - turn.rolls})"
                },
                fontSize = 20.sp, fontWeight = FontWeight.Bold,
            )
        }
        Spacer(Modifier.height(8.dp))
    }
}

/** A die with pips; blank before the first throw. Held dice are filled with the accent colour. */
@Composable
private fun PipDie(value: Int?, held: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(12.dp)
    val pip = if (held) colors.onPrimary else colors.onSurface
    Canvas(
        modifier
            .aspectRatio(1f)
            .clip(shape)
            .background(if (held) colors.primary else colors.surfaceContainerHighest)
            .border(1.dp, colors.outlineVariant, shape)
            .clickable(enabled = value != null, onClick = onClick)
            .semantics { contentDescription = "Kockica ${value ?: ""}" + if (held) ", zadržana" else "" },
    ) {
        PIPS[value].orEmpty().forEach { (x, y) ->
            drawCircle(pip, radius = size.minDimension * 0.09f, center = Offset(size.width * x, size.height * y))
        }
    }
}

private val PIPS: Map<Int?, List<Pair<Float, Float>>> = run {
    val (a, b, c) = Triple(0.26f, 0.5f, 0.74f)
    val two = listOf(a to c, c to a)
    val four = two + listOf(a to a, c to c)
    mapOf(
        1 to listOf(b to b), 2 to two, 3 to two + (b to b),
        4 to four, 5 to four + (b to b), 6 to four + listOf(a to b, c to b),
    )
}

@Composable
private fun GameOver(vm: JambViewModel) {
    val totals = vm.game.sheets.take(vm.settings.players).map { it.total }
    val best = totals.max()
    val winners = totals.indices.filter { totals[it] == best }.joinToString(" i ") { "${it + 1}" }
    Text(
        if (totals.size == 1) "Kraj! Ukupno $best" else "Kraj! Pobjeda: igrač $winners ($best)",
        style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary, textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
    )
    Button(onClick = vm::newGame, modifier = Modifier.fillMaxWidth().height(52.dp)) {
        Text("Nova igra", fontSize = 20.sp, fontWeight = FontWeight.Bold)
    }
    Spacer(Modifier.height(8.dp))
}

// ---------------------------------------------------------------- real dice: pick a score

/** Shows only the scores that are possible in this box, so entering one is a single tap. */
@Composable
private fun ScorePicker(box: JambBox, current: Int?, onPick: (Int) -> Unit, onDismiss: () -> Unit) {
    val options = jambOptions(box.row)
    val hints = options.any { it.hint.isNotEmpty() }
    val perRow = if (options.size > 10) 5 else 3
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("${box.row.label} · ${box.column.label}") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                options.chunked(perRow).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        row.forEach { option ->
                            FilledTonalButton(
                                onClick = { onPick(option.points) },
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(0.dp),
                                colors = if (option.points == current) ButtonDefaults.buttonColors()
                                else ButtonDefaults.filledTonalButtonColors(),
                                modifier = Modifier.weight(1f).height(if (hints) 56.dp else 48.dp),
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("${option.points}", fontSize = 20.sp, lineHeight = 22.sp, fontWeight = FontWeight.Bold)
                                    if (hints) Text(option.hint, fontSize = 11.sp, lineHeight = 13.sp, maxLines = 1, softWrap = false)
                                }
                            }
                        }
                        repeat(perRow - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Odustani") } },
    )
}

// ---------------------------------------------------------------- settings

@Composable
private fun JambSettingsDialog(vm: JambViewModel, onDismiss: () -> Unit) {
    val settings = vm.settings
    var confirmNew by remember { mutableStateOf(false) }
    if (confirmNew) {
        AlertDialog(
            onDismissRequest = { confirmNew = false },
            title = { Text("Nova igra?") },
            text = { Text("Svi listići se brišu.") },
            confirmButton = { TextButton(onClick = { vm.newGame(); onDismiss() }) { Text("Nova igra") } },
            dismissButton = { TextButton(onClick = { confirmNew = false }) { Text("Odustani") } },
        )
        return
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Postavke za Jamb") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SettingSwitch("Virtualne kockice", "Bacaj kockice u aplikaciji.", settings.virtualDice) {
                    vm.change(settings.copy(virtualDice = it))
                }
                SettingSwitch("Lakša verzija", "Šest kockica, broji se najboljih pet.", settings.extraDie) {
                    vm.change(settings.copy(extraDie = it))
                }
                Text("Broj igrača", style = MaterialTheme.typography.titleMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    (1..JambRules.MAX_PLAYERS).forEach { n ->
                        Button(
                            onClick = { vm.change(settings.copy(players = n)) },
                            colors = if (n == settings.players) ButtonDefaults.buttonColors()
                            else ButtonDefaults.filledTonalButtonColors(),
                            contentPadding = PaddingValues(0.dp),
                            modifier = Modifier.weight(1f),
                        ) { Text("$n") }
                    }
                }
                OutlinedButton(onClick = { confirmNew = true }, modifier = Modifier.fillMaxWidth()) { Text("Nova igra") }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Gotovo") } },
    )
}

@Composable
private fun SettingSwitch(title: String, hint: String, checked: Boolean, onChecked: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().clickable { onChecked(!checked) }, verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(hint, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onChecked)
    }
}
