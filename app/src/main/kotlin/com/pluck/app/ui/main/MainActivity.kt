package com.pluck.app.ui.main

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import com.pluck.app.R
import com.pluck.app.databinding.ActivityMainBinding
import com.pluck.app.ui.about.AboutFragment
import com.pluck.app.ui.games.GamesFragment
import com.pluck.app.ui.history.HistoryFragment
import com.pluck.app.ui.settings.SettingsFragment

/**
 * App shell (spec §9): a bottom navigation bar over four destinations —
 * Games (the supported game cards), History, Settings (app-level), About.
 *
 * Each tab is a fragment swapped into [R.id.navHost]. Tapping a game card in
 * Games opens [com.pluck.app.ui.setup.SetupActivity] to configure and start a
 * run. Fragments are recreated on selection (cheap here; History just re-queries
 * the logbook), which keeps the shell dependency-free (no Navigation component).
 */
class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        if (savedInstanceState == null) {
            show(GamesFragment())
        }
        binding.bottomNav.setOnItemSelectedListener { item ->
            val fragment: Fragment = when (item.itemId) {
                R.id.nav_games -> GamesFragment()
                R.id.nav_history -> HistoryFragment()
                R.id.nav_settings -> SettingsFragment()
                R.id.nav_about -> AboutFragment()
                else -> return@setOnItemSelectedListener false
            }
            show(fragment)
            true
        }
    }

    private fun show(fragment: Fragment) {
        supportFragmentManager.beginTransaction()
            .replace(R.id.navHost, fragment)
            .commit()
    }
}
