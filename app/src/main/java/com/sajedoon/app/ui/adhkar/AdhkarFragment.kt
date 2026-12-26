package com.sajedoon.app.ui.adhkar

import android.content.Context
import android.os.Build
import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.TypedValue
import android.view.HapticFeedbackConstants
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.sajedoon.app.R
import com.sajedoon.app.data.AdhkarData
import com.sajedoon.app.data.DhikrItem
import com.sajedoon.app.data.PrefsManager
import com.sajedoon.app.databinding.FragmentAdhkarBinding
import com.sajedoon.app.ui.ThemeHelper

class AdhkarFragment : Fragment() {

    private var _binding: FragmentAdhkarBinding? = null
    private val binding get() = _binding!!
    private lateinit var prefs: PrefsManager

    private val morningList = AdhkarData.morningAdhkar()
    private val eveningList = AdhkarData.eveningAdhkar()
    private val afterPrayerList = AdhkarData.afterPrayerAdhkar()
    private var currentList: List<DhikrItem> = morningList

    private lateinit var adapter: DhikrAdapter

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentAdhkarBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        prefs = PrefsManager(requireContext())

        adapter = DhikrAdapter(
            items = morningList,
            isArabic = prefs.language == "ar",
            fontSizeSp = prefs.dhikrFontSizeSp
        ) { itemView, done ->
            itemView.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
            if (done) vibrateShort(35L)
        }
        binding.rvAdhkar.layoutManager = LinearLayoutManager(requireContext())
        binding.rvAdhkar.adapter = adapter

        binding.btnFontDecrease.setOnClickListener {
            prefs.dhikrFontSizeSp = prefs.dhikrFontSizeSp - 2
            adapter.updateFontSize(prefs.dhikrFontSizeSp)
        }

        binding.btnFontIncrease.setOnClickListener {
            prefs.dhikrFontSizeSp = prefs.dhikrFontSizeSp + 2
            adapter.updateFontSize(prefs.dhikrFontSizeSp)
        }

        binding.btnResetAllAdhkar.setOnClickListener {
            if (binding.tasbihContainer.visibility == View.VISIBLE) {
                prefs.tasbihCount = 0
                updateTasbihUi()
            } else {
                currentList.forEach { it.currentCount = 0 }
                adapter.notifyDataSetChanged()
            }
        }

        binding.chipGroupAdhkar.setOnCheckedStateChangeListener { _, checkedIds ->
            val id = checkedIds.firstOrNull() ?: return@setOnCheckedStateChangeListener
            when (id) {
                R.id.chipMorning -> showAdhkarList(morningList)
                R.id.chipEvening -> showAdhkarList(eveningList)
                R.id.chipAfterPrayer -> showAdhkarList(afterPrayerList)
                R.id.chipTasbih -> showTasbih()
            }
        }

        setupTasbih()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private fun showAdhkarList(list: List<DhikrItem>) {
        currentList = list
        binding.tasbihContainer.visibility = View.GONE
        binding.rvAdhkar.visibility = View.VISIBLE
        adapter.submitList(list)
    }

    private fun showTasbih() {
        binding.rvAdhkar.visibility = View.GONE
        binding.tasbihContainer.visibility = View.VISIBLE
        updateTasbihUi()
    }

    private fun setupTasbih() {
        updateTasbihUi()

        binding.btnTasbihTap.setOnClickListener {
            val phrases = AdhkarData.tasbihPhrases
            val idx = prefs.tasbihPhraseIndex.coerceIn(0, phrases.lastIndex)
            val target = phrases[idx].target

            val newCount = prefs.tasbihCount + 1
            prefs.tasbihCount = newCount
            prefs.tasbihTotal = prefs.tasbihTotal + 1

            if (newCount == target) {
                vibrateShort(60L)
            } else {
                it.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
            }
            updateTasbihUi()
        }

        binding.btnNextPhrase.setOnClickListener {
            val phrases = AdhkarData.tasbihPhrases
            prefs.tasbihPhraseIndex = (prefs.tasbihPhraseIndex + 1) % phrases.size
            prefs.tasbihCount = 0
            updateTasbihUi()
        }

        binding.btnTasbihReset.setOnClickListener {
            prefs.tasbihCount = 0
            updateTasbihUi()
        }

        binding.btnTasbihReset.setOnLongClickListener {
            prefs.tasbihCount = 0
            prefs.tasbihTotal = 0
            updateTasbihUi()
            true
        }
    }

