plugins {
    alias(libs.plugins.kotlin.jvm)
}

// Pure-Kotlin logic. No Android APIs here — this is the "Brain" plus the
// domain model and the contracts the Eyes, Hands and Logbook implement.
// Keeping it Android-free is what lets Watch-only decisions be unit-tested
// with no device and no money (spec §12).

dependencies {
    implementation(libs.kotlinx.coroutines.core)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
}

kotlin {
    jvmToolchain(17)
}
