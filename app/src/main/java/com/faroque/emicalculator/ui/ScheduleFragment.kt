package com.faroque.emicalculator.ui

import android.animation.AnimatorSet
import android.animation.ObjectAnimator
import android.content.Intent
import android.graphics.Typeface
import android.os.Bundle
import android.view.*
import android.view.animation.DecelerateInterpolator
import android.view.animation.OvershootInterpolator
import android.widget.*
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.fragment.app.Fragment
import com.faroque.emicalculator.R
import com.faroque.emicalculator.data.EmiState
import com.faroque.emicalculator.utils.AppLogger
import com.faroque.emicalculator.utils.FormatUtils
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStreamWriter

// 1. We implement UpdatableFragment so MainActivity can "talk" to this fragment
class ScheduleFragment : Fragment(), UpdatableFragment {

    private var currentPage = 1
    private val perPage = 12
    private var lastPage = 1  // track direction for slide animation

    private lateinit var tableContainer: LinearLayout
    private lateinit var tvPageInfo: TextView
    private lateinit var btnPrev: Button
    private lateinit var btnNext: Button
    private lateinit var pageNumberContainer: LinearLayout
    private lateinit var emptyState: View
    private lateinit var content: View
    private lateinit var etFrom: EditText
    private lateinit var etTo: EditText
    private lateinit var partialRow: View
    private lateinit var scrollableBody: ScrollView

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View =
        inflater.inflate(R.layout.fragment_schedule, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        emptyState          = view.findViewById(R.id.scheduleEmpty)
        content             = view.findViewById(R.id.scheduleContent)
        tableContainer      = view.findViewById(R.id.tableContainer)
        tvPageInfo          = view.findViewById(R.id.tvPageInfo)
        btnPrev             = view.findViewById(R.id.btnPrev)
        btnNext             = view.findViewById(R.id.btnNext)
        pageNumberContainer = view.findViewById(R.id.pageNumberContainer)
        etFrom              = view.findViewById(R.id.etFrom)
        etTo                = view.findViewById(R.id.etTo)
        partialRow          = view.findViewById(R.id.partialRow)
        scrollableBody      = view.findViewById(R.id.tableScrollView)

        btnPrev.setOnClickListener {
            if (currentPage > 1) {
                lastPage = currentPage
                currentPage--
                renderTableAnimated(goingForward = false)
            }
        }
        btnNext.setOnClickListener {
            if (currentPage < totalPages()) {
                lastPage = currentPage
                currentPage++
                renderTableAnimated(goingForward = true)
            }
        }

        view.findViewById<Button>(R.id.btnExportFull).setOnClickListener    { exportFull() }
        view.findViewById<Button>(R.id.btnExportPartial).setOnClickListener { togglePartialRow() }
        view.findViewById<Button>(R.id.btnGetCsv).setOnClickListener        { exportPartial() }

        // 2. Instead of renderPage(), we call updateDisplay() to keep behavior consistent
        updateDisplay()
    }

    // 3. This is the crucial missing piece. MainActivity calls this when you click the tab.
    override fun updateDisplay() {
        // Guard: onViewCreated initialises all lateinit vars and calls us itself.
        // If the view isn't ready yet (e.g. called during Activity.onCreate before
        // the fragment reaches STARTED state), return early — no crash.
        if (view == null || !::emptyState.isInitialized) {
            AppLogger.d("ScheduleFragment", "updateDisplay() called before view ready — skipping")
            return
        }
        currentPage = 1
        lastPage = 1
        renderPage()
    }

    override fun onResume() {
        super.onResume()
        // Ensure UI stays fresh if user leaves and returns to the app
        updateDisplay()
    }

    private fun totalPages(): Int =
        Math.ceil(EmiState.schedule.size.toDouble() / perPage).toInt().coerceAtLeast(1)

    private fun renderPage() {
        if (!EmiState.isCalculated || EmiState.schedule.isEmpty()) {
            emptyState.visibility = View.VISIBLE
            content.visibility    = View.GONE
            return
        }
        emptyState.visibility = View.GONE
        content.visibility    = View.VISIBLE
        renderTable()
    }

    // ── Non-animated render (initial load / onResume) ─────────────────────────
    private fun renderTable() {
        populateRows()
        updatePaginationState()
        buildPageChips()
    }

