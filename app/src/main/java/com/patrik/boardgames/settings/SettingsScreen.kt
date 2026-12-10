package com.patrik.boardgames.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.patrik.boardgames.games.GameEntry

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    settings: AppSettings,
    games: List<GameEntry>,
    onChange: (AppSettings) -> Unit,
    dndAllowed: Boolean,
    onAllowDnd: () -> Unit,
    onResetScores: () -> Unit,
    onBack: () -> Unit,
) {
    val allIds = games.map { it.id }
    val byId = games.associateBy { it.id }
    var confirmReset by remember { mutableStateOf(false) }
    if (confirmReset) {
        AlertDialog(
            onDismissRequest = { confirmReset = false },
            title = { Text("Reset all scores?") },
            text = { Text("This clears the scores and saved games in every game, including your poker stack. Your settings stay. This can't be undone.") },
            confirmButton = {
                TextButton(onClick = { confirmReset = false; onResetScores() }) {
                    Text("Reset", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = { confirmReset = false }) { Text("Cancel") } },
        )
    }
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Settings") },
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
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            Section("Games on the home screen", "Switch off games you don't play. Arrows change the order.") {
                Card(Modifier.fillMaxWidth()) {
                    val order = settings.orderedIds(allIds)
                    order.forEachIndexed { i, id ->
                        val game = byId.getValue(id)
                        val shown = id !in settings.hiddenGames
                        if (i > 0) HorizontalDivider()
                        Row(
                            Modifier.padding(start = 16.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                game.title,
                                style = MaterialTheme.typography.titleMedium,
                                modifier = Modifier.weight(1f).alpha(if (shown) 1f else 0.45f),
                            )
                            Switch(checked = shown, onCheckedChange = { onChange(settings.setHidden(id, !it)) })
                            IconButton(onClick = { onChange(settings.move(id, -1, allIds)) }, enabled = i > 0) {
                                Icon(Icons.Filled.KeyboardArrowUp, contentDescription = "Move ${game.title} up")
                            }
                            IconButton(
                                onClick = { onChange(settings.move(id, +1, allIds)) },
                                enabled = i < order.lastIndex,
                            ) {
                                Icon(Icons.Filled.KeyboardArrowDown, contentDescription = "Move ${game.title} down")
                            }
                        }
                    }
                }
            }

            Section("During games") {
                Card(Modifier.fillMaxWidth()) {
                    SwitchRow(
                        title = "Keep screen awake",
                        hint = "The screen stays on while a game is open.",
                        checked = settings.keepAwake,
                        onChecked = { onChange(settings.copy(keepAwake = it)) },
                    )
                    HorizontalDivider()
                    SwitchRow(
                        title = "Block notifications",
                        hint = "Turns on Do Not Disturb while a game is open and back off when you leave it. Alarms still ring.",
                        checked = settings.blockNotifications,
                        onChecked = {
                            onChange(settings.copy(blockNotifications = it))
                            if (it && !dndAllowed) onAllowDnd()
                        },
                    )
                    if (settings.blockNotifications && !dndAllowed) {
                        Text(
                            "Needs permission: tap here, find One More Round in the list and allow it.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(onClick = onAllowDnd)
                                .padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
                        )
                    }
                }
            }

            Section("Font") {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FontChoice.entries.forEach { f ->
                        FilterChip(
                            selected = settings.font == f,
                            onClick = { onChange(settings.copy(font = f)) },
                            label = { Text(f.label) },
                        )
                    }
                }
            }

            Section("Text size") {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextSizeChoice.entries.forEach { s ->
                        FilterChip(
                            selected = settings.textSize == s,
                            onClick = { onChange(settings.copy(textSize = s)) },
                            label = { Text(s.label) },
                        )
                    }
                }
            }

            Section("Colour") {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    AccentChoice.entries.forEach { a ->
                        AccentDot(a, selected = settings.accent == a) { onChange(settings.copy(accent = a)) }
                    }
                }
                Text(
                    "Selected: ${settings.accent.label}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Section("Background") {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    BackgroundChoice.entries.forEach { b ->
                        FilterChip(
                            selected = settings.background == b,
                            onClick = { onChange(settings.copy(background = b)) },
                            label = { Text(b.label) },
                        )
                    }
                }
            }

            Section("Scores", "Clears the scores and saved games in every game. Your settings stay.") {
                OutlinedButton(
                    onClick = { confirmReset = true },
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("Reset all scores") }
            }

            TextButton(onClick = { onChange(AppSettings()) }) { Text("Reset all settings") }
        }
    }
}

@Composable
private fun SwitchRow(title: String, hint: String, checked: Boolean, onChecked: (Boolean) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable { onChecked(!checked) }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(hint, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onChecked)
    }
}

@Composable
private fun Section(title: String, hint: String? = null, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
        if (hint != null) {
            Text(hint, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        content()
    }
}

/** A round colour swatch. "Phone colours" shows a split swatch since its colour depends on the wallpaper. */
@Composable
private fun AccentDot(choice: AccentChoice, selected: Boolean, onClick: () -> Unit) {
    val ring = if (selected) MaterialTheme.colorScheme.onSurface else Color.Transparent
    Box(
        Modifier
            .size(44.dp)
            .clip(CircleShape)
            .border(3.dp, ring, CircleShape)
            .clickable(onClick = onClick)
            .padding(5.dp)
            .clip(CircleShape)
            .background(choice.argb?.let { Color(it) } ?: MaterialTheme.colorScheme.surfaceVariant),
        contentAlignment = Alignment.Center,
    ) {
        if (choice.argb == null) {
            Text("A", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else if (selected) {
            Icon(Icons.Filled.Check, contentDescription = null, tint = Color.Black.copy(alpha = 0.7f))
        }
    }
}
