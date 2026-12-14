package com.nska.app.models

data class AttendanceRecord(
    var id: String = "",
    var studentUid: String = "",
    var studentCode: String = "",          // e.g., NSKA001
    var studentName: String = "",
    var date: String = "",                 // Format: yyyy-MM-dd (e.g., 2026-12-14)
    var time: String = "",                 // Format: HH:mm
    var status: String = "Present",        // Present, Absent, or Late
    var markedBy: String = "QR / Admin",
    var timestamp: Long = System.currentTimeMillis()
)
