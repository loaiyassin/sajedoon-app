package com.sajedoon.app

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.View
import android.view.WindowManager
import android.widget.TextView
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.content.ContextCompat
import androidx.core.os.LocaleListCompat
import androidx.core.view.GravityCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.drawerlayout.widget.DrawerLayout
import androidx.fragment.app.Fragment
import com.sajedoon.app.data.PrayerTimeCalculator
import com.sajedoon.app.data.PrefsManager
import com.sajedoon.app.databinding.ActivityMainBinding
import com.sajedoon.app.notifications.PrayerAlarmScheduler
import com.sajedoon.app.ui.ThemeHelper
import com.sajedoon.app.ui.adhkar.AdhkarFragment
import com.sajedoon.app.ui.prayers.PrayersFragment
import com.sajedoon.app.ui.qibla.QiblaFragment
import com.sajedoon.app.ui.quran.QuranFragment
import com.sajedoon.app.ui.settings.SettingsFragment
import java.util.Calendar
import java.util.TimeZone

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

    private val initialLocationPermLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        prefs.hasAttemptedAutoGps = true
        val granted = result[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            result[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            (supportFragmentManager.findFragmentByTag(TAG_PRAYERS) as? PrayersFragment)
                ?.triggerGpsRefresh(silent = false)
        } else {
            Toast.makeText(this, R.string.gps_permission_needed, Toast.LENGTH_LONG).show()
        }
        // Request notification permission sequentially AFTER location prompt completes
        requestNotificationsIfNeeded()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        prefs = PrefsManager(this)
        val themeOpt = ThemeHelper.optionFor(prefs.themeIndex)
        setTheme(themeOpt.styleRes)

        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        WindowInsetsControllerCompat(window, window.decorView).apply {
            isAppearanceLightStatusBars = themeOpt.isLight
            isAppearanceLightNavigationBars = themeOpt.isLight
        }

        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        applySystemBarInsets()

        activeTabId = savedInstanceState?.getInt(KEY_ACTIVE_TAB, R.id.nav_prayers) ?: R.id.nav_prayers

        setupTopBarAndDrawer()

        switchToTab(activeTabId)

        // Sequential permission flow: run after first layout pass so PrayersFragment's view
        // and viewLifecycleOwner are guaranteed to be created before any GPS refresh runs.
        if (savedInstanceState == null) {
            binding.drawerLayout.post {
                if (!isFinishing && !isDestroyed) {
                    runStartupPermissionsAndLocation()
                }
            }
        }
        PrayerAlarmScheduler.scheduleTodayAndTomorrow(this)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putInt(KEY_ACTIVE_TAB, activeTabId)
    }

    private fun applySystemBarInsets() {
        val topBarInitialPadTop = binding.topAppBar.paddingTop
        val contentInitialPadBottom = binding.mainContentRoot.paddingBottom

        ViewCompat.setOnApplyWindowInsetsListener(binding.mainContentRoot) { _, insets ->
            val sysBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            binding.topAppBar.setPadding(
                binding.topAppBar.paddingLeft,
                topBarInitialPadTop + sysBars.top,
                binding.topAppBar.paddingRight,
                binding.topAppBar.paddingBottom
            )
            binding.mainContentRoot.setPadding(
                binding.mainContentRoot.paddingLeft,
                binding.mainContentRoot.paddingTop,
                binding.mainContentRoot.paddingRight,
                contentInitialPadBottom + sysBars.bottom
            )
            insets
        }
    }

    private fun setupTopBarAndDrawer() {
        binding.btnQuickLang.text = if (prefs.language == "ar") "EN" else "عربي"
        binding.btnQuickLang.setOnClickListener {
            val nextLang = if (prefs.language == "ar") "en" else "ar"
            switchLanguage(nextLang)
        }

        binding.btnOpenDrawer.setOnClickListener {
            refreshDrawerHeader()
            binding.drawerLayout.openDrawer(GravityCompat.START)
        }

        binding.drawerLayout.addDrawerListener(object : DrawerLayout.SimpleDrawerListener() {
            override fun onDrawerOpened(drawerView: View) {
                refreshDrawerHeader()
            }
        })

        binding.navigationView.setNavigationItemSelectedListener { item ->
            binding.drawerLayout.closeDrawer(GravityCompat.START)
            if (item.itemId != activeTabId) {
                switchToTab(item.itemId)
            }
            true
        }

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (binding.drawerLayout.isDrawerOpen(GravityCompat.START)) {
                    binding.drawerLayout.closeDrawer(GravityCompat.START)
                } else if (activeTabId != R.id.nav_prayers) {
                    switchToTab(R.id.nav_prayers)
                } else {
                    isEnabled = false
                    onBackPressedDispatcher.onBackPressed()
                }
            }
        })

        refreshDrawerHeader()
    }

    fun refreshDrawerHeader() {
        if (!::binding.isInitialized) return
        if (binding.navigationView.headerCount == 0) return
        val header = binding.navigationView.getHeaderView(0) ?: return
        val isArabic = prefs.language == "ar"
        val tz = TimeZone.getTimeZone(prefs.timezoneId)
        val cal = Calendar.getInstance(tz)
        header.findViewById<TextView>(R.id.tvDrawerCity)?.text = prefs.displayCityName(isArabic)
        header.findViewById<TextView>(R.id.tvDrawerHijri)?.text =
            PrayerTimeCalculator.hijriDateString(cal, isArabic)
    }

    fun onLocationUpdated() {
        refreshDrawerHeader()
        (supportFragmentManager.findFragmentByTag(TAG_QIBLA) as? QiblaFragment)?.refreshLocationInfo()
    }

    fun setTopBarVisible(visible: Boolean) {
        if (!::binding.isInitialized) return
        val vis = if (visible) View.VISIBLE else View.GONE
        binding.topAppBar.visibility = vis
        binding.topBarDivider.visibility = vis
    }

    fun applyThemeAndRecreate() {
        recreate()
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
            val fTag = f.tag ?: continue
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

        binding.navigationView.setCheckedItem(itemId)
        updateScreenBehavior(itemId)
    }

    private fun updateScreenBehavior(itemId: Int) {
        setTopBarVisible(true)
        binding.tvTopBarTitle.text = when (itemId) {
            R.id.nav_quran -> getString(R.string.quran_title)
            R.id.nav_qibla -> getString(R.string.qibla_title)
            R.id.nav_adhkar -> getString(R.string.adhkar_title)
            R.id.nav_settings -> getString(R.string.settings_title)
            else -> getString(R.string.app_name)
        }

        // Keep screen awake during Quran recitation and Adhkar reading
        val keepAwake = (itemId == R.id.nav_quran || itemId == R.id.nav_adhkar)
        if (keepAwake) {
            window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    private fun hasLocationPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            this, Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(
                this, Manifest.permission.ACCESS_COARSE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
    }

    private fun runStartupPermissionsAndLocation() {
        if (!hasLocationPermission() && !prefs.hasAttemptedAutoGps) {
            // Ask for Location FIRST on initial install (never collide with Notification dialog)
            initialLocationPermLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        } else {
            if (hasLocationPermission() && (prefs.cityId == "gps" || !prefs.hasAttemptedAutoGps)) {
                prefs.hasAttemptedAutoGps = true
                (supportFragmentManager.findFragmentByTag(TAG_PRAYERS) as? PrayersFragment)
                    ?.triggerGpsRefresh(silent = true)
            }
            requestNotificationsIfNeeded()
        }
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

    companion object {
        private const val KEY_ACTIVE_TAB = "active_tab"
        private const val TAG_PRAYERS = "tab_prayers"
        private const val TAG_QURAN = "tab_quran"
        private const val TAG_QIBLA = "tab_qibla"
        private const val TAG_ADHKAR = "tab_adhkar"
        private const val TAG_SETTINGS = "tab_settings"
    }
}
