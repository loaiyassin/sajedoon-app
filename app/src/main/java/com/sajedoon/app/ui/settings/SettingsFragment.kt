package com.sajedoon.app.ui.settings

import android.content.Intent
import android.content.res.ColorStateList
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.card.MaterialCardView
import com.sajedoon.app.MainActivity
import com.sajedoon.app.R
import com.sajedoon.app.data.CalculationMethod
import com.sajedoon.app.data.PrefsManager
import com.sajedoon.app.databinding.FragmentSettingsBinding
import com.sajedoon.app.notifications.AdhanPlayerService
import com.sajedoon.app.notifications.PrayerAlarmScheduler
import com.sajedoon.app.ui.BackgroundPreviewActivity

class SettingsFragment : Fragment() {

    private var _binding: FragmentSettingsBinding? = null
    private val binding get() = _binding!!
    private lateinit var prefs: PrefsManager
    private lateinit var bgAdapter: BackgroundThumbAdapter

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentSettingsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        prefs = PrefsManager(requireContext())

        setupLanguageButtons()
        setupBackgroundPicker()
        setupPrayerSettings()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private fun setupLanguageButtons() {
        updateLanguageButtonStyles()

        binding.btnLangArabic.setOnClickListener {
            (activity as? MainActivity)?.switchLanguage("ar")
        }
        binding.btnLangEnglish.setOnClickListener {
            (activity as? MainActivity)?.switchLanguage("en")
        }
    }

    private fun updateLanguageButtonStyles() {
        val ctx = requireContext()
        val isAr = prefs.language == "ar"
        val activeBg = ColorStateList.valueOf(ContextCompat.getColor(ctx, R.color.emerald_mid))
        val inactiveBg = ColorStateList.valueOf(ContextCompat.getColor(ctx, android.R.color.transparent))

        binding.btnLangArabic.backgroundTintList = if (isAr) activeBg else inactiveBg
        binding.btnLangEnglish.backgroundTintList = if (!isAr) activeBg else inactiveBg
    }

    private fun setupBackgroundPicker() {
        bgAdapter = BackgroundThumbAdapter(
            backgrounds = PrefsManager.BACKGROUNDS,
            selectedIndex = prefs.backgroundIndex
        ) { index ->
            prefs.backgroundIndex = index
            bgAdapter.setSelected(index)
            (activity as? MainActivity)?.refreshBackground()
        }

        binding.rvBackgrounds.layoutManager =
            LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false)
        binding.rvBackgrounds.adapter = bgAdapter

        binding.btnPreviewCleanBg.setOnClickListener {
            val intent = Intent(requireContext(), BackgroundPreviewActivity::class.java).apply {
                putExtra(BackgroundPreviewActivity.EXTRA_BG_RES, prefs.currentBackgroundDrawable())
            }
            startActivity(intent)
        }
    }

    private fun setupPrayerSettings() {
        updatePrayerSettingLabels()

        binding.switchNotifications.isChecked = prefs.notificationsEnabled
        binding.switchNotifications.setOnCheckedChangeListener { _, isChecked ->
            prefs.notificationsEnabled = isChecked
            PrayerAlarmScheduler.scheduleTodayAndTomorrow(requireContext())
        }

        binding.btnAdhanMode.setOnClickListener {
            val options = arrayOf(
                getString(R.string.adhan_mode_takbir),
                getString(R.string.adhan_mode_full),
                getString(R.string.adhan_mode_tone),
                getString(R.string.adhan_mode_off)
            )
            AlertDialog.Builder(requireContext())
                .setTitle(R.string.adhan_mode_label)
                .setSingleChoiceItems(options, prefs.adhanMode) { dialog, which ->
                    prefs.adhanMode = which
                    updatePrayerSettingLabels()
                    PrayerAlarmScheduler.scheduleTodayAndTomorrow(requireContext())
                    dialog.dismiss()
                }
                .setNegativeButton(R.string.quran_cancel, null)
                .show()
        }

        binding.btnTestAdhan.setOnClickListener {
            val mode = prefs.adhanMode
            if (mode == PrefsManager.ADHAN_TAKBIR || mode == PrefsManager.ADHAN_FULL) {
                AdhanPlayerService.startPlayback(
                    requireContext(),
                    mode,
                    getString(R.string.app_name),
                    isTest = true
                )
            } else {
                AdhanPlayerService.startPlayback(
                    requireContext(),
                    PrefsManager.ADHAN_TAKBIR,
                    getString(R.string.app_name),
                    isTest = true
                )
                Toast.makeText(requireContext(), R.string.adhan_mode_takbir, Toast.LENGTH_SHORT).show()
            }
        }

        binding.btnStopAdhan.setOnClickListener {
            AdhanPlayerService.stopPlayback(requireContext())
        }

        binding.btnPreReminder.setOnClickListener {
            val values = intArrayOf(0, 10, 15)
            val labels = arrayOf(
                getString(R.string.pre_reminder_off),
                getString(R.string.pre_reminder_10),
                getString(R.string.pre_reminder_15)
            )
            val checked = values.indexOf(prefs.preReminderMinutes).coerceAtLeast(0)
            AlertDialog.Builder(requireContext())
                .setTitle(R.string.pre_reminder_label)
                .setSingleChoiceItems(labels, checked) { dialog, which ->
                    prefs.preReminderMinutes = values[which]
                    updatePrayerSettingLabels()
                    PrayerAlarmScheduler.scheduleTodayAndTomorrow(requireContext())
                    dialog.dismiss()
                }
                .setNegativeButton(R.string.quran_cancel, null)
                .show()
        }

        binding.btnCalcMethod.setOnClickListener {
            val isAr = prefs.language == "ar"
            val names = CalculationMethod.entries.map { if (isAr) it.nameAr else it.nameEn }.toTypedArray()
            AlertDialog.Builder(requireContext())
                .setTitle(R.string.calc_method_label)
                .setSingleChoiceItems(names, prefs.calcMethodIndex) { dialog, which ->
                    prefs.calcMethodIndex = which
                    prefs.hasManuallySetCalcMethod = true
                    updatePrayerSettingLabels()
                    PrayerAlarmScheduler.scheduleTodayAndTomorrow(requireContext())
                    dialog.dismiss()
                }
                .setNegativeButton(R.string.quran_cancel, null)
                .show()
        }

        binding.btnAsrMethod.setOnClickListener {
            prefs.hanafiAsr = !prefs.hanafiAsr
            updatePrayerSettingLabels()
            PrayerAlarmScheduler.scheduleTodayAndTomorrow(requireContext())
        }
    }

    private fun updatePrayerSettingLabels() {
        val isAr = prefs.language == "ar"
        val adhanLabel = when (prefs.adhanMode) {
            PrefsManager.ADHAN_TAKBIR -> getString(R.string.adhan_mode_takbir)
            PrefsManager.ADHAN_FULL -> getString(R.string.adhan_mode_full)
            PrefsManager.ADHAN_TONE -> getString(R.string.adhan_mode_tone)
            else -> getString(R.string.adhan_mode_off)
        }
        binding.btnAdhanMode.text = "${getString(R.string.adhan_mode_label)}: $adhanLabel"

        val preLabel = when (prefs.preReminderMinutes) {
            10 -> getString(R.string.pre_reminder_10)
            15 -> getString(R.string.pre_reminder_15)
            else -> getString(R.string.pre_reminder_off)
        }
        binding.btnPreReminder.text = "${getString(R.string.pre_reminder_label)}: $preLabel"

        val method = CalculationMethod.entries[prefs.calcMethodIndex]
        val methodName = if (isAr) method.nameAr else method.nameEn
        binding.btnCalcMethod.text = "${getString(R.string.calc_method_label)}: $methodName"

        val asrLabel = if (prefs.hanafiAsr) {
            getString(R.string.asr_hanafi)
        } else {
            getString(R.string.asr_standard)
        }
        binding.btnAsrMethod.text = "${getString(R.string.asr_method_label)}: $asrLabel"
    }

    private class BackgroundThumbAdapter(
        private val backgrounds: List<Int>,
        private var selectedIndex: Int,
        private val onSelect: (Int) -> Unit
    ) : RecyclerView.Adapter<BackgroundThumbAdapter.VH>() {

        fun setSelected(index: Int) {
            val prev = selectedIndex
            selectedIndex = index
            notifyItemChanged(prev)
            notifyItemChanged(index)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
            val v = LayoutInflater.from(parent.context)
                .inflate(R.layout.item_background_thumb, parent, false)
            return VH(v)
        }

        override fun getItemCount(): Int = backgrounds.size

        override fun onBindViewHolder(holder: VH, position: Int) {
            val ctx = holder.itemView.context
            holder.ivThumb.setImageResource(backgrounds[position])

            val isSelected = position == selectedIndex
            val density = ctx.resources.displayMetrics.density
            holder.card.strokeWidth = ((if (isSelected) 3 else 1) * density).toInt()
            holder.card.strokeColor = ContextCompat.getColor(
                ctx,
                if (isSelected) R.color.gold_accent else R.color.gold_border
            )
            holder.card.setOnClickListener { onSelect(position) }
        }

        class VH(v: View) : RecyclerView.ViewHolder(v) {
            val card: MaterialCardView = v.findViewById(R.id.cardBgThumb)
            val ivThumb: ImageView = v.findViewById(R.id.ivBgThumb)
        }
    }
}
