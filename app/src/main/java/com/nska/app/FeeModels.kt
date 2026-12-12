package com.nska.app

import com.google.firebase.Timestamp

enum class FeeStatus(val label: String) {
    PAID("Paid"),
    PARTIAL("Partial"),
    UNPAID("Unpaid")
}

data class FeeRecord(
    val id: String = "",
    val studentId: String = "",
    val studentName: String = "",
    val billingMonth: String = "",
    val totalFee: Double = 0.0,
    val paidAmount: Double = 0.0,
    val remainingAmount: Double = 0.0,
    val status: String = FeeStatus.UNPAID.name,
    val note: String = "",
    val recordedByUid: String = "",
    val createdAt: Timestamp? = null
)

object FeeCalculator {
    fun calculate(totalFee: Double, paidAmount: Double): Pair<Double, FeeStatus> {
        val safeTotal = totalFee.coerceAtLeast(0.0)
        val safePaid = paidAmount.coerceAtLeast(0.0)
        val remaining = (safeTotal - safePaid).coerceAtLeast(0.0)

        val status = when {
            safeTotal > 0.0 && remaining <= 0.0 -> FeeStatus.PAID
            safePaid > 0.0 && remaining > 0.0 -> FeeStatus.PARTIAL
            else -> FeeStatus.UNPAID
        }

        return remaining to status
    }
}
