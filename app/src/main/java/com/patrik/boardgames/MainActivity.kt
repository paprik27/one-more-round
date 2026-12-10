package com.patrik.boardgames

import android.os.Bundle
import android.widget.Toast
import android.graphics.Color
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.patrik.boardgames.games.GameRegistry
import com.patrik.boardgames.home.HomeScreen
import com.patrik.boardgames.settings.GameDnd
import com.patrik.boardgames.settings.PrefsSettingsStore
import com.patrik.boardgames.settings.ScoreReset
import com.patrik.boardgames.settings.SettingsScreen
import com.patrik.boardgames.ui.theme.BoardGamesTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Always dark: light status-bar icons on a dark background.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        setContent { App() }
    }
}

private const val SETTINGS = "settings"

/**
 * Very small navigator: the home screen, Settings, or one open game/tool.
 * Kept deliberately simple; swap for navigation-compose if the app grows deep screens.
 */
@Composable
private fun App() {
    val context = LocalContext.current
    val store = remember { PrefsSettingsStore(context) }
    var settings by remember { mutableStateOf(store.load()) }
    val allIds = GameRegistry.all.map { it.id }
    // Puts back Do Not Disturb if the app was killed during a game last time.
    val dnd = remember { GameDnd(context).also { it.stop() } }
    var dndAllowed by remember { mutableStateOf(dnd.hasPermission) }
    val lifecycle = LocalLifecycleOwner.current.lifecycle

    BoardGamesTheme(settings) {
        var openId by rememberSaveable { mutableStateOf<String?>(null) }
        val inGame = openId != null && openId != SETTINGS && GameRegistry.byId(openId!!) != null

        // Phone lies on the table during a game: don't let the screen go dark (Settings > Keep screen awake).
        val view = LocalView.current
        val awake = inGame && settings.keepAwake
        DisposableEffect(view, awake) {
            view.keepScreenOn = awake
            onDispose { view.keepScreenOn = false }
        }

        // Do Not Disturb only while a game is on screen; off again when leaving the game or the app.
        val silence = inGame && settings.blockNotifications
        DisposableEffect(lifecycle, silence) {
            val observer = LifecycleEventObserver { _, event ->
                when (event) {
                    Lifecycle.Event.ON_START -> if (silence) dnd.start()
                    Lifecycle.Event.ON_RESUME -> dndAllowed = dnd.hasPermission
                    Lifecycle.Event.ON_STOP -> dnd.stop()
                    else -> Unit
                }
            }
            lifecycle.addObserver(observer)
            onDispose {
                lifecycle.removeObserver(observer)
                dnd.stop()
            }
        }

        when (openId) {
            null -> HomeScreen(
                entries = settings.visibleIds(allIds).mapNotNull { GameRegistry.byId(it) },
                onOpen = { openId = it.id },
                onSettings = { openId = SETTINGS },
            )
            SETTINGS -> {
                BackHandler { openId = null }
                SettingsScreen(
                    settings = settings,
                    games = GameRegistry.all,
                    onChange = { settings = it; store.save(it) },
                    dndAllowed = dndAllowed,
                    onAllowDnd = { dnd.openPermissionScreen(context) },
                    onResetScores = {
                        ScoreReset.resetAll(context)
                        // Games that keep their state in a ViewModel (7 Wonders, Dice, ...) start fresh too.
                        (context as? ComponentActivity)?.viewModelStore?.clear()
                        Toast.makeText(context, "All scores reset", Toast.LENGTH_SHORT).show()
                    },
                    onBack = { openId = null },
                )
            }
            else -> {
                val open = GameRegistry.byId(openId!!)
                if (open == null) {
                    openId = null
                } else {
                    BackHandler { openId = null }
                    open.content { openId = null }
                }
            }
        }
    }
}
