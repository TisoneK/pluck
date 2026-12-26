plugins {
    alias(libs.plugins.kotlin.jvm)
}

// The Eyes' portable half: screen-recognition logic over a pixel abstraction,
// with no Android dependency, so it is unit-testable on the JVM against real
// reference frames (ADR-1). The Android Bitmap adapter and OCR live in :app.

dependencies {
    implementation(project(":core"))

    testImplementation(libs.junit)
}

kotlin {
    jvmToolchain(17)
}
