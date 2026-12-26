package com.sajedoon.app

import android.Manifest
import android.content.Context
import android.location.Location
import android.location.LocationManager
import android.os.Build
import android.os.Looper
import androidx.core.view.GravityCompat
import androidx.drawerlayout.widget.DrawerLayout
import com.google.android.material.navigation.NavigationView
import com.sajedoon.app.data.PrefsManager
import com.sajedoon.app.ui.ThemeHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [Build.VERSION_CODES.UPSIDE_DOWN_CAKE])
class MainActivityLaunchTest {

    @Test
    fun launchesWithPreGrantedLocationAndCachedGps() {
        val app = RuntimeEnvironment.getApplication()
        shadowOf(app).grantPermissions(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION,
            Manifest.permission.POST_NOTIFICATIONS
        )
        val lm = app.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        val loc = Location(LocationManager.GPS_PROVIDER).apply {
            latitude = 25.3313
            longitude = 56.3420
            time = System.currentTimeMillis()
        }
        @Suppress("DEPRECATION")
        shadowOf(lm).setLastKnownLocation(LocationManager.GPS_PROVIDER, loc)

        val prefs = PrefsManager(app)
        prefs.cityId = "gps"

        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        shadowOf(Looper.getMainLooper()).idle()

        val activity = controller.get()
        // Verify no duplicate PrayersFragment instances exist
        assertEquals(1, activity.supportFragmentManager.fragments.size)
        controller.pause().stop().destroy()
    }

    @Test
    fun launchesFreshInstallAndRequestsLocation() {
        val app = RuntimeEnvironment.getApplication()
        val prefs = PrefsManager(app)
        prefs.hasAttemptedAutoGps = false

        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        shadowOf(Looper.getMainLooper()).idle()

        val activity = controller.get()
        assertEquals(1, activity.supportFragmentManager.fragments.size)
        controller.pause().stop().destroy()
    }

    @Test
    fun launchesAllThemesDrawerNavigationAndRecreate() {
        val app = RuntimeEnvironment.getApplication()
        val prefs = PrefsManager(app)
        for (theme in ThemeHelper.themes) {
            prefs.themeIndex = theme.index
            val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
            shadowOf(Looper.getMainLooper()).idle()

            val activity = controller.get()
            val drawer = activity.findViewById<DrawerLayout>(R.id.drawerLayout)
            val navView = activity.findViewById<NavigationView>(R.id.navigationView)

            // Open drawer via top bar menu button (and non-animated check for Robolectric)
            activity.findViewById<android.view.View>(R.id.btnOpenDrawer).performClick()
            drawer.openDrawer(GravityCompat.START, false)
            shadowOf(Looper.getMainLooper()).idle()
            assertTrue(drawer.isDrawerOpen(GravityCompat.START))

            // Switch across tabs via NavigationView
            for (tabId in listOf(
                R.id.nav_prayers,
                R.id.nav_qibla,
                R.id.nav_adhkar,
                R.id.nav_settings
            )) {
                val menuItem = navView.menu.findItem(tabId)
                navView.menu.performIdentifierAction(menuItem.itemId, 0)
                drawer.closeDrawer(GravityCompat.START, false)
                shadowOf(Looper.getMainLooper()).idle()
                assertFalse(drawer.isDrawerOpen(GravityCompat.START))
            }

            // Simulate theme recreate while on Settings tab
            controller.recreate()
            shadowOf(Looper.getMainLooper()).idle()
            controller.pause().stop().destroy()
        }
    }
}
