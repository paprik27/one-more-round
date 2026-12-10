// Versions checked Dec 2026; Android Studio will offer upgrades if newer ones exist.
plugins {
    id("com.android.application") version "9.5.1" apply false
    // AGP 9 has Kotlin built in; this plugin only adds the Compose compiler
    // (and pins the Kotlin version it uses).
    id("org.jetbrains.kotlin.plugin.compose") version "2.4.21" apply false
}
