package com.faroque.emicalculator.data

object EmiState {
    var amount: Double = 500000.0
    var rate: Double = 8.5
    var tenure: Int = 24
    var tenureType: String = "months"

    var emi: Double = 0.0
    var totalInterest: Double = 0.0
    var totalPayment: Double = 0.0
    var totalMonths: Int = 0

    var schedule: List<ScheduleEntry> = emptyList()
    var isCalculated: Boolean = false
}

data class ScheduleEntry(
    val month: Int,
    val principal: Double,
    val interest: Double,
    val balance: Double
)