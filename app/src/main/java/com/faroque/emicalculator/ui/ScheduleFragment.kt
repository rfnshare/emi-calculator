package com.faroque.emicalculator.ui

import android.content.Intent
import android.graphics.Typeface
import android.os.Bundle
import android.view.*
import android.widget.*
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.fragment.app.Fragment
import com.faroque.emicalculator.R
import com.faroque.emicalculator.data.EmiState
import com.faroque.emicalculator.utils.FormatUtils
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStreamWriter

class ScheduleFragment : Fragment() {

    private var currentPage = 1
    private val perPage = 12

    private lateinit var tableContainer: LinearLayout
    private lateinit var tvPageInfo: TextView
    private lateinit var btnPrev: Button
    private lateinit var btnNext: Button
    private lateinit var pageNumberContainer: LinearLayout  // Issue 6
    private lateinit var emptyState: View
    private lateinit var content: View
    private lateinit var etFrom: EditText
    private lateinit var etTo: EditText
    private lateinit var partialRow: View

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View =
        inflater.inflate(R.layout.fragment_schedule, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        emptyState           = view.findViewById(R.id.scheduleEmpty)
        content              = view.findViewById(R.id.scheduleContent)
        tableContainer       = view.findViewById(R.id.tableContainer)
        tvPageInfo           = view.findViewById(R.id.tvPageInfo)
        btnPrev              = view.findViewById(R.id.btnPrev)
        btnNext              = view.findViewById(R.id.btnNext)
        pageNumberContainer  = view.findViewById(R.id.pageNumberContainer)  // Issue 6
        etFrom               = view.findViewById(R.id.etFrom)
        etTo                 = view.findViewById(R.id.etTo)
        partialRow           = view.findViewById(R.id.partialRow)

        btnPrev.setOnClickListener {
            if (currentPage > 1) { currentPage--; renderTable() }
        }
        btnNext.setOnClickListener {
            val totalPages = totalPages()
            if (currentPage < totalPages) { currentPage++; renderTable() }
        }

        view.findViewById<Button>(R.id.btnExportFull).setOnClickListener    { exportFull() }
        view.findViewById<Button>(R.id.btnExportPartial).setOnClickListener { togglePartialRow() }
        view.findViewById<Button>(R.id.btnGetCsv).setOnClickListener        { exportPartial() }

        renderPage()
    }

    override fun onResume() {
        super.onResume()
        currentPage = 1
        renderPage()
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

    private fun renderTable() {
        tableContainer.removeAllViews()
        val schedule = EmiState.schedule
        val start = (currentPage - 1) * perPage
        val end   = minOf(start + perPage, schedule.size)

        // Render rows (header is now pinned in XML, not inflated here)
        schedule.subList(start, end).forEach { entry ->
            val row = layoutInflater.inflate(R.layout.item_schedule_row, tableContainer, false)
            row.findViewById<TextView>(R.id.colMonth).text     = entry.month.toString()
            row.findViewById<TextView>(R.id.colPrincipal).text = FormatUtils.formatCurrency(entry.principal)
            row.findViewById<TextView>(R.id.colInterest).text  = FormatUtils.formatCurrency(entry.interest)
            row.findViewById<TextView>(R.id.colBalance).text   = FormatUtils.formatCurrency(entry.balance)
            tableContainer.addView(row)
        }

        // Page info text
        tvPageInfo.text = "${start + 1}–$end of ${schedule.size}"

        // Prev / Next enabled state
        btnPrev.isEnabled = currentPage > 1
        btnNext.isEnabled = end < schedule.size

        // Issue 6: build page number chips so user can jump directly to any page
        buildPageChips()
    }

    /**
     * Issue 6: renders numbered page chips between ‹ and › buttons.
     * Shows at most 5 chips (first, last, current, and neighbours) with … separators.
     */
    private fun buildPageChips() {
        pageNumberContainer.removeAllViews()
        val total = totalPages()
        if (total <= 1) return

        val ctx = requireContext()
        val pages = visiblePages(currentPage, total)

        var prevPage = 0
        for (page in pages) {
            if (prevPage > 0 && page - prevPage > 1) {
                // Add ellipsis separator
                val dots = TextView(ctx).apply {
                    text = "…"
                    textSize = 13f
                    setPadding(6, 0, 6, 0)
                    setTextColor(ContextCompat.getColor(ctx, R.color.text_mid))
                }
                pageNumberContainer.addView(dots)
            }

            val chip = Button(ctx).apply {
                text = page.toString()
                textSize = 12f
                minWidth = 0
                minimumWidth = 0
                setPadding(14, 0, 14, 0)
                height = resources.getDimensionPixelSize(R.dimen.page_chip_height)
                stateListAnimator = null
                setTypeface(null, if (page == currentPage) Typeface.BOLD else Typeface.NORMAL)
                background = ContextCompat.getDrawable(
                    ctx,
                    if (page == currentPage) R.drawable.bg_page_btn_active
                    else R.drawable.bg_page_btn
                )
                setTextColor(
                    ContextCompat.getColor(
                        ctx,
                        if (page == currentPage) R.color.white else R.color.navy
                    )
                )
                val lp = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { setMargins(3, 0, 3, 0) }
                layoutParams = lp
                setOnClickListener {
                    currentPage = page
                    renderTable()
                }
            }
            pageNumberContainer.addView(chip)
            prevPage = page
        }
    }

    /** Returns the page numbers to display: first, last, current ± 1, with gaps collapsed */
    private fun visiblePages(current: Int, total: Int): List<Int> {
        val set = sortedSetOf(1, total, current)
        if (current > 1) set.add(current - 1)
        if (current < total) set.add(current + 1)
        return set.toList()
    }

    private fun togglePartialRow() {
        partialRow.visibility =
            if (partialRow.visibility == View.VISIBLE) View.GONE else View.VISIBLE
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
                requireContext(),
                "${requireContext().packageName}.provider",
                file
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

    private fun showToast(message: String) {
        Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show()
    }
}