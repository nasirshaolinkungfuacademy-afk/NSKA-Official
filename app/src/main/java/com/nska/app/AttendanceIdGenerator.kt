package com.nska.app

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object AttendanceIdGenerator {

    fun todayDateString(date: Date = Date()): String {
        return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(date)
    }

    fun compactDateString(date: Date = Date()): String {
        return SimpleDateFormat("yyyyMMdd", Locale.US).format(date)
    }

    /**
     * Generates a unique, deterministic attendance ID for a student on a given date.
     * Example: ATT-20261212-ALI_KHAN
     */
    fun generateAttendanceId(
        studentId: String?,
        studentName: String?,
        date: Date = Date()
    ): String {
        val datePart = compactDateString(date)
        val rawKey = studentId?.trim().orEmpty().ifBlank {
            studentName?.trim().orEmpty().ifBlank {
                "MEMBER"
            }
        }
        val sanitizedKey = rawKey
            .uppercase(Locale.US)
            .replace(Regex("[^A-Z0-9]+"), "_")
            .trim('_')
            .take(24)
            .ifEmpty { "MEMBER" }

        return "ATT-$datePart-$sanitizedKey"
    }
}
