package com.patrik.boardgames.games.dice

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel

/**
 * One screen, never scrolls: the last roll fills the top, the picked dice, the die buttons
 * and the Roll button sit at the bottom. Rolling empties the picked dice for the next throw.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DiceScreen(onBack: () -> Unit, vm: DiceViewModel = viewModel()) {
    val pool = vm.pool
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Dice") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
            )
        },
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp)
                .padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            ResultArea(vm.result, vm.rollCount)
            PoolLine(pool)
            DieButtons(pool = pool, onAdd = vm::add, onRemove = vm::removeOne)
            Button(
                onClick = vm::roll,
                enabled = !pool.isEmpty,
                modifier = Modifier.fillMaxWidth().height(60.dp),
            ) {
                Text(
                    if (pool.isEmpty) "Roll" else "Roll ${pool.size} ${if (pool.size == 1) "die" else "dice"}",
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

/** Fills whatever height is left. Dice faces shrink so any roll fits without scrolling. */
@Composable
private fun ColumnScope.ResultArea(result: RollResult?, rollCount: Int) {
    val spin = remember { Animatable(0f) }
    LaunchedEffect(rollCount) {
        if (rollCount > 0) {
            spin.snapTo(-90f)
            spin.animateTo(0f)
        }
    }
    Column(
        Modifier.weight(1f).fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (result == null) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    "Pick dice below, then press Roll",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            return@Column
        }
        Text(
            result.describe(),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (result.numbered.isNotEmpty()) {
            Text(
                "${result.total}",
                fontSize = 72.sp,
                lineHeight = 76.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        if (result.coins.isNotEmpty()) {
            Text(
                "${result.heads} heads, ${result.tails} tails" +
                    if (result.numbered.isNotEmpty()) " (coins not in total)" else "",
                style = MaterialTheme.typography.titleMedium,
            )
        }
        BoxWithConstraints(
            Modifier.weight(1f).fillMaxWidth().padding(top = 12.dp),
            contentAlignment = Alignment.Center,
        ) {
            val gap = 8.dp
            val (faceSize, columns) = fitGrid(result.rolls.size, maxWidth, maxHeight, gap)
            Column(verticalArrangement = Arrangement.spacedBy(gap)) {
                result.rolls.chunked(columns).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                        row.forEach { DieFace(it, faceSize, Modifier.rotate(spin.value)) }
                    }
                }
            }
        }
    }
}

/** Largest face size (and the columns it needs) that fits n faces into width x height. */
private fun fitGrid(n: Int, width: Dp, height: Dp, gap: Dp): Pair<Dp, Int> {
    var size = 96f
    while (size > 20f) {
        val cols = ((width.value + gap.value) / (size + gap.value)).toInt().coerceAtLeast(1)
        val rows = (n + cols - 1) / cols
        if (rows * (size + gap.value) - gap.value <= height.value) return size.dp to cols
        size -= 2f
    }
    val cols = ((width.value + gap.value) / (size + gap.value)).toInt().coerceAtLeast(1)
    return size.dp to cols
}

/** One rolled die: its type small on top, the value big. Highest face highlighted, a 1 in red. */
@Composable
private fun DieFace(roll: DieRoll, size: Dp, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val (bg, fg) = when {
        roll.type.isCoin -> colors.secondaryContainer to colors.onSecondaryContainer
        roll.value == roll.type.sides -> colors.primary to colors.onPrimary
        roll.value == 1 -> colors.errorContainer to colors.onErrorContainer
        else -> colors.surfaceContainerHighest to colors.onSurface
    }
    val density = LocalDensity.current
    val valueSp = with(density) { (size * if (roll.type.isCoin) 0.22f else 0.42f).toSp() }
    val labelSp = with(density) { (size * 0.17f).toSp() }
    Column(
        modifier
            .size(size)
            .clip(RoundedCornerShape(size * 0.18f))
            .background(bg)
            .border(BorderStroke(1.dp, colors.outlineVariant), RoundedCornerShape(size * 0.18f)),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(roll.type.label, fontSize = labelSp, lineHeight = labelSp, color = fg.copy(alpha = 0.7f))
        Text(roll.text, fontSize = valueSp, lineHeight = valueSp, fontWeight = FontWeight.Bold, color = fg, maxLines = 1)
    }
}

/** The dice picked for the next roll, or a hint when none are picked. Always two lines tall. */
@Composable
private fun PoolLine(pool: DicePool) {
    Text(
        if (pool.isEmpty) "Tap a die to add it. Hold a die to take one back." else "Next roll: ${pool.describe()}",
        style = if (pool.isEmpty) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.titleMedium,
        color = if (pool.isEmpty) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
        textAlign = TextAlign.Center,
        minLines = 2,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.fillMaxWidth(),
    )
}

/** Two rows of four. Tap adds one die, hold removes one. A badge shows how many are picked. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DieButtons(pool: DicePool, onAdd: (DieType) -> Unit, onRemove: (DieType) -> Unit) {
    val colors = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        DieType.entries.chunked(4).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                row.forEach { type ->
                    val n = pool.count(type)
                    val canAdd = pool.size < DicePool.MAX_DICE
                    BadgedBox(
                        badge = { if (n > 0) Badge { Text("$n") } },
                        modifier = Modifier.weight(1f),
                    ) {
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .height(64.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(colors.secondaryContainer)
                                .combinedClickable(
                                    onClick = { if (canAdd) onAdd(type) },
                                    onLongClick = { onRemove(type) },
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                type.label,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = colors.onSecondaryContainer.copy(alpha = if (canAdd) 1f else 0.5f),
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    }
                }
            }
        }
    }
}