    private fun updateTasbihUi() {
        if (_binding == null) return
        val phrases = AdhkarData.tasbihPhrases
        val idx = prefs.tasbihPhraseIndex.coerceIn(0, phrases.lastIndex)
        val phrase = phrases[idx]

        binding.tvTasbihPhrase.text = phrase.arabic
        binding.tvTasbihPhraseEn.text = phrase.english
        binding.tvTasbihCount.text = prefs.tasbihCount.toString()
        binding.tvTasbihTarget.text = getString(R.string.tasbih_target, phrase.target)
        binding.tvTasbihTotal.text = getString(R.string.tasbih_total, prefs.tasbihTotal)
    }

    @Suppress("DEPRECATION")
    private fun vibrateShort(ms: Long) {
        val ctx = context ?: return
        try {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = ctx.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                vm?.defaultVibrator
            } else {
                ctx.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            } ?: return

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createOneShot(ms, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                vibrator.vibrate(ms)
            }
        } catch (_: Exception) {
        }
    }

    private class DhikrAdapter(
        private var items: List<DhikrItem>,
        private val isArabic: Boolean,
        private var fontSizeSp: Int,
        private val onTap: (View, Boolean) -> Unit
    ) : RecyclerView.Adapter<DhikrAdapter.VH>() {

        fun submitList(newItems: List<DhikrItem>) {
            items = newItems
            notifyDataSetChanged()
        }

        fun updateFontSize(sp: Int) {
            fontSizeSp = sp
            notifyDataSetChanged()
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
            val v = LayoutInflater.from(parent.context)
                .inflate(R.layout.item_dhikr_card, parent, false)
            return VH(v)
        }

        override fun getItemCount(): Int = items.size

        override fun onBindViewHolder(holder: VH, position: Int) {
            val item = items[position]
            val ctx = holder.itemView.context

            holder.tvArabic.text = item.arabic
            holder.tvArabic.setTextSize(TypedValue.COMPLEX_UNIT_SP, fontSizeSp.toFloat())
            holder.tvEnglish.text = item.english
            holder.tvEnglish.visibility = if (isArabic) View.GONE else View.VISIBLE

            val completed = item.currentCount >= item.targetCount
            if (completed) {
                holder.tvCounter.text = ctx.getString(R.string.adhkar_done)
                holder.tvCounter.setTextColor(ContextCompat.getColor(ctx, R.color.qibla_aligned))
                holder.card.alpha = 0.72f
            } else {
                holder.tvCounter.text = "${item.currentCount} / ${item.targetCount}"
                holder.tvCounter.setTextColor(ThemeHelper.resolveAttrColor(ctx, R.attr.sajedoonAccentSoft))
                holder.card.alpha = 1.0f
            }

            holder.tvNote.text = ctx.getString(R.string.tasbih_tap)

            holder.card.setOnClickListener { v ->
                if (item.currentCount < item.targetCount) {
                    item.currentCount++
                    val nowDone = item.currentCount >= item.targetCount
                    onTap(v, nowDone)
                    notifyItemChanged(holder.bindingAdapterPosition)
                }
            }

            holder.card.setOnLongClickListener {
                item.currentCount = 0
                notifyItemChanged(holder.bindingAdapterPosition)
                true
            }
        }

        class VH(v: View) : RecyclerView.ViewHolder(v) {
            val card: View = v.findViewById(R.id.dhikrCard)
            val tvArabic: TextView = v.findViewById(R.id.tvDhikrArabic)
            val tvEnglish: TextView = v.findViewById(R.id.tvDhikrEnglish)
            val tvCounter: TextView = v.findViewById(R.id.tvDhikrCounter)
            val tvNote: TextView = v.findViewById(R.id.tvDhikrNote)
        }
    }
}
