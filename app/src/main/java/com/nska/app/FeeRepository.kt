package com.nska.app

import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class FeeRepository(
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance()
) {

    fun saveOrUpdateFeeRecord(
        uid: String,
        academyName: String,
        studentId: String,
        studentName: String,
        monthlyFee: String,
        paidAmount: String,
        isNewRecord: Boolean,
        actionDate: Date = Date(),
        onSuccess: (feeDocId: String, status: String, nextDueDate: String) -> Unit,
        onError: (errorMessage: String) -> Unit
    ) {
        if (uid.isBlank()) {
            onError("User session not found.")
            return
        }

        val feeLong = monthlyFee.trim().toLongOrNull()
        val paidLong = paidAmount.trim().toLongOrNull()

        if (feeLong == null || feeLong <= 0L) {
            onError("Invalid monthly fee amount.")
            return
        }

        if (paidLong == null || paidLong < 0L) {
            onError("Invalid paid amount.")
            return
        }

        if (paidLong > feeLong) {
            onError("Paid amount cannot exceed total fee.")
            return
        }

        val balanceLong = (feeLong - paidLong).coerceAtLeast(0L)
        val status = when {
            balanceLong == 0L && feeLong > 0L -> "Paid"
            paidLong > 0L -> "Partial"
            else -> "Pending"
        }

        val billingMonth = SimpleDateFormat("yyyy-MM", Locale.US).format(actionDate)
        val cal = Calendar.getInstance().apply {
            time = actionDate
            add(Calendar.MONTH, 1)
        }
        val nextDueDate = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(cal.time)

        val cleanStudentId = studentId.trim()
        val cleanStudentName = studentName.trim()
        val safeKeyPart = (cleanStudentId.ifBlank { cleanStudentName })
            .lowercase(Locale.US)
            .replace(Regex("[^a-z0-9_-]+"), "_")
            .trim('_')
            .ifBlank { "student" }

        val feeDocId = "${billingMonth}_${safeKeyPart}"
                val resolvedAcademyName = academyName.trim().ifEmpty { "Nasir Shaolin Kung Fu Academy" }

        val recordMap = hashMapOf<String, Any>(
            "ownerUid" to uid,
            "academyId" to uid,
            "academyName" to resolvedAcademyName,
            "studentId" to cleanStudentId,
            "studentName" to cleanStudentName,
            "billingMonth" to billingMonth,
            "monthlyFee" to feeLong,
            "totalFee" to feeLong,
            "paidAmount" to paidLong,
            "balanceAmount" to balanceLong,
            "status" to status,
            "nextDueDate" to nextDueDate,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (isNewRecord) {
            recordMap["createdAt"] = FieldValue.serverTimestamp()
        }

        db.collection("academies")
            .document(uid)
            .collection("fees")
            .document(feeDocId)
            .set(recordMap, SetOptions.merge())
            .addOnSuccessListener {
                onSuccess(feeDocId, status, nextDueDate)
            }
            .addOnFailureListener { e ->
                onError(e.localizedMessage ?: "Failed to save fee record.")
            }
    }
}
