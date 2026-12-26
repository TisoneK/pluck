package com.pluck.app.ui

import android.content.res.Configuration
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.WindowCompat
import com.pluck.app.settings.PluckPrefs

/**
 * Base activity that applies the owner's chosen brand palette (Settings →
 * Appearance) before the content is created, so every screen is recolored by
 * the one setting. Also keeps the system-bar icons legible against the themed
 * background in light and dark.
 */
abstract class ThemedActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        setTheme(PluckPrefs.themeRes(this))
        super.onCreate(savedInstanceState)
    }

    override fun onStart() {
        super.onStart()
        val night = (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES
        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = !night
            isAppearanceLightNavigationBars = !night
        }
    }
}
