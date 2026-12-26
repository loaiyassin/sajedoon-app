package com.sajedoon.app.ui.quran

import androidx.appcompat.app.AlertDialog
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.pdf.PdfRenderer
import android.os.Bundle
import android.os.ParcelFileDescriptor
import android.text.Editable
import android.text.InputType
import android.text.TextWatcher
import android.util.LruCache
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ListView
import android.widget.ProgressBar
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.RecyclerView
import androidx.viewpager2.widget.ViewPager2
import com.sajedoon.app.MainActivity
import com.sajedoon.app.R
import com.sajedoon.app.data.PrefsManager
import com.sajedoon.app.data.QuranIndex
import com.sajedoon.app.data.SurahEntry
import com.sajedoon.app.databinding.FragmentQuranBinding
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

class QuranFragment : Fragment() {
    private var _binding: FragmentQuranBinding? = null
    private val binding get() = _binding!!

    private lateinit var prefs: PrefsManager
    private var pdfDescriptor: ParcelFileDescriptor? = null
    private var pdfRenderer: PdfRenderer? = null
    private val renderMutex = Mutex()
    private var totalPages = QuranIndex.TOTAL_PDF_PAGES
    private var controlsVisible = true
    private var isSliderTracking = false
    private var adapter: QuranPageAdapter? = null

    private val bitmapCache = object : LruCache<Int, Bitmap>(6) {
        override fun sizeOf(key: Int, value: Bitmap): Int = 1
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentQuranBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        prefs = PrefsManager(requireContext())
        applyNightModeChrome()
        setupControls()
        prepareAndOpenPdf()
    }

    private fun setupControls() {
        binding.btnSurahIndex.setOnClickListener { showSurahIndexDialog() }
        binding.btnGoToPage.setOnClickListener { showGoToPageDialog() }
        binding.btnBookmark.setOnClickListener {
            val current = binding.vpQuranPages.currentItem
            prefs.quranBookmarkPage = current
            updateBookmarkButton()
            Toast.makeText(
                requireContext(),
                getString(R.string.quran_bookmark_saved, current + 1),
                Toast.LENGTH_SHORT
            ).show()
        }
        binding.btnGoBookmark.setOnClickListener {
            val bm = prefs.quranBookmarkPage
            if (bm in 0 until totalPages) {
                binding.vpQuranPages.setCurrentItem(bm, false)
            }
        }
        binding.btnNightMode.setOnClickListener {
            prefs.quranNightMode = !prefs.quranNightMode
            applyNightModeChrome()
            adapter?.notifyDataSetChanged()
        }

        binding.sliderPage.addOnChangeListener { _, value, fromUser ->
            if (fromUser) {
                val target = (value.toInt() - 1).coerceIn(0, totalPages - 1)
                updatePageLabel(target)
                binding.vpQuranPages.setCurrentItem(target, false)
            }
        }
        binding.sliderPage.addOnSliderTouchListener(object :
            com.google.android.material.slider.Slider.OnSliderTouchListener {
            override fun onStartTrackingTouch(slider: com.google.android.material.slider.Slider) {
                isSliderTracking = true
            }

            override fun onStopTrackingTouch(slider: com.google.android.material.slider.Slider) {
                isSliderTracking = false
            }
        })

        updateBookmarkButton()
    }

    private fun updateBookmarkButton() {
        val bm = prefs.quranBookmarkPage
        if (bm in 0 until totalPages) {
            binding.btnGoBookmark.visibility = View.VISIBLE
            binding.btnGoBookmark.text = getString(R.string.quran_go_bookmark, bm + 1)
        } else {
            binding.btnGoBookmark.visibility = View.GONE
        }
    }

    private fun applyNightModeChrome() {
        val night = prefs.quranNightMode
        binding.quranRoot.setBackgroundColor(
            ContextCompat.getColor(
                requireContext(),
                if (night) R.color.surface_night else R.color.surface_paper
            )
        )
    }

    private fun toggleControls() {
        controlsVisible = !controlsVisible
        val vis = if (controlsVisible) View.VISIBLE else View.GONE
        binding.quranTopBar.visibility = vis
        binding.quranBottomBar.visibility = vis
        (activity as? MainActivity)?.setTopBarVisible(controlsVisible)
    }

    override fun onHiddenChanged(hidden: Boolean) {
        super.onHiddenChanged(hidden)
        if (hidden) {
            (activity as? MainActivity)?.setTopBarVisible(true)
        } else {
            (activity as? MainActivity)?.setTopBarVisible(controlsVisible)
        }
    }

