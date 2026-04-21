package com.faroque.emicalculator.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.fragment.app.Fragment
import com.faroque.emicalculator.R
import com.faroque.emicalculator.data.EmiState
import com.faroque.emicalculator.utils.FormatUtils

class SummaryFragment : Fragment(), UpdatableFragment {

    private var contentView: View? = null

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        contentView = inflater.inflate(R.layout.fragment_summary, container, false)
        return contentView!!
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        updateDisplay()
    }

    override fun onResume() {
        super.onResume()
        updateDisplay()
    }

    override fun updateDisplay() {
        val view = contentView ?: return
        val emptyState = view.findViewById<View>(R.id.summaryEmpty)
        val content    = view.findViewById<View>(R.id.summaryContent)

        if (!EmiState.isCalculated) {
            emptyState.visibility = View.VISIBLE
            content.visibility    = View.GONE
            return
        }

        emptyState.visibility = View.GONE
        content.visibility    = View.VISIBLE

        view.findViewById<TextView>(R.id.tvEmiAmount).text    = FormatUtils.formatEmi(EmiState.emi)
        view.findViewById<TextView>(R.id.tvPrincipal).text    = FormatUtils.formatCurrency(EmiState.amount)
        view.findViewById<TextView>(R.id.tvInterest).text     = FormatUtils.formatCurrency(EmiState.totalInterest)
        view.findViewById<TextView>(R.id.tvTotalPayment).text = FormatUtils.formatCurrency(EmiState.totalPayment)
        view.findViewById<TextView>(R.id.tvTenure).text       = "${EmiState.totalMonths} mo"
        view.findViewById<TextView>(R.id.tvExtraInterest).text = FormatUtils.formatCurrency(EmiState.totalInterest)

        val pct = (EmiState.totalInterest / EmiState.amount * 100)
        view.findViewById<TextView>(R.id.tvInterestPct).text = String.format("%.1f%% of principal", pct)

        val principalPct = (EmiState.amount / EmiState.totalPayment).toFloat()
        val barPrincipal = view.findViewById<View>(R.id.barPrincipal)
        val barInterest  = view.findViewById<View>(R.id.barInterest)

        (barPrincipal.layoutParams as LinearLayout.LayoutParams).weight = principalPct
        barPrincipal.layoutParams = barPrincipal.layoutParams

        (barInterest.layoutParams as LinearLayout.LayoutParams).weight = 1f - principalPct
        barInterest.layoutParams = barInterest.layoutParams
    }
}