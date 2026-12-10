package com.patrik.boardgames.games.counter

import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Text size that keeps the number on one line as it gets longer. */
internal fun counterTextSize(value: Int): Int = when ("$value".length) {
    in 0..3 -> 160
    4 -> 128
    5 -> 104
    6 -> 88
    else -> 72
}

/** One big number with -10 -5 -1 / +1 +5 +10. Saved on every change, so it survives closing the app. */
@Composable
fun CounterScreen(onBack: () -> Unit) {
    val prefs = LocalContext.current.applicationContext
        .getSharedPreferences("counter", Context.MODE_PRIVATE)
    var value by remember { mutableIntStateOf(prefs.getInt("value", 0)) }
    var menuOpen by remember { mutableStateOf(false) }

    fun set(v: Int) {
        value = v
        prefs.edit().putInt("value", v).apply()
    }

    Surface(color = MaterialTheme.colorScheme.background) {
        Column(Modifier.fillMaxSize().safeDrawingPadding().padding(16.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
                Text("Counter", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                Box {
                    IconButton(onClick = { menuOpen = true }) {
                        Icon(Icons.Filled.MoreVert, contentDescription = "More")
                    }
                    DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                        DropdownMenuItem(
                            text = { Text("Reset to 0") },
                            onClick = { menuOpen = false; set(0) },
                        )
                    }
                }
            }

            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Text(
                    if (value < 0) "−${-value}" else "$value",
                    fontSize = counterTextSize(value).sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    color = MaterialTheme.colorScheme.primary,
                )
            }

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StepButton(-10, value, ::set)
                StepButton(-5, value, ::set)
                StepButton(-1, value, ::set)
            }
            Row(
                Modifier.fillMaxWidth().padding(top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                StepButton(1, value, ::set)
                StepButton(5, value, ::set)
                StepButton(10, value, ::set)
            }
        }
    }
}

@Composable
private fun RowScope.StepButton(step: Int, value: Int, set: (Int) -> Unit) {
    val label = if (step < 0) "−${-step}" else "+$step"
    val mod = Modifier.weight(1f).height(80.dp)
    val pad = PaddingValues(0.dp)
    val text: @Composable RowScope.() -> Unit = {
        Text(label, fontSize = 28.sp, fontWeight = FontWeight.Bold)
    }
    if (step > 0) {
        Button(onClick = { set(value + step) }, modifier = mod, contentPadding = pad, content = text)
    } else {
        FilledTonalButton(onClick = { set(value + step) }, modifier = mod, contentPadding = pad, content = text)
    }
}
