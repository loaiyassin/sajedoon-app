package com.sajedoon.app

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.View
import android.view.WindowManager
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.content.ContextCompat
import androidx.core.os.LocaleListCompat
import androidx.core.view.WindowCompat
import androidx.fragment.app.Fragment
import com.sajedoon.app.data.PrefsManager
import com.sajedoon.app.databinding.ActivityMainBinding
import com.sajedoon.app.notifications.PrayerAlarmScheduler
import com.sajedoon.app.ui.adhkar.AdhkarFragment
import com.sajedoon.app.ui.prayers.PrayersFragment
import com.sajedoon.app.ui.qibla.QiblaFragment
import com.sajedoon.app.ui.quran.QuranFragment
import com.sajedoon.app.ui.settings.SettingsFragment

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var prefs: PrefsManager
    private var activeTabId: Int = R.id.nav_prayers

    private val notifPermLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            PrayerAlarmScheduler.scheduleTodayAndTomorrow(this)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        prefs = PrefsManager(this)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        refreshBackground()

        activeTabId = savedInstanceState?.getInt(KEY_ACTIVE_TAB, R.id.nav_prayers) ?: R.id.nav_prayers

        // Set initial selected item BEFORE attaching the listener to prevent duplicate switchToTab calls
        binding.bottomNavigation.selectedItemId = activeTabId
        binding.bottomNavigation.setOnItemSelectedListener { item ->
            switchToTab(item.itemId)
            true
        }
        binding.bottomNavigation.setOnItemReselectedListener { /* no-op */ }

        switchToTab(activeTabId)

        requestNotificationsIfNeeded()
        PrayerAlarmScheduler.scheduleTodayAndTomorrow(this)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putInt(KEY_ACTIVE_TAB, activeTabId)
    }

    fun refreshBackground() {
        binding.ivAppBackground.setImageResource(prefs.currentBackgroundDrawable())
    }

    fun switchLanguage(lang: String) {
        if (prefs.language == lang) return
        prefs.language = lang
        PrayerAlarmScheduler.scheduleTodayAndTomorrow(this)
        AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(lang))
    }

    private fun switchToTab(itemId: Int) {
        activeTabId = itemId
        val tag = tagForTab(itemId)
        val fm = supportFragmentManager
        if (!fm.isStateSaved) {
            fm.executePendingTransactions()
        }

        val tx = fm.beginTransaction()
        var target: Fragment? = null
        val seenTags = mutableSetOf<String>()

        // Walk ALL attached fragments to hide non-active tabs and remove any stale duplicates
        for (f in fm.fragments) {
            val fTag = f.tag
            if (fTag == null) continue
            if (fTag == tag) {
                if (target == null) {
                    target = f
                } else {
                    tx.remove(f)
                }
            } else if (seenTags.add(fTag)) {
                if (!f.isHidden) {
                    tx.hide(f)
                }
            } else {
                tx.remove(f)
            }
        }

        if (target == null) {
            target = createFragment(itemId)
            tx.add(R.id.fragmentContainer, target, tag)
        } else if (target.isHidden) {
            tx.show(target)
        }

        if (!fm.isStateSaved) {
            tx.commitNow()
        } else {
            tx.commitAllowingStateLoss()
        }

        updateScreenBehavior(itemId)
    }

    private fun updateScreenBehavior(itemId: Int) {
        // Show clean mosque wallpapers on Home (Prayers) and Qibla;
        // Use solid opaque calm reading surfaces on Quran, Adhkar, and Settings.
        val showWallpaper = (itemId == R.id.nav_prayers || itemId == R.id.nav_qibla)
        binding.ivAppBackground.visibility = if (showWallpaper) View.VISIBLE else View.GONE
        binding.scrimOverlay.visibility = if (showWallpaper) View.VISIBLE else View.GONE

        // Keep screen awake during Quran recitation and Adhkar reading
        val keepAwake = (itemId == R.id.nav_quran || itemId == R.id.nav_adhkar)
        if (keepAwake) {
            window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    private fun tagForTab(itemId: Int): String = when (itemId) {
        R.id.nav_quran -> TAG_QURAN
        R.id.nav_qibla -> TAG_QIBLA
        R.id.nav_adhkar -> TAG_ADHKAR
        R.id.nav_settings -> TAG_SETTINGS
        else -> TAG_PRAYERS
    }

    private fun createFragment(itemId: Int): Fragment = when (itemId) {
        R.id.nav_quran -> QuranFragment()
        R.id.nav_qibla -> QiblaFragment()
        R.id.nav_adhkar -> AdhkarFragment()
        R.id.nav_settings -> SettingsFragment()
        else -> PrayersFragment()
    }

    private fun requestNotificationsIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && prefs.notificationsEnabled) {
            val granted = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    companion object {
        private const val KEY_ACTIVE_TAB = "active_tab"
        private const val TAG_PRAYERS = "tab_prayers"
        private const val TAG_QURAN = "tab_quran"
        private const val TAG_QIBLA = "tab_qibla"
        private const val TAG_ADHKAR = "tab_adhkar"
        private const val TAG_SETTINGS = "tab_settings"
    }
}