    private fun prepareAndOpenPdf() {
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val pdfFile = ensurePdfExtracted()
                withContext(Dispatchers.IO) {
                    val fd = ParcelFileDescriptor.open(pdfFile, ParcelFileDescriptor.MODE_READ_ONLY)
                    val renderer = PdfRenderer(fd)
                    pdfDescriptor = fd
                    pdfRenderer = renderer
                    totalPages = renderer.pageCount
                }

                if (_binding == null) return@launch
                binding.loadingOverlay.visibility = View.GONE
                binding.sliderPage.valueTo = totalPages.toFloat().coerceAtLeast(2f)

                val pageAdapter = QuranPageAdapter()
                adapter = pageAdapter
                binding.vpQuranPages.adapter = pageAdapter
                binding.vpQuranPages.offscreenPageLimit = 1
                binding.vpQuranPages.registerOnPageChangeCallback(object :
                    ViewPager2.OnPageChangeCallback() {
                    override fun onPageSelected(position: Int) {
                        prefs.lastQuranPage = position
                        updatePageLabel(position)
                        if (!isSliderTracking) {
                            binding.sliderPage.value =
                                (position + 1).toFloat().coerceIn(1f, totalPages.toFloat())
                        }
                        prefetchAdjacent(position)
                    }
                })

                val startPage = prefs.lastQuranPage.coerceIn(0, totalPages - 1)
                binding.vpQuranPages.setCurrentItem(startPage, false)
                updatePageLabel(startPage)
                binding.sliderPage.value = (startPage + 1).toFloat()
                updateBookmarkButton()
            } catch (e: Exception) {
                if (_binding != null) {
                    binding.tvLoadingStatus.text = "${getString(R.string.quran_error)}: ${e.message}"
                    binding.progressQuranExtract.visibility = View.GONE
                }
            }
        }
    }

    private suspend fun ensurePdfExtracted(): File = withContext(Dispatchers.IO) {
        val ctx = requireContext()
        val destFile = File(ctx.filesDir, "big-quran.pdf")
        val assetFd = ctx.assets.openFd("big-quran.pdf")
        val expectedLength = assetFd.length
        assetFd.close()

        if (destFile.exists() && destFile.length() == expectedLength) {
            return@withContext destFile
        }

        val tmpFile = File(ctx.filesDir, "big-quran.pdf.tmp")
        ctx.assets.open("big-quran.pdf").use { input ->
            FileOutputStream(tmpFile).use { output ->
                val buffer = ByteArray(64 * 1024)
                var copied = 0L
                var lastPct = -1
                while (true) {
                    val read = input.read(buffer)
                    if (read <= 0) break
                    output.write(buffer, 0, read)
                    copied += read
                    val pct = ((copied * 100L) / expectedLength).toInt().coerceIn(0, 100)
                    if (pct != lastPct) {
                        lastPct = pct
                        withContext(Dispatchers.Main) {
                            _binding?.progressQuranExtract?.progress = pct
                        }
                    }
                }
            }
        }
        if (destFile.exists()) destFile.delete()
        tmpFile.renameTo(destFile)
        destFile
    }

    private fun updatePageLabel(pageIndex: Int) {
        val isAr = prefs.language == "ar"
        val surah = QuranIndex.surahForPage(pageIndex)
        val surahText = if (surah != null) {
            if (isAr) "سورة ${surah.nameAr} • " else "Surah ${surah.nameEn} • "
        } else ""
        binding.tvQuranPageInfo.text =
            surahText + getString(R.string.quran_page_format, pageIndex + 1, totalPages)
    }

    private suspend fun renderPageBitmap(pageIndex: Int): Bitmap? {
        bitmapCache.get(pageIndex)?.let { return it }
        val renderer = pdfRenderer ?: return null
        return withContext(Dispatchers.IO) {
            renderMutex.withLock {
                bitmapCache.get(pageIndex)?.let { return@withLock it }
                if (pageIndex < 0 || pageIndex >= renderer.pageCount) return@withLock null
                val metrics = resources.displayMetrics
                val targetWidth = (metrics.widthPixels * 1.4f).toInt().coerceIn(900, 1800)
                val page = renderer.openPage(pageIndex)
                val ratio = page.height.toFloat() / page.width.toFloat().coerceAtLeast(1f)
                val targetHeight = (targetWidth * ratio).toInt().coerceAtLeast(1)
                val bmp = Bitmap.createBitmap(targetWidth, targetHeight, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(bmp)
                canvas.drawColor(Color.WHITE)
                page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                page.close()
                bitmapCache.put(pageIndex, bmp)
                bmp
            }
        }
    }

    private fun prefetchAdjacent(current: Int) {
        viewLifecycleOwner.lifecycleScope.launch {
            if (current + 1 < totalPages) renderPageBitmap(current + 1)
            if (current - 1 >= 0) renderPageBitmap(current - 1)
        }
    }

    private fun showSurahIndexDialog() {
        val isAr = prefs.language == "ar"
        val allSurahs = QuranIndex.surahs
        val filtered = allSurahs.toMutableList()

        val container = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(36, 24, 36, 16)
        }
        val searchInput = EditText(requireContext()).apply {
            hint = getString(R.string.quran_search_surah)
        }
        val listView = ListView(requireContext())
        container.addView(searchInput)
        container.addView(listView, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, 950
        ))

        fun formatSurah(s: SurahEntry): String =
            if (isAr) "${s.number}. سورة ${s.nameAr}  —  ص ${s.pageIndex + 1}"
            else "${s.number}. ${s.nameEn} (${s.nameAr})  —  p.${s.pageIndex + 1}"

        val listAdapter = ArrayAdapter(
            requireContext(),
            android.R.layout.simple_list_item_1,
            filtered.map { formatSurah(it) }.toMutableList()
        )
        listView.adapter = listAdapter

        searchInput.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                val q = s?.toString()?.trim().orEmpty()
                filtered.clear()
                filtered.addAll(
                    if (q.isEmpty()) allSurahs
                    else allSurahs.filter {
                        it.nameAr.contains(q, ignoreCase = true) ||
                            it.nameEn.contains(q, ignoreCase = true) ||
                            it.number.toString() == q
                    }
                )
                listAdapter.clear()
                listAdapter.addAll(filtered.map { formatSurah(it) })
                listAdapter.notifyDataSetChanged()
            }
            override fun afterTextChanged(s: Editable?) {}
        })

        val dialog = AlertDialog.Builder(requireContext())
            .setTitle(R.string.quran_surah_index)
            .setView(container)
            .setNegativeButton(R.string.quran_cancel, null)
            .create()

        listView.setOnItemClickListener { _, _, position, _ ->
            val chosen = filtered[position]
            binding.vpQuranPages.setCurrentItem(chosen.pageIndex.coerceIn(0, totalPages - 1), false)
            dialog.dismiss()
        }
        dialog.show()
    }

    private fun showGoToPageDialog() {
        val input = EditText(requireContext()).apply {
            inputType = InputType.TYPE_CLASS_NUMBER
            hint = getString(R.string.quran_enter_page, totalPages)
            setPadding(48, 32, 48, 32)
        }
        AlertDialog.Builder(requireContext())
            .setTitle(R.string.quran_go_to_page)
            .setView(input)
            .setPositiveButton(R.string.quran_go) { _, _ ->
                val pageNum = input.text.toString().toIntOrNull()
                if (pageNum != null && pageNum in 1..totalPages) {
                    binding.vpQuranPages.setCurrentItem(pageNum - 1, false)
                }
            }
            .setNegativeButton(R.string.quran_cancel, null)
            .show()
    }

    private inner class QuranPageAdapter :
        RecyclerView.Adapter<QuranPageAdapter.PageViewHolder>() {

        private val nightColorFilter = ColorMatrixColorFilter(
            ColorMatrix(
                floatArrayOf(
                    -0.88f, 0f, 0f, 0f, 240f,
                    0f, -0.88f, 0f, 0f, 236f,
                    0f, 0f, -0.85f, 0f, 224f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
        )

        inner class PageViewHolder(view: View) : RecyclerView.ViewHolder(view) {
            val imageView: ZoomableImageView = view.findViewById(R.id.ivQuranPage)
            val progressBar: ProgressBar = view.findViewById(R.id.progressPageRender)
            var renderJob: Job? = null
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): PageViewHolder {
            val v = LayoutInflater.from(parent.context)
                .inflate(R.layout.item_quran_page, parent, false)
            return PageViewHolder(v)
        }

        override fun getItemCount(): Int = totalPages

        override fun onBindViewHolder(holder: PageViewHolder, position: Int) {
            holder.renderJob?.cancel()
            holder.imageView.onSingleTapListener = { toggleControls() }
            holder.imageView.colorFilter = if (prefs.quranNightMode) nightColorFilter else null

            val cached = bitmapCache.get(position)
            if (cached != null) {
                holder.progressBar.visibility = View.GONE
                holder.imageView.setImageBitmap(cached)
            } else {
                holder.imageView.setImageDrawable(null)
                holder.progressBar.visibility = View.VISIBLE
                holder.renderJob = viewLifecycleOwner.lifecycleScope.launch {
                    val bmp = renderPageBitmap(position)
                    if (bmp != null && holder.bindingAdapterPosition == position) {
                        holder.progressBar.visibility = View.GONE
                        holder.imageView.setImageBitmap(bmp)
                    }
                }
            }
        }

        override fun onViewRecycled(holder: PageViewHolder) {
            holder.renderJob?.cancel()
            super.onViewRecycled(holder)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        bitmapCache.evictAll()
        try { pdfRenderer?.close() } catch (_: Exception) {}
        try { pdfDescriptor?.close() } catch (_: Exception) {}
        pdfRenderer = null
        pdfDescriptor = null
        _binding = null
    }
}
