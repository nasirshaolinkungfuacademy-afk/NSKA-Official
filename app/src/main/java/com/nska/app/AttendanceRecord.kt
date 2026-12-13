package com.nska.app.model

import com.google.firebase.Timestamp

data class AttendanceRecord(
    val id: String = "",
    val studentId: String = "",
    val studentCode: String = "",
    val studentName: String = "",
    val branchName: String = "",
    val date: String = "",
    val status: String = "P",
    val note: String = "",
    val timestamp: Timestamp? = null
)
