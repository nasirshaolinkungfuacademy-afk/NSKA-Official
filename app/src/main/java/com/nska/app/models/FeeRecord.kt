package com.nska.app.models

data class FeeRecord(
    var id: String = "",
    var studentUid: String = "",
    var studentCode: String = "",          // e.g., NSKA001
    var studentName: String = "",
    var monthLabel: String = "",           // e.g., 2026-12 or December 2026
    var amount: String = "",               // Entered by user per student/academy
    var status: String = "Unpaid",         // Paid or Unpaid
    var paidDate: String = "",             // Format: yyyy-MM-dd when paid
    var notes: String = "",
    var timestamp: Long = System.currentTimeMillis()
)