    // ── Animated page transition ───────────────────────────────────────────────
    private fun renderTableAnimated(goingForward: Boolean) {
        val slideOut = if (goingForward) -tableContainer.width.toFloat() else tableContainer.width.toFloat()
        val slideIn  = if (goingForward)  tableContainer.width.toFloat() else -tableContainer.width.toFloat()

        // Slide current content out
        val exitAnim = ObjectAnimator.ofFloat(tableContainer, "translationX", 0f, slideOut / 3f).apply {
            duration = 160
            interpolator = DecelerateInterpolator()
        }
        val fadeOut = ObjectAnimator.ofFloat(tableContainer, "alpha", 1f, 0f).apply {
            duration = 160
        }
        val outSet = AnimatorSet().apply {
            playTogether(exitAnim, fadeOut)
        }

        outSet.start()
        outSet.addListener(object : android.animation.AnimatorListenerAdapter() {
            override fun onAnimationEnd(animation: android.animation.Animator) {
                populateRows()
                updatePaginationState()
                buildPageChips()

                // Reset position for slide-in
                tableContainer.translationX = slideIn / 3f
                tableContainer.alpha = 0f

                val enterAnim = ObjectAnimator.ofFloat(tableContainer, "translationX", slideIn / 3f, 0f).apply {
                    duration = 220
                    interpolator = DecelerateInterpolator(1.8f)
                }
                val fadeIn = ObjectAnimator.ofFloat(tableContainer, "alpha", 0f, 1f).apply {
                    duration = 220
                }
                AnimatorSet().apply {
                    playTogether(enterAnim, fadeIn)
                    start()
                }

                // Scroll table back to top smoothly
                scrollableBody.post { scrollableBody.smoothScrollTo(0, 0) }
            }
        })
    }

    // ── Populate row views ────────────────────────────────────────────────────
    private fun populateRows() {
        tableContainer.removeAllViews()
        val schedule = EmiState.schedule
        val start = (currentPage - 1) * perPage
        val end   = minOf(start + perPage, schedule.size)

        schedule.subList(start, end).forEachIndexed { index, entry ->
            val row = layoutInflater.inflate(R.layout.item_schedule_row, tableContainer, false)
            row.findViewById<TextView>(R.id.colMonth).text     = entry.month.toString()
            row.findViewById<TextView>(R.id.colPrincipal).text = FormatUtils.formatCurrency(entry.principal)
            row.findViewById<TextView>(R.id.colInterest).text  = FormatUtils.formatCurrency(entry.interest)
            row.findViewById<TextView>(R.id.colBalance).text   = FormatUtils.formatCurrency(entry.balance)
            tableContainer.addView(row)
        }
    }

    // ── Pagination state (labels + enabled state) ─────────────────────────────
    private fun updatePaginationState() {
        val schedule = EmiState.schedule
        val start = (currentPage - 1) * perPage
        val end   = minOf(start + perPage, schedule.size)

        tvPageInfo.text = "${start + 1}–$end of ${schedule.size}"
        btnPrev.isEnabled = currentPage > 1
        btnNext.isEnabled = end < schedule.size

        // Animate arrow opacity to reinforce enabled/disabled visually
        btnPrev.animate().alpha(if (btnPrev.isEnabled) 1f else 0.35f).setDuration(200).start()
        btnNext.animate().alpha(if (btnNext.isEnabled) 1f else 0.35f).setDuration(200).start()
    }

