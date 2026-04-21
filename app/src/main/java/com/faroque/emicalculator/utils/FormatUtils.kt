package com.faroque.emicalculator.utils

import java.text.NumberFormat
import java.util.Locale
import kotlin.math.roundToLong

object FormatUtils {
    private val inFormat = NumberFormat.getNumberInstance(Locale("en", "IN"))

    // Issue 7 fix: whole-number currency (for principal, interest, balance columns)
    fun formatCurrency(amount: Double): String {
        return "৳" + inFormat.format(amount.roundToLong())
    }

    // Issue 7: EMI display with 2 decimal places (e.g. ৳15,234.67)
    fun formatEmi(amount: Double): String {
        return "৳" + String.format("%,.2f", amount)
    }
}