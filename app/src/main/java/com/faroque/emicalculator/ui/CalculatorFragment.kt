package com.faroque.emicalculator.ui

import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.fragment.app.Fragment
import com.faroque.emicalculator.MainActivity
import com.faroque.emicalculator.R
import com.faroque.emicalculator.data.EmiState
import com.faroque.emicalculator.utils.EmiCalculator
import com.faroque.emicalculator.utils.FormatUtils

class CalculatorFragment : Fragment() {

    private lateinit var etAmount: EditText
    private lateinit var seekAmount: SeekBar
    private lateinit var tvAmountLabel: TextView
    private lateinit var etRate: EditText
    private lateinit var seekRate: SeekBar
    private lateinit var tvRateLabel: TextView
    private lateinit var etTenure: EditText
    private lateinit var seekTenure: SeekBar
    private lateinit var tvTenureLabel: TextView
    private lateinit var btnMonths: Button
    private lateinit var btnYears: Button
    private lateinit var btnCalculate: Button
    private lateinit var scrollView: ScrollView  // Issue 4

    private var tenureType = "months"
    private var isSyncing = false

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View =
        inflater.inflate(R.layout.fragment_calculator, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        scrollView      = view.findViewById(R.id.calculatorScrollView)  // Issue 4
        etAmount        = view.findViewById(R.id.etAmount)
        seekAmount      = view.findViewById(R.id.seekAmount)
        tvAmountLabel   = view.findViewById(R.id.tvAmountLabel)
        etRate          = view.findViewById(R.id.etRate)
        seekRate        = view.findViewById(R.id.seekRate)
        tvRateLabel     = view.findViewById(R.id.tvRateLabel)
        etTenure        = view.findViewById(R.id.etTenure)
        seekTenure      = view.findViewById(R.id.seekTenure)
        tvTenureLabel   = view.findViewById(R.id.tvTenureLabel)
        btnMonths       = view.findViewById(R.id.btnMonths)
        btnYears        = view.findViewById(R.id.btnYears)
        btnCalculate    = view.findViewById(R.id.btnCalculate)

        tenureType = EmiState.tenureType
        etAmount.setText(EmiState.amount.toLong().toString())
        etRate.setText(EmiState.rate.toString())
        etTenure.setText(EmiState.tenure.toString())

        // Issue 3 fix: set toggle UI immediately on view creation so both buttons
        // always show their correct text + background without needing a click first
        updateTenureToggleUI()

        setupAmountSync()
        setupRateSync()
        setupTenureSync()

        btnMonths.setOnClickListener { setTenureType("months") }
        btnYears.setOnClickListener  { setTenureType("years") }
        btnCalculate.setOnClickListener { performCalculation() }

        // Issue 4: when tenure field gains focus, scroll down to show Calculate button
        etTenure.setOnFocusChangeListener { _, hasFocus ->
            if (hasFocus) {
                scrollView.post {
                    scrollView.smoothScrollTo(0, btnCalculate.bottom)
                }
            }
        }
    }

    private fun setTenureType(type: String) {
        tenureType = type
        updateTenureToggleUI()
        val maxVal = if (type == "years") 30 else 360
        seekTenure.max = maxVal
        val current = etTenure.text.toString().toIntOrNull() ?: 1
        if (current > maxVal) etTenure.setText(maxVal.toString())
        updateTenureLabel()
    }

    // Issue 3 fix: force-set text on BOTH buttons every time so Material Button
    // default min-width never hides or truncates the unselected button label
    private fun updateTenureToggleUI() {
        btnMonths.text = "Months"
        btnYears.text  = "Years"

        val selectedTextColor   = resources.getColor(R.color.white, null)
        val unselectedTextColor = resources.getColor(R.color.text_muted, null) // use soft gray-blue

        if (tenureType == "months") {

            btnMonths.setBackgroundResource(R.drawable.bg_toggle_selected)
            btnMonths.setTextColor(selectedTextColor)

            btnYears.setBackgroundResource(R.drawable.bg_toggle_unselected)
            btnYears.setTextColor(unselectedTextColor)

        } else {

            btnYears.setBackgroundResource(R.drawable.bg_toggle_selected)
            btnYears.setTextColor(selectedTextColor)

            btnMonths.setBackgroundResource(R.drawable.bg_toggle_unselected)
            btnMonths.setTextColor(unselectedTextColor)
        }

        btnMonths.invalidate()
        btnYears.invalidate()
    }

