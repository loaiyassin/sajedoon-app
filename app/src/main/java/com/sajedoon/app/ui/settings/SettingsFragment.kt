package com.sajedoon.app.ui.settings

import android.content.Intent
import android.content.res.ColorStateList
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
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

        binding.btnCalcMethod.setOnClickListener {
            val isAr = prefs.language == "ar"
            val names = CalculationMethod.entries.map { if (isAr) it.nameAr else it.nameEn }.toTypedArray()
            AlertDialog.Builder(requireContext())
                .setTitle(R.string.calc_method_label)
                .setSingleChoiceItems(names, prefs.calcMethodIndex) { dialog, which ->
                    prefs.calcMethodIndex = which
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

        binding.switchNotifications.isChecked = prefs.notificationsEnabled
        binding.switchNotifications.setOnCheckedChangeListener { _, isChecked ->
            prefs.notificationsEnabled = isChecked
            PrayerAlarmScheduler.scheduleTodayAndTomorrow(requireContext())
        }
    }

    private fun updatePrayerSettingLabels() {
        val isAr = prefs.language == "ar"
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
