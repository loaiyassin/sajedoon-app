package com.sajedoon.app.ui.prayers

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.Bundle
import android.os.CancellationSignal
import android.os.Handler
import android.os.Looper
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ListView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.sajedoon.app.MainActivity
import com.sajedoon.app.R
import com.sajedoon.app.data.CalculationMethod
import com.sajedoon.app.data.CitiesData
import com.sajedoon.app.data.CityInfo
import com.sajedoon.app.data.PrayerTimeCalculator
import com.sajedoon.app.data.PrefsManager
import com.sajedoon.app.databinding.FragmentPrayersBinding
import com.sajedoon.app.notifications.PrayerAlarmScheduler
import com.sajedoon.app.ui.ThemeHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

class PrayersFragment : Fragment() {

    private var _binding: FragmentPrayersBinding? = null
    private val binding get() = _binding!!
    private val prefs: PrefsManager by lazy { PrefsManager(requireContext()) }

    private val handler = Handler(Looper.getMainLooper())
    private var nextPrayerMillis: Long = 0L
    private var nextPrayerName: String = ""
    private var activeRowIndex: Int = -1
    private val rowViews = mutableListOf<View>()
    private var pendingSilentGps = false
    private var pendingDeferredGps = false
    private var pendingDeferredSilent = true

    private val tickRunnable = object : Runnable {
        override fun run() {
            if (_binding == null) return
            updateCountdownOnly()
            handler.postDelayed(this, 1000L)
        }
    }