    private fun setupAmountSync() {
        seekAmount.max = 990
        seekAmount.progress = ((EmiState.amount - 10000) / 10000).toInt().coerceIn(0, 990)
        updateAmountLabel(EmiState.amount)

        seekAmount.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(sb: SeekBar, progress: Int, fromUser: Boolean) {
                if (!fromUser || isSyncing) return
                val value = (progress * 10000 + 10000).toLong()
                isSyncing = true
                etAmount.setText(value.toString())
                etAmount.setSelection(etAmount.text.length)
                isSyncing = false
                updateAmountLabel(value.toDouble())
            }
            override fun onStartTrackingTouch(sb: SeekBar) {}
            override fun onStopTrackingTouch(sb: SeekBar) {}
        })

        etAmount.addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(s: Editable?) {
                if (isSyncing) return
                val v = s.toString().toLongOrNull() ?: return
                val clamped = v.coerceIn(10000, 10000000)
                isSyncing = true
                seekAmount.progress = ((clamped - 10000) / 10000).toInt().coerceIn(0, 990)
                isSyncing = false
                updateAmountLabel(clamped.toDouble())
            }
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
        })
    }

    private fun updateAmountLabel(value: Double) {
        tvAmountLabel.text = FormatUtils.formatCurrency(value)
    }

    private fun setupRateSync() {
        seekRate.max = 299
        seekRate.progress = ((EmiState.rate - 0.1) / 0.1).toInt().coerceIn(0, 299)
        updateRateLabel(EmiState.rate)

        seekRate.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(sb: SeekBar, progress: Int, fromUser: Boolean) {
                if (!fromUser || isSyncing) return
                val value = progress * 0.1 + 0.1
                isSyncing = true
                etRate.setText(String.format("%.1f", value))
                etRate.setSelection(etRate.text.length)
                isSyncing = false
                updateRateLabel(value)
            }
            override fun onStartTrackingTouch(sb: SeekBar) {}
            override fun onStopTrackingTouch(sb: SeekBar) {}
        })

        etRate.addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(s: Editable?) {
                if (isSyncing) return
                val v = s.toString().toDoubleOrNull() ?: return
                val clamped = v.coerceIn(0.1, 30.0)
                isSyncing = true
                seekRate.progress = ((clamped - 0.1) / 0.1).toInt().coerceIn(0, 299)
                isSyncing = false
                updateRateLabel(clamped)
            }
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
        })
    }

    private fun updateRateLabel(value: Double) {
        tvRateLabel.text = String.format("%.1f%%", value)
    }

    private fun setupTenureSync() {
        val maxVal = if (tenureType == "years") 30 else 360
        seekTenure.max = maxVal
        seekTenure.progress = EmiState.tenure.coerceIn(1, maxVal)
        updateTenureLabel()

        seekTenure.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(sb: SeekBar, progress: Int, fromUser: Boolean) {
                if (!fromUser || isSyncing) return
                val value = maxOf(1, progress)
                isSyncing = true
                etTenure.setText(value.toString())
                etTenure.setSelection(etTenure.text.length)
                isSyncing = false
                updateTenureLabel()
            }
            override fun onStartTrackingTouch(sb: SeekBar) {}
            override fun onStopTrackingTouch(sb: SeekBar) {}
        })

        etTenure.addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(s: Editable?) {
                if (isSyncing) return
                val v = s.toString().toIntOrNull() ?: return
                val maxV = if (tenureType == "years") 30 else 360
                isSyncing = true
                seekTenure.progress = v.coerceIn(1, maxV)
                isSyncing = false
                updateTenureLabel()
            }
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
        })
    }

    private fun updateTenureLabel() {
        val v = etTenure.text.toString().toIntOrNull() ?: seekTenure.progress
        tvTenureLabel.text = "$v $tenureType"
    }

    private fun performCalculation() {

        // 🔥 Force UI to commit latest typed values
        etAmount.clearFocus()
        etRate.clearFocus()
        etTenure.clearFocus()

        // 🔥 Always read clean values
        val principal = etAmount.text.toString().replace(",", "").trim().toDoubleOrNull()
        val rate      = etRate.text.toString().trim().toDoubleOrNull()
        val tenure    = etTenure.text.toString().trim().toIntOrNull()

        if (principal == null || principal <= 0) { showToast("Enter a valid loan amount"); return }
        if (rate == null || rate <= 0)            { showToast("Enter a valid interest rate"); return }
        if (tenure == null || tenure <= 0)        { showToast("Enter a valid tenure"); return }

        // 🔥 Update state BEFORE calculation (important)
        EmiState.amount = principal
        EmiState.rate = rate
        EmiState.tenure = tenure
        EmiState.tenureType = tenureType

        EmiCalculator.runCalculation(principal, rate, tenure, tenureType)

        showToast("Calculation Complete ✓")
        activity?.let {
            (it as? MainActivity)?.switchToSummary()
        }
    }

    private fun showToast(message: String) {
        Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show()
    }
}