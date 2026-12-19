package com.nska.app

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class VerifiedQrStudent(
    val studentDocId: String = "",
    val studentId: String = "",
    val studentName: String = "",
    val beltRank: String = "White Belt",
    val status: String = "ACTIVE",
    val photoBase64: String? = null
)

object QrScannerRepository {

    private val auth: FirebaseAuth by lazy { FirebaseAuth.getInstance() }
    private val db: FirebaseFirestore by lazy { FirebaseFirestore.getInstance() }

    fun verifyStudentPass(
        rawQrText: String,
        onVerified: (VerifiedQrStudent, String?) -> Unit,
        onError: (String) -> Unit
    ) {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            onError("User not signed in.")
            return
        }

        val cleaned = rawQrText.trim()
        if (cleaned.isEmpty()) {
            onError("Empty QR code.")
            return
        }

        val parsedId = extractField(cleaned, "ID") ?: cleaned
        val parsedName = extractField(cleaned, "NAME")
        val parsedStatus = extractField(cleaned, "STATUS")

        val studentsRef = db.collection("academies")
            .document(uid)
            .collection("students")

        studentsRef.get()
            .addOnSuccessListener { snapshot ->
                val matchedDoc = snapshot.documents.firstOrNull { doc ->
                    val docIdMatch = doc.id.equals(parsedId, ignoreCase = true)
                    val idFieldMatch = (doc.getString("studentId")
                        ?: doc.getString("studentCode")
                        ?: doc.getString("id")
                        ?: "").equals(parsedId, ignoreCase = true)
                    val nameMatch = !parsedName.isNullOrBlank() &&
                        (doc.getString("name")
                            ?: doc.getString("fullName")
                            ?: doc.getString("studentName")
                            ?: "").equals(parsedName, ignoreCase = true)
                    docIdMatch || idFieldMatch || nameMatch
                }

                if (matchedDoc == null) {
                    onError("Student not found for QR: $cleaned")
                    return@addOnSuccessListener
                }

                val data = matchedDoc.data.orEmpty()
                val dbStatus = (data["status"] as? String) ?: "ACTIVE"
                val student = VerifiedQrStudent(
                    studentDocId = matchedDoc.id,
                    studentId = (data["studentId"] as? String)?.takeIf { it.isNotBlank() }
                        ?: (data["studentCode"] as? String)?.takeIf { it.isNotBlank() }
                        ?: matchedDoc.id,
                    studentName = (data["name"] as? String)
                        ?: (data["fullName"] as? String)
                        ?: (data["studentName"] as? String)
                        ?: (parsedName ?: matchedDoc.id),
                    beltRank = (data["beltRank"] as? String)
                        ?: (data["belt"] as? String)
                        ?: "White Belt",
                    status = dbStatus,
                    photoBase64 = (data["photoBase64"] as? String) ?: (data["imageBase64"] as? String)
                )

                val warning = when {
                    !dbStatus.equals("ACTIVE", ignoreCase = true) ->
                        "Warning: Student status is $dbStatus."
                    !parsedStatus.isNullOrBlank() && !parsedStatus.equals(dbStatus, ignoreCase = true) ->
                        "Warning: QR status ($parsedStatus) differs from record ($dbStatus)."
                    else -> null
                }

                onVerified(student, warning)
            }
            .addOnFailureListener { e ->
                onError(e.localizedMessage ?: "Failed to verify student.")
            }
    }

    fun markPresentFromQr(
        student: VerifiedQrStudent,
        date: String,
        onSuccess: (Any?) -> Unit,
        onError: (String) -> Unit
    ) {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            onError("User not signed in.")
            return
        }

        val cleanDate = date.trim().ifEmpty {
            SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
        }
        val timeStr = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())

        val attendanceData = mapOf(
            "studentId" to student.studentDocId,
            "studentCode" to student.studentId,
            "studentName" to student.studentName,
            "date" to cleanDate,
            "time" to timeStr,
            "status" to "P",
            "method" to "QR"
        )

        db.collection("academies")
            .document(uid)
            .collection("attendance")
            .document(cleanDate)
            .collection("records")
            .document(student.studentDocId)
            .set(attendanceData)
            .addOnSuccessListener {
                onSuccess("Attendance marked for ${student.studentName} ($cleanDate)")
            }
            .addOnFailureListener { e ->
                onError(e.localizedMessage ?: "Failed to mark attendance.")
            }
    }

    private fun extractField(payload: String, key: String): String? {
        val parts = payload.split("|")
        for (part in parts) {
            val prefix = "$key:"
            if (part.startsWith(prefix, ignoreCase = true)) {
                return part.substring(prefix.length).trim().takeIf { it.isNotEmpty() }
            }
        }
        return null
    }
}
