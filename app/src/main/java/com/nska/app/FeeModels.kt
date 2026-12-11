package com.nska.app

import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query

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

object FeeRepository {

    private fun currentOwnerUid(): String? {
        return FirebaseAuth.getInstance().currentUser?.uid
    }

    private fun feesCollection(
        db: FirebaseFirestore = FirebaseFirestore.getInstance(),
        academyUid: String? = currentOwnerUid()
    ) = if (!academyUid.isNullOrBlank()) {
        db.collection("academies")
            .document(academyUid)
            .collection("fees")
    } else {
        null
    }

    fun saveFeeRecord(
        studentId: String,
        studentName: String,
        billingMonth: String,
        totalFee: Double,
        paidAmount: Double,
        note: String = "",
        db: FirebaseFirestore = FirebaseFirestore.getInstance(),
        academyUid: String? = currentOwnerUid(),
        onSuccess: (FeeRecord) -> Unit,
        onError: (String) -> Unit
    ) {
        val uid = academyUid
        val colRef = feesCollection(db, uid)
        if (uid.isNullOrBlank() || colRef == null) {
            onError("Academy session not found.")
            return
        }

        val cleanStudentName = studentName.trim()
        val cleanMonth = billingMonth.trim()
        if (cleanStudentName.isEmpty() || cleanMonth.isEmpty()) {
            onError("Please enter student name and billing month.")
            return
        }

        if (totalFee <= 0.0) {
            onError("Total fee must be greater than zero.")
            return
        }

        val (remaining, status) = FeeCalculator.calculate(totalFee, paidAmount)
        val cleanStudentId = studentId.trim().ifEmpty {
            cleanStudentName.lowercase().replace("\\s+".toRegex(), "_")
        }

        val docId = "${cleanMonth}_${cleanStudentId}"
        val docRef = colRef.document(docId)

        val record = FeeRecord(
            id = docRef.id,
            studentId = cleanStudentId,
            studentName = cleanStudentName,
            billingMonth = cleanMonth,
            totalFee = totalFee,
            paidAmount = paidAmount.coerceAtLeast(0.0),
            remainingAmount = remaining,
            status = status.name,
            note = note.trim(),
            recordedByUid = uid
        )

        val payload = hashMapOf<String, Any>(
            "id" to record.id,
            "studentId" to record.studentId,
            "studentName" to record.studentName,
            "billingMonth" to record.billingMonth,
            "totalFee" to record.totalFee,
            "paidAmount" to record.paidAmount,
            "remainingAmount" to record.remainingAmount,
            "status" to record.status,
            "note" to record.note,
            "recordedByUid" to record.recordedByUid,
            "createdAt" to FieldValue.serverTimestamp()
        )

        docRef.set(payload)
            .addOnSuccessListener { onSuccess(record) }
            .addOnFailureListener { e ->
                onError(e.message ?: "Failed to save fee record.")
            }
    }

    fun fetchFeesByMonth(
        billingMonth: String,
        db: FirebaseFirestore = FirebaseFirestore.getInstance(),
        academyUid: String? = currentOwnerUid(),
        onResult: (List<FeeRecord>) -> Unit,
        onError: (String) -> Unit
    ) {
        val colRef = feesCollection(db, academyUid)
        if (colRef == null) {
            onError("Academy session not found.")
            return
        }

        val cleanMonth = billingMonth.trim()
        if (cleanMonth.isEmpty()) {
            onError("Please enter billing month.")
            return
        }

        colRef.whereEqualTo("billingMonth", cleanMonth)
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .get()
            .addOnSuccessListener { snapshot ->
                val list = snapshot.documents.mapNotNull { doc ->
                    doc.toObject(FeeRecord::class.java)?.copy(
                        id = doc.id.ifEmpty { doc.getString("id") ?: "" }
                    )
                }
                onResult(list)
            }
            .addOnFailureListener { e ->
                onError(e.message ?: "Failed to load fee records.")
            }
    }
}
