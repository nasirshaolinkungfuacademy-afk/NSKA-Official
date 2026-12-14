package com.nska.app.model

data class BeltExamRecord(
    val id: String = "",
    val studentId: String = "",
    val studentCode: String = "",
    val studentName: String = "",
    val nextRank: String = "",
    val examLevel: String = "",
    val examFeePkr: Double = 0.0,
    val paidAmountPkr: Double = 0.0,
    val dueAmountPkr: Double = 0.0,
    val examDate: String = "",
    val examTime: String = "",
    val venue: String = "",
    val examinerName: String = "",
    val createdAt: Long = 0L
) {
    val remainingDuePkr: Double
        get() = if (dueAmountPkr > 0.0) dueAmountPkr else (examFeePkr - paidAmountPkr).coerceAtLeast(0.0)
}
