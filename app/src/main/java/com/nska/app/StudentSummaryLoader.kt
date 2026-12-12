package com.nska.app

import android.app.Activity
import android.widget.TextView
import com.google.firebase.firestore.FirebaseFirestore
import java.util.Locale

class StudentSummaryLoader(
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance()
) {

    data class SummaryViews(
        val tvAttendanceRate: TextView,
        val tvAttendanceBreakdown: TextView,
        val tvLastAttendanceDate: TextView,
        val tvFeeStatusHeadline: TextView,
        val tvFeeAmounts: TextView,
        val tvFeeDates: TextView
    )

    fun loadStudentSummaries(
        activity: Activity,
        uid: String,
        studentId: String,
        studentName: String,
        views: SummaryViews
    ) {
        if (uid.isBlank()) return

        setDefaultValues(views)
        loadAttendanceSummary(activity, uid, studentId, studentName, views)
        loadFeeSummary(activity, uid, studentId, studentName, views)
    }

    private fun setDefaultValues(views: SummaryViews) {
        views.tvAttendanceRate.text = "Attendance: --%"
        views.tvAttendanceBreakdown.text = "Present: 0 | Absent: 0 | Total: 0"
        views.tvLastAttendanceDate.text = "Last Session: --"

        views.tvFeeStatusHeadline.text = "Fee Status: Pending"
        views.tvFeeAmounts.text = "Fee: PKR 0 • Paid: PKR 0 • Due: PKR 0"
        views.tvFeeDates.text = "Latest Month: -- • Next Due: --"
    }

    private fun loadAttendanceSummary(
        activity: Activity,
        uid: String,
        studentId: String,
        studentName: String,
        views: SummaryViews
    ) {
        val attendanceRef = db.collection("academies")
            .document(uid)
            .collection("attendance")

        attendanceRef.get()
            .addOnSuccessListener { snapshot ->
                if (activity.isFinishing || activity.isDestroyed) return@addOnSuccessListener

                val matchedDocs = snapshot.documents.filter { doc ->
                    val docStudentId = doc.getString("studentId")
                        ?: doc.getString("student_id")
                        ?: ""
                    val docStudentName = doc.getString("studentName")
                        ?: doc.getString("student_name")
                        ?: ""

                    (studentId.isNotBlank() && docStudentId.equals(studentId, ignoreCase = true)) ||
                        (studentName.isNotBlank() && docStudentName.equals(studentName, ignoreCase = true)) ||
                        (studentId.isNotBlank() && doc.id.contains(studentId, ignoreCase = true))
                }

                if (matchedDocs.isEmpty()) {
                    views.tvAttendanceRate.text = "Attendance: 0%"
                    views.tvAttendanceBreakdown.text = "Present: 0 | Absent: 0 | Total: 0"
                    views.tvLastAttendanceDate.text = "Last Session: None"
                    return@addOnSuccessListener
                }

                var presentCount = 0
                var absentCount = 0
                var latestDate = ""

                for (doc in matchedDocs) {
                    val statusRaw = (doc.getString("status") ?: doc.getString("present") ?: "")
                        .trim()
                        .lowercase(Locale.US)

                    val isPresent = when {
                        statusRaw in listOf("present", "p", "true", "yes", "1", "attended") -> true
                        statusRaw in listOf("absent", "a", "false", "no", "0") -> false
                        doc.getBoolean("isPresent") == true -> true
                        else -> false
                    }

                    if (isPresent) presentCount++ else absentCount++

                    val dateCandidate = doc.getString("date")
                        ?: doc.getString("attendanceDate")
                        ?: doc.getString("sessionDate")
                        ?: ""
                    if (dateCandidate.isNotBlank() && dateCandidate > latestDate) {
                        latestDate = dateCandidate
                    }
                }

                val totalSessions = presentCount + absentCount
                val ratePercent = if (totalSessions > 0) {
                    (presentCount * 100) / totalSessions
                } else {
                    0
                }

                views.tvAttendanceRate.text = "Attendance: $ratePercent%"
                views.tvAttendanceBreakdown.text = "Present: $presentCount | Absent: $absentCount | Total: $totalSessions"
                views.tvLastAttendanceDate.text = "Last Session: ${latestDate.ifBlank { "Recorded" }}"
            }
            .addOnFailureListener {
                if (activity.isFinishing || activity.isDestroyed) return@addOnFailureListener
                views.tvAttendanceRate.text = "Attendance: N/A"
            }
    }

    private fun loadFeeSummary(
        activity: Activity,
        uid: String,
        studentId: String,
        studentName: String,
        views: SummaryViews
    ) {
        val feesRef = db.collection("academies")
            .document(uid)
            .collection("fees")

        feesRef.get()
            .addOnSuccessListener { snapshot ->
                if (activity.isFinishing || activity.isDestroyed) return@addOnSuccessListener

                val matchedDocs = snapshot.documents.filter { doc ->
                    val docStudentId = doc.getString("studentId")
                        ?: doc.getString("student_id")
                        ?: ""
                    val docStudentName = doc.getString("studentName")
                        ?: doc.getString("student_name")
                        ?: ""

                    (studentId.isNotBlank() && docStudentId.equals(studentId, ignoreCase = true)) ||
                        (studentName.isNotBlank() && docStudentName.equals(studentName, ignoreCase = true)) ||
                        (studentId.isNotBlank() && doc.id.contains(studentId, ignoreCase = true))
                }

                if (matchedDocs.isEmpty()) {
                    views.tvFeeStatusHeadline.text = "Fee Status: No Record"
                    views.tvFeeAmounts.text = "Fee: PKR 0 • Paid: PKR 0 • Due: PKR 0"
                    views.tvFeeDates.text = "Latest Month: -- • Next Due: --"
                    return@addOnSuccessListener
                }

                val latestDoc = matchedDocs.maxByOrNull { doc ->
                    doc.getString("billingMonth")
                        ?: doc.getString("nextDueDate")
                        ?: doc.id
                } ?: matchedDocs.first()

                val monthlyFee = latestDoc.getLong("monthlyFee")
                    ?: latestDoc.getDouble("totalFee")?.toLong()
                    ?: 0L
                val paidAmount = latestDoc.getLong("paidAmount") ?: 0L
                val balanceAmount = latestDoc.getLong("balanceAmount")
                    ?: (monthlyFee - paidAmount).coerceAtLeast(0L)
                val billingMonth = latestDoc.getString("billingMonth").orEmpty().ifBlank { "--" }
                val nextDueDate = latestDoc.getString("nextDueDate").orEmpty().ifBlank { "--" }
                val status = latestDoc.getString("status")?.takeIf { it.isNotBlank() } ?: when {
                    monthlyFee > 0L && balanceAmount == 0L -> "Paid"
                    paidAmount > 0L -> "Partial"
                    else -> "Pending"
                }

                views.tvFeeStatusHeadline.text = "Fee Status: $status"
                views.tvFeeAmounts.text = "Fee: PKR $monthlyFee • Paid: PKR $paidAmount • Due: PKR $balanceAmount"
                views.tvFeeDates.text = "Latest Month: $billingMonth • Next Due: $nextDueDate"
            }
            .addOnFailureListener {
                if (activity.isFinishing || activity.isDestroyed) return@addOnFailureListener
                views.tvFeeStatusHeadline.text = "Fee Status: Unavailable"
            }
    }
}
