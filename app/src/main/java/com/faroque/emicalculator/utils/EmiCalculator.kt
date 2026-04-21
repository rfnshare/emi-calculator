package com.faroque.emicalculator.utils

import com.faroque.emicalculator.data.EmiState
import com.faroque.emicalculator.data.ScheduleEntry
import kotlin.math.pow

object EmiCalculator {

    private fun calculate(principal: Double, annualRate: Double, months: Int): Double {
        val r = annualRate / 12.0 / 100.0
        if (r == 0.0) return principal / months
        return (principal * r * (1 + r).pow(months)) / ((1 + r).pow(months) - 1)
    }

    fun runCalculation(principal: Double, annualRate: Double, tenure: Int, tenureType: String) {
        val months = if (tenureType == "years") tenure * 12 else tenure
        val emi = calculate(principal, annualRate, months)
        val r = annualRate / 12.0 / 100.0

        val schedule = mutableListOf<ScheduleEntry>()
        var balance = principal
        for (i in 1..months) {
            val interest = balance * r
            val princ = emi - interest
            balance -= princ
            schedule.add(ScheduleEntry(i, princ, interest, maxOf(0.0, balance)))
        }

        EmiState.amount = principal
        EmiState.rate = annualRate
        EmiState.tenure = tenure
        EmiState.tenureType = tenureType
        EmiState.emi = emi
        EmiState.totalMonths = months
        EmiState.totalInterest = (emi * months) - principal
        EmiState.totalPayment = emi * months
        EmiState.schedule = schedule
        EmiState.isCalculated = true
    }
}