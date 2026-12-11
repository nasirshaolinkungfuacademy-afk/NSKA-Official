package com.nska.app

import com.google.firebase.firestore.FirebaseFirestore

data class VerifiedQrStudent(
    val studentId: String = "",
    val studentName: String = "",
    val beltRank: String = "",
    val status: String = "ACTIVE",
    val photoBase64: String? = null
)

object QrScannerRepository {
    private val db = FirebaseFirestore.getInstance()

    fun verifyStudentPass(
        rawQrText: String,
        onVerified: (VerifiedQrStudent, String?) -> Unit,
        onError: (String) -> Unit
    ) {
        val clean = rawQrText.trim()
        val studentId = clean.substringAfter(":", clean).substringAfter("=", clean).trim()
        if (studentId.isEmpty()) {
            onError("Invalid QR code.")
            return
        }
        db.collection("students").document(studentId).get()
            .addOnSuccessListener { doc ->
                if (doc.exists()) {
                    val student = VerifiedQrStudent(
                        studentId = doc.id,
                        studentName = doc.getString("studentName") ?: doc.getString("name") ?: "Student",
                        beltRank = doc.getString("beltRank") ?: doc.getString("belt") ?: "",
                        status = doc.getString("status") ?: "ACTIVE",
                        photoBase64 = doc.getString("photoBase64") ?: doc.getString("photo")
                    )
                    onVerified(student, null)
                } else {
                    db.collection("students").whereEqualTo("studentName", studentId).limit(1).get()
                        .addOnSuccessListener { snap ->
                            val d = snap.documents.firstOrNull()
                            if (d != null) {
                                val student = VerifiedQrStudent(
                                    studentId = d.id,
                                    studentName = d.getString("studentName") ?: d.getString("name") ?: "Student",
                                    beltRank = d.getString("beltRank") ?: d.getString("belt") ?: "",
                                    status = d.getString("status") ?: "ACTIVE",
                                    photoBase64 = d.getString("photoBase64") ?: d.getString("photo")
                                )
                                onVerified(student, null)
                            } else {
                                onError("Student not found for this QR.")
                            }
                        }
                        .addOnFailureListener { onError(it.message ?: "Student lookup failed.") }
                }
            }
            .addOnFailureListener { onError(it.message ?: "Student lookup failed.") }
    }

    fun markPresentFromQr(
        student: VerifiedQrStudent,
        date: String,
        onSuccess: (String) -> Unit,
        onError: (String) -> Unit
    ) {
        val data = mapOf(
            "studentId" to student.studentId,
            "studentName" to student.studentName,
            "date" to date,
            "status" to "PRESENT",
            "markedVia" to "QR",
            "timestamp" to System.currentTimeMillis()
        )
        db.collection("attendance").document("${date}_${student.studentId}").set(data)
            .addOnSuccessListener { onSuccess("Marked present") }
            .addOnFailureListener { onError(it.message ?: "Failed to mark present.") }
    }
}