    // ── Page number chips ─────────────────────────────────────────────────────
    private fun buildPageChips() {
        pageNumberContainer.removeAllViews()
        val total = totalPages()
        if (total <= 1) return

        val ctx = requireContext()
        val pages = visiblePages(currentPage, total)
        val chipHeight = resources.getDimensionPixelSize(R.dimen.page_chip_height)

        var prevPage = 0
        pages.forEachIndexed { idx, page ->
            if (prevPage > 0 && page - prevPage > 1) {
                val dots = TextView(ctx).apply {
                    text = "·"
                    textSize = 16f
                    setPadding(4, 0, 4, 0)
                    setTextColor(ContextCompat.getColor(ctx, R.color.text_mid))
                    gravity = android.view.Gravity.CENTER
                }
                pageNumberContainer.addView(dots)
            }

            val isActive = page == currentPage
            val chip = Button(ctx).apply {
                text = page.toString()
                textSize = 12f
                minWidth = 0
                minimumWidth = 0
                setPadding(12, 0, 12, 0)
                height = chipHeight
                stateListAnimator = null
                setTypeface(null, if (isActive) Typeface.BOLD else Typeface.NORMAL)
                background = ContextCompat.getDrawable(
                    ctx,
                    if (isActive) R.drawable.bg_page_btn_active else R.drawable.bg_page_btn
                )
                setTextColor(
                    ContextCompat.getColor(ctx, if (isActive) R.color.white else R.color.navy)
                )
                val lp = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { setMargins(3, 0, 3, 0) }
                layoutParams = lp

                // Animate chip entrance with a small scale bounce
                scaleX = 0.7f; scaleY = 0.7f; alpha = 0f
                animate()
                    .scaleX(1f).scaleY(1f).alpha(1f)
                    .setDuration(220)
                    .setStartDelay((idx * 30).toLong())
                    .setInterpolator(OvershootInterpolator(1.5f))
                    .start()

                setOnClickListener {
                    if (page == currentPage) return@setOnClickListener
                    val forward = page > currentPage
                    lastPage = currentPage
                    currentPage = page
                    renderTableAnimated(goingForward = forward)
                }
            }
            pageNumberContainer.addView(chip)
            prevPage = page
        }
    }

    private fun visiblePages(current: Int, total: Int): List<Int> {
        val set = sortedSetOf(1, total, current)
        if (current > 1) set.add(current - 1)
        if (current < total) set.add(current + 1)
        return set.toList()
    }

    // ── Export helpers ────────────────────────────────────────────────────────
    private fun togglePartialRow() {
        val show = partialRow.visibility != View.VISIBLE
        if (show) {
            partialRow.visibility = View.VISIBLE
            partialRow.alpha = 0f
            partialRow.translationY = -12f
            partialRow.animate().alpha(1f).translationY(0f).setDuration(220)
                .setInterpolator(DecelerateInterpolator()).start()
        } else {
            partialRow.animate().alpha(0f).translationY(-12f).setDuration(180)
                .setInterpolator(DecelerateInterpolator())
                .withEndAction { partialRow.visibility = View.GONE }
                .start()
        }
    }

    private fun exportFull() {
        val schedule = EmiState.schedule
        if (schedule.isEmpty()) { showToast("No data to export"); return }
        val sb = StringBuilder("Month,Principal,Interest,Balance\n")
        schedule.forEach { r ->
            sb.appendLine("${r.month},${String.format("%.2f", r.principal)},${String.format("%.2f", r.interest)},${String.format("%.2f", r.balance)}")
        }
        saveAndShare(sb.toString(), "full_schedule.csv")
    }

    private fun exportPartial() {
        val from     = etFrom.text.toString().toIntOrNull()
        val to       = etTo.text.toString().toIntOrNull()
        val schedule = EmiState.schedule
        if (from == null || to == null || from > to || from < 1 || to > schedule.size) {
            showToast("Invalid range (1–${schedule.size})"); return
        }
        val sb = StringBuilder("Month,Principal,Interest,Balance\n")
        schedule.subList(from - 1, to).forEach { r ->
            sb.appendLine("${r.month},${String.format("%.2f", r.principal)},${String.format("%.2f", r.interest)},${String.format("%.2f", r.balance)}")
        }
        saveAndShare(sb.toString(), "schedule_${from}_to_${to}.csv")
    }

    private fun saveAndShare(content: String, fileName: String) {
        try {
            val file = File(requireContext().cacheDir, fileName)
            FileOutputStream(file).use { fos ->
                OutputStreamWriter(fos).use { it.write(content) }
            }
            val uri = FileProvider.getUriForFile(
                requireContext(), "${requireContext().packageName}.provider", file
            )
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/csv"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            startActivity(Intent.createChooser(intent, "Export CSV via"))
            showToast("Exporting $fileName")
        } catch (e: Exception) {
            showToast("Export failed: ${e.message}")
        }
    }

    private fun showToast(msg: String) =
        Toast.makeText(requireContext(), msg, Toast.LENGTH_SHORT).show()
}