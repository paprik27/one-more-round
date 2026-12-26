# One More Round

An Android app that bundles score counters and helpers for tabletop games into one place. Always dark, built with Kotlin and Jetpack Compose.

## Download

Get the latest APK from [Releases](https://github.com/paprik27/one-more-round/releases/latest) and open it on your Android phone (Android 8.0 or newer). Allow installing from unknown sources when Android asks. [Privacy policy](release/privacy-policy.md): the app collects no data.

## What's inside

| Game / tool | What it does |
|---|---|
| **7 Wonders** | End-of-game score counter, one tab per player plus results. Science handles wild symbols, ties break on coins. Leaders and Cities rows can be switched on from the menu. |
| **Poker** | One phone per player. Buy in, bet with +1/+2/+5/+10, All in, Won/Lost. The top half is turned upside down so the table can read your bet. Stack carries over between games. |
| **Dice** | Coin, d4, d6, d8, d10, d12, d20, d100. Tap to add a die, hold to remove, Roll shows every die and the total. |
| **Bela** | Mi/Vi score sheet with zvanja, bela, štiglja and pad, played to 501/701/1001/1501. |
| **Jamb** | Croatian dice game, 1–6 players. Down, up, free and announce columns with all sums worked out. Use real dice, or switch on virtual dice in the Jamb settings; the easy version throws six dice and counts the best five. |
| **Magic the Gathering** | Life counter for 2–10 players on one phone, with poison, energy, experience, radiation, commander tax and commander damage. |
| **Lords of Waterdeep** | Track your own resources, quests, round and final scoring on your phone. |
| **Counter** | One big number with ±1/±5/±10. |

**Settings** (gear on the home screen): font, text size, accent colour, dark or pure black background, show/hide and reorder games, keep screen awake, block notifications during games, and reset all scores.

## Build

1. Open this folder in Android Studio. It downloads Gradle and the Android SDK on first sync.
2. Run on a phone or emulator (Android 8.0 / API 26 or newer).

From the command line: `./gradlew assembleDebug` builds the APK, `./gradlew test` runs the unit tests.

## Adding a game

Add an entry to `app/src/main/java/com/patrik/boardgames/games/GameRegistry.kt` (title, subtitle, icon, screen). The home screen and settings pick it up automatically. Keep its saved scores in its own SharedPreferences file so "Reset all scores" clears them.

## Stack

Kotlin, Jetpack Compose (Material 3), Android Gradle Plugin 9.5, Gradle 9.6, compileSdk/targetSdk 37, minSdk 26.

## Release

Signed release builds use a key kept outside the repo (see `release/PLAY-CHECKLIST.md`). `./gradlew assembleRelease bundleRelease` builds the APK for sideloading and the AAB for Google Play. Store listing, privacy policy, screenshots and the Play checklist are in `release/`.