    private val locationPermLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        prefs.hasAttemptedAutoGps = true
        val granted = result[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            result[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            fetchGpsLocation(silent = pendingSilentGps)
        } else if (isAdded && !pendingSilentGps) {
            Toast.makeText(requireContext(), R.string.gps_permission_needed, Toast.LENGTH_LONG).show()
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentPrayersBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.tvFooterDev.text =
            "${getString(R.string.developer_label)}: ${getString(R.string.developer_name)}"

        binding.btnChangeCity.setOnClickListener { showCityPickerDialog() }
        binding.btnDetectGps.setOnClickListener { requestGpsLocation(silent = false) }

        refreshPrayerTimes()

        if (pendingDeferredGps) {
            pendingDeferredGps = false
            triggerGpsRefresh(silent = pendingDeferredSilent)
        }
    }

    override fun onResume() {
        super.onResume()
        refreshPrayerTimes()
        startTicker()
    }

    override fun onPause() {
        super.onPause()
        stopTicker()
    }

    override fun onHiddenChanged(hidden: Boolean) {
        super.onHiddenChanged(hidden)
        if (!hidden && _binding != null) {
            refreshPrayerTimes()
            startTicker()
        } else {
            stopTicker()
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        stopTicker()
        rowViews.clear()
        _binding = null
    }

    fun triggerGpsRefresh(silent: Boolean) {
        if (!isAdded || _binding == null || view == null) {
            pendingDeferredGps = true
            pendingDeferredSilent = silent
            return
        }
        if (hasLocationPermission()) {
            fetchGpsLocation(silent)
        } else {
            requestGpsLocation(silent)
        }
    }

    private fun startTicker() {
        handler.removeCallbacks(tickRunnable)
        handler.post(tickRunnable)
    }

    private fun stopTicker() {
        handler.removeCallbacks(tickRunnable)
    }

    private fun isArabicUi(): Boolean = prefs.language == "ar"

    private fun hasLocationPermission(): Boolean {
        val ctx = context ?: return false
        return ContextCompat.checkSelfPermission(
            ctx, Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(
                ctx, Manifest.permission.ACCESS_COARSE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
    }

    fun refreshPrayerTimes() {
        if (_binding == null || !isAdded) return
        val ctx = requireContext()
        val isArabic = isArabicUi()
        val tz = TimeZone.getTimeZone(prefs.timezoneId)
        val todayCal = Calendar.getInstance(tz)
        val method = CalculationMethod.entries[prefs.calcMethodIndex]

        binding.tvCityName.text = prefs.displayCityName(isArabic)
        binding.tvHijriDate.text = PrayerTimeCalculator.hijriDateString(todayCal, isArabic)

        val gregLocale = if (isArabic) Locale("ar") else Locale.ENGLISH
        val gregFmt = SimpleDateFormat("EEEE, d MMMM yyyy", gregLocale).apply { timeZone = tz }
        binding.tvGregorianDate.text = gregFmt.format(todayCal.time)

        val todayTimes = PrayerTimeCalculator.calculateForCalendar(
            todayCal, prefs.latitude, prefs.longitude, prefs.timezoneId, method, prefs.hanafiAsr
        )

        val items = listOf(
            getString(R.string.prayer_fajr) to todayTimes.fajr,
            getString(R.string.prayer_sunrise) to todayTimes.sunrise,
            getString(R.string.prayer_dhuhr) to todayTimes.dhuhr,
            getString(R.string.prayer_asr) to todayTimes.asr,
            getString(R.string.prayer_maghrib) to todayTimes.maghrib,
            getString(R.string.prayer_isha) to todayTimes.isha
        )

        val now = System.currentTimeMillis()
        var foundIdx = -1
        var targetMillis = 0L
        var targetName = ""

        for (i in items.indices) {
            val epoch = PrayerTimeCalculator.hoursToEpochMillis(todayCal, items[i].second, prefs.timezoneId)
            if (epoch > now) {
                foundIdx = i
                targetMillis = epoch
                targetName = items[i].first
                break
            }
        }

        if (foundIdx == -1) {
            val tomorrowCal = (todayCal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, 1) }
            val tomorrowTimes = PrayerTimeCalculator.calculateForCalendar(
                tomorrowCal, prefs.latitude, prefs.longitude, prefs.timezoneId, method, prefs.hanafiAsr
            )
            foundIdx = 0
            targetMillis = PrayerTimeCalculator.hoursToEpochMillis(
                tomorrowCal, tomorrowTimes.fajr, prefs.timezoneId
            )
            targetName = getString(R.string.prayer_fajr)
        }

        activeRowIndex = foundIdx
        nextPrayerMillis = targetMillis
        nextPrayerName = targetName
        binding.tvNextPrayerName.text = nextPrayerName

        val colorAccentSoft = ThemeHelper.resolveAttrColor(ctx, R.attr.sajedoonAccentSoft)
        val colorAccent = ThemeHelper.resolveAttrColor(ctx, R.attr.sajedoonAccent)
        val colorTextPrimary = ThemeHelper.resolveAttrColor(ctx, R.attr.sajedoonTextPrimary)

        val container = binding.prayerListContainer
        container.removeAllViews()
        rowViews.clear()
        val inflater = LayoutInflater.from(ctx)

        items.forEachIndexed { index, (name, hours) ->
            val row = inflater.inflate(R.layout.item_prayer_row, container, false)
            val tvName = row.findViewById<TextView>(R.id.tvPrayerName)
            val tvTime = row.findViewById<TextView>(R.id.tvPrayerTime)
            tvName.text = name
            tvTime.text = PrayerTimeCalculator.formatTime(hours, isArabic)
            if (index == activeRowIndex) {
                row.setBackgroundResource(R.drawable.glass_card_active_bg)
                tvName.setTextColor(colorAccentSoft)
                tvTime.setTextColor(colorAccent)
            } else {
                row.background = null
                tvName.setTextColor(colorTextPrimary)
                tvTime.setTextColor(colorAccentSoft)
            }
            container.addView(row)
            rowViews.add(row)
        }

        updateCountdownOnly()
    }

    private fun updateCountdownOnly() {
        val diff = nextPrayerMillis - System.currentTimeMillis()
        if (diff <= 0L) {
            refreshPrayerTimes()
            return
        }
        val totalSec = diff / 1000L
        val h = totalSec / 3600L
        val m = (totalSec % 3600L) / 60L
        val s = totalSec % 60L
        binding.tvCountdown.text = String.format(Locale.US, "%02d:%02d:%02d", h, m, s)
    }

    private fun showCityPickerDialog() {
        val ctx = requireContext()
        val isArabic = isArabicUi()
        val allCities = CitiesData.cities
        var filtered: List<CityInfo> = allCities

        val layout = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            val pad = (16 * resources.displayMetrics.density).toInt()
            setPadding(pad, pad, pad, 0)
        }

        val searchBox = EditText(ctx).apply {
            hint = getString(R.string.search_city_hint)
            setSingleLine(true)
        }

        val listView = ListView(ctx)
        val adapter = ArrayAdapter(
            ctx,
            android.R.layout.simple_list_item_1,
            filtered.map { if (isArabic) it.nameAr else it.nameEn }.toMutableList()
        )
        listView.adapter = adapter

        layout.addView(searchBox)
        layout.addView(
            listView,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                (360 * resources.displayMetrics.density).toInt()
            )
        )

        val dialog = AlertDialog.Builder(ctx)
            .setTitle(R.string.select_city_title)
            .setView(layout)
            .setNegativeButton(R.string.quran_cancel, null)
            .create()

        searchBox.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                val q = s?.toString()?.trim()?.lowercase(Locale.ROOT).orEmpty()
                filtered = if (q.isEmpty()) {
                    allCities
                } else {
                    allCities.filter {
                        it.nameAr.lowercase(Locale.ROOT).contains(q) ||
                            it.nameEn.lowercase(Locale.ROOT).contains(q)
                    }
                }
                adapter.clear()
                adapter.addAll(filtered.map { if (isArabic) it.nameAr else it.nameEn })
                adapter.notifyDataSetChanged()
            }
            override fun afterTextChanged(s: Editable?) = Unit
        })

        listView.setOnItemClickListener { _, _, position, _ ->
            val city = filtered.getOrNull(position) ?: return@setOnItemClickListener
            prefs.selectCity(city)
            refreshPrayerTimes()
            (activity as? MainActivity)?.onLocationUpdated()
            PrayerAlarmScheduler.scheduleTodayAndTomorrow(ctx)
            dialog.dismiss()
        }

        dialog.show()
    }

    private fun requestGpsLocation(silent: Boolean) {
        pendingSilentGps = silent
        if (hasLocationPermission()) {
            fetchGpsLocation(silent)
        } else {
            locationPermLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    @SuppressLint("MissingPermission")
    private fun fetchGpsLocation(silent: Boolean) {
        val ctx = context ?: return
        if (!silent) {
            Toast.makeText(ctx, R.string.gps_updating, Toast.LENGTH_SHORT).show()
        }
        val lm = ctx.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
        if (lm == null) {
            if (!silent) Toast.makeText(ctx, R.string.gps_failed, Toast.LENGTH_LONG).show()
            return
        }

        val providers = listOf(
            LocationManager.GPS_PROVIDER,
            LocationManager.NETWORK_PROVIDER,
            LocationManager.PASSIVE_PROVIDER
        )
        var best: Location? = null
        for (p in providers) {
            try {
                val loc = lm.getLastKnownLocation(p)
                if (loc != null && (best == null || loc.time > best.time)) {
                    best = loc
                }
            } catch (_: Exception) {
            }
        }

        // Apply cached fix immediately if fresh (< 30 min); if stale, apply as placeholder & request a live fix
        val isFresh = best != null && (System.currentTimeMillis() - best.time) < 30 * 60 * 1000L
        if (best != null) {
            applyGpsLocation(best, silent = silent || !isFresh)
            if (isFresh) return
        }

        val activeProvider = when {
            lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER) -> LocationManager.NETWORK_PROVIDER
            lm.isProviderEnabled(LocationManager.GPS_PROVIDER) -> LocationManager.GPS_PROVIDER
            else -> null
        }

        if (activeProvider == null) {
            if (!silent && best == null) Toast.makeText(ctx, R.string.gps_failed, Toast.LENGTH_LONG).show()
            return
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            try {
                lm.getCurrentLocation(
                    activeProvider,
                    CancellationSignal(),
                    ContextCompat.getMainExecutor(ctx)
                ) { loc ->
                    if (!isAdded) return@getCurrentLocation
                    if (loc != null) {
                        applyGpsLocation(loc, silent)
                    } else if (!silent && best == null) {
                        Toast.makeText(ctx, R.string.gps_failed, Toast.LENGTH_LONG).show()
                    }
                }
            } catch (_: Exception) {
                if (!silent && best == null) Toast.makeText(ctx, R.string.gps_failed, Toast.LENGTH_LONG).show()
            }
        } else {
            try {
                @Suppress("DEPRECATION")
                lm.requestSingleUpdate(activeProvider, object : LocationListener {
                    override fun onLocationChanged(location: Location) {
                        if (isAdded) applyGpsLocation(location, silent)
                    }
                }, Looper.getMainLooper())
            } catch (_: Exception) {
                if (!silent && best == null) Toast.makeText(ctx, R.string.gps_failed, Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun applyGpsLocation(location: Location, silent: Boolean) {
        val ctx = context ?: return
        if (!isAdded || _binding == null || view == null) return
        val lat = location.latitude
        val lon = location.longitude
        val tzId = TimeZone.getDefault().id

        viewLifecycleOwner.lifecycleScope.launch {
            val (labelAr, labelEn, countryCode) = withContext(Dispatchers.IO) {
                resolveCityNames(ctx, lat, lon)
            }
            if (!isAdded || _binding == null) return@launch
            prefs.cityId = "gps"
            prefs.latitude = lat
            prefs.longitude = lon
            prefs.timezoneId = tzId
            prefs.customCityNameAr = labelAr
            prefs.customCityNameEn = labelEn

            if (!prefs.hasManuallySetCalcMethod && !countryCode.isNullOrBlank()) {
                val suggested = suggestMethodForCountry(countryCode)
                if (suggested != null) {
                    prefs.calcMethodIndex = suggested.ordinal
                }
            }

            refreshPrayerTimes()
            (activity as? MainActivity)?.onLocationUpdated()
            PrayerAlarmScheduler.scheduleTodayAndTomorrow(ctx)
            if (!silent) {
                Toast.makeText(ctx, R.string.gps_updated, Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun suggestMethodForCountry(countryCode: String): CalculationMethod? =
        when (countryCode.uppercase(Locale.US)) {
            "SA", "YE", "BH", "OM", "KW" -> CalculationMethod.UMM_AL_QURA
            "AE" -> CalculationMethod.DUBAI
            "QA" -> CalculationMethod.QATAR
            "EG", "SD", "LY", "SY", "LB", "JO", "PS", "IQ" -> CalculationMethod.EGYPT
            "PK", "IN", "BD", "AF" -> CalculationMethod.KARACHI
            "US", "CA" -> CalculationMethod.ISNA
            else -> CalculationMethod.MWL
        }

    @Suppress("DEPRECATION")
    private fun resolveCityNames(ctx: Context, lat: Double, lon: Double): Triple<String, String, String?> {
        val fallbackCoords = String.format(Locale.US, "%.2f°, %.2f°", lat, lon)
        return try {
            val geoAr = Geocoder(ctx, Locale("ar"))
            val geoEn = Geocoder(ctx, Locale.ENGLISH)
            val addrAr = geoAr.getFromLocation(lat, lon, 1)?.firstOrNull()
            val addrEn = geoEn.getFromLocation(lat, lon, 1)?.firstOrNull()

            val cityAr = listOfNotNull(addrAr?.locality ?: addrAr?.adminArea, addrAr?.countryName)
                .joinToString("، ")
                .ifBlank { "موقعي الحالي ($fallbackCoords)" }
            val cityEn = listOfNotNull(addrEn?.locality ?: addrEn?.adminArea, addrEn?.countryName)
                .joinToString(", ")
                .ifBlank { "Current Location ($fallbackCoords)" }
            Triple(cityAr, cityEn, addrEn?.countryCode ?: addrAr?.countryCode)
        } catch (_: Exception) {
            Triple("موقعي الحالي ($fallbackCoords)", "Current Location ($fallbackCoords)", null)
        }
    }
}
