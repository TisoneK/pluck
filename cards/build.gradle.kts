plugins {
    alias(libs.plugins.kotlin.jvm)
}

// Game cards. Pure Kotlin, like :core — a card is rule-level data plus a
// verification rule. The Android-specific recognition and tap coordinates for
// a card live in the :app layer, which maps them onto :core's GameState.
//
// Adding a game = adding a card here (spec §2); the Brain in :core never changes.

dependencies {
    implementation(project(":core"))

    testImplementation(libs.junit)
}

kotlin {
    jvmToolchain(17)
}
