package com.sajedoon.app.ui.qibla

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import com.sajedoon.app.R
import com.sajedoon.app.data.PrayerTimeCalculator
import com.sajedoon.app.data.PrefsManager
import com.sajedoon.app.databinding.FragmentQiblaBinding
import com.sajedoon.app.ui.ThemeHelper

class QiblaFragment : Fragment(), SensorEventListener {
    private var _binding: FragmentQiblaBinding? = null
    private val binding get() = _binding!!

    private lateinit var prefs: PrefsManager
    private var sensorManager: SensorManager? = null
    private var rotationSensor: Sensor? = null
    private var accelSensor: Sensor? = null
    private var magSensor: Sensor? = null

    private val gravity = FloatArray(3)
    private val geomagnetic = FloatArray(3)
    private var hasGravity = false
    private var hasMag = false
    private var smoothedAzimuth = 0f

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentQiblaBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        prefs = PrefsManager(requireContext())
        sensorManager = requireContext().getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        rotationSensor = sensorManager?.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
        accelSensor = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        magSensor = sensorManager?.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)
        refreshLocationInfo()
    }

    override fun onResume() {
        super.onResume()
        refreshLocationInfo()
        val sm = sensorManager ?: return
        if (rotationSensor != null) {
            sm.registerListener(this, rotationSensor, SensorManager.SENSOR_DELAY_UI)
        } else if (accelSensor != null && magSensor != null) {
            sm.registerListener(this, accelSensor, SensorManager.SENSOR_DELAY_UI)
            sm.registerListener(this, magSensor, SensorManager.SENSOR_DELAY_UI)
        } else {
            binding.tvQiblaStatus.text = getString(R.string.qibla_no_sensor)
        }
    }

    override fun onPause() {
        super.onPause()
        sensorManager?.unregisterListener(this)
    }

    fun refreshLocationInfo() {
        if (_binding == null || !isAdded) return
        val isAr = prefs.language == "ar"
        val bearing = PrayerTimeCalculator.qiblaBearing(prefs.latitude, prefs.longitude)
        val dist = PrayerTimeCalculator.distanceToKaabaKm(prefs.latitude, prefs.longitude)

        binding.tvQiblaCity.text = prefs.displayCityName(isAr)
        binding.qiblaCompassView.isArabicLabels = isAr
        binding.qiblaCompassView.qiblaBearingDegrees = bearing.toFloat()
        binding.tvQiblaAngle.text = getString(R.string.qibla_angle_format, bearing)
        binding.tvQiblaDistance.text = getString(R.string.qibla_distance_format, dist)
    }

    override fun onSensorChanged(event: SensorEvent) {
        var rawAzimuth: Float? = null
        when (event.sensor.type) {
            Sensor.TYPE_ROTATION_VECTOR -> {
                val rMat = FloatArray(9)
                val orientation = FloatArray(3)
                SensorManager.getRotationMatrixFromVector(rMat, event.values)
                SensorManager.getOrientation(rMat, orientation)
                rawAzimuth = ((Math.toDegrees(orientation[0].toDouble()) + 360.0) % 360.0).toFloat()
            }
            Sensor.TYPE_ACCELEROMETER -> {
                System.arraycopy(event.values, 0, gravity, 0, 3)
                hasGravity = true
            }
            Sensor.TYPE_MAGNETIC_FIELD -> {
                System.arraycopy(event.values, 0, geomagnetic, 0, 3)
                hasMag = true
            }
        }
        if (rawAzimuth == null && hasGravity && hasMag) {
            val rMat = FloatArray(9)
            val iMat = FloatArray(9)
            if (SensorManager.getRotationMatrix(rMat, iMat, gravity, geomagnetic)) {
                val orientation = FloatArray(3)
                SensorManager.getOrientation(rMat, orientation)
                rawAzimuth = ((Math.toDegrees(orientation[0].toDouble()) + 360.0) % 360.0).toFloat()
            }
        }
        rawAzimuth?.let { deg ->
            // Shortest-angle low-pass smoothing
            val delta = ((deg - smoothedAzimuth + 540f) % 360f) - 180f
            smoothedAzimuth = (smoothedAzimuth + 0.2f * delta + 360f) % 360f
            binding.qiblaCompassView.azimuthDegrees = smoothedAzimuth
            if (binding.qiblaCompassView.isFacingQibla()) {
                binding.tvQiblaStatus.text = getString(R.string.qibla_aligned)
                binding.tvQiblaStatus.setTextColor(
                    ContextCompat.getColor(requireContext(), R.color.qibla_aligned)
                )
            } else {
                binding.tvQiblaStatus.text = getString(R.string.qibla_turn_hint)
                binding.tvQiblaStatus.setTextColor(
                    ThemeHelper.resolveAttrColor(requireContext(), R.attr.sajedoonTextSecondary)
                )
            }
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
