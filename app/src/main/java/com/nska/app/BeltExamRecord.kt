package com.nska.app.model

data class BeltExamRecord(
    val id: String = "",
    val studentName: String = "",
    val nextRank: String = "",
    val examFeePkr: Double = 0.0,
    val paidAmountPkr: Double = 0.0,
    val examDate: String = "",
    val examTime: String = "",
    val venue: String = "",
    val examinerName: String = ""
)
