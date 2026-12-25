pluginManagement {
    repositories {
        google {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google.*")
                includeGroupByRegex("androidx.*")
            }
        }
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "pluck"

// Pure-Kotlin logic modules (no Android dependency — unit-testable on the JVM).
// The Brain lives here so that "adding a game means adding a card, not changing
// the Brain" (spec §2).
include(":core")
include(":cards")

// Android application: the Eyes (screen reading), Hands (taps), UI, and wiring.
include(":app")

