package com.nska.app

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.CollectionReference
import com.google.firebase.firestore.FirebaseFirestore

data class VerifiedQrStudent(
    val studentId: String = "",
    val studentName: String = "",
    val beltRank: String = "",
    val status: String = "ACTIVE",
    val photoBase64: String? = null
)

object QrScannerRepository {

    private val auth: FirebaseAuth by lazy { FirebaseAuth.getInstance() }
    private val db: FirebaseFirestore by lazy { FirebaseFirestore.getInstance() }

    private fun academyCollection(subCollection: String, onError: (String) -> Unit): CollectionReference? {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            onError("Please sign in first.")
            return null
        }
        return db.collection("academies")
            .document(uid)
            .collection(subCollection)
    }

    private fun extractStudentKey(rawQrText: String): String {
        val clean = rawQrText.trim()
        // Supports formats like "NSKA|ID:101|NAME:Ali|STATUS:ACTIVE" or "ID:101" or "101"
        val idPart = clean.split("|")
            .firstOrNull { it.startsWith("ID:", ignoreCase = true) }
            ?.substringAfter(":", "")
            ?.trim()

        if (!idPart.isNullOrEmpty()) return idPart

        return clean
            .substringAfter(":", clean)
            .substringAfter("=", clean)
            .substringBefore("|")
            .trim()
    }

    fun verifyStudentPass(
        rawQrText: String,
        onVerified: (VerifiedQrStudent, String?) -> Unit,
        onError: (String) -> Unit
    ) {
        val studentsRef = academyCollection("students", onError) ?: return
        val studentKey = extractStudentKey(rawQrText)
        if (studentKey.isEmpty()) {
            onError("Invalid QR code.")
            return
        }

        studentsRef.document(studentKey).get()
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
                    studentsRef.whereEqualTo("studentId", studentKey).limit(1).get()
                        .addOnSuccessListener { idSnap ->
                            val byIdDoc = idSnap.documents.firstOrNull()
                            if (byIdDoc != null) {
                                val student = VerifiedQrStudent(
                                    studentId = byIdDoc.id,
                                    studentName = byIdDoc.getString("studentName") ?: byIdDoc.getString("name") ?: "Student",
                                    beltRank = byIdDoc.getString("beltRank") ?: byIdDoc.getString("belt") ?: "",
                                    status = byIdDoc.getString("status") ?: "ACTIVE",
                                    photoBase64 = byIdDoc.getString("photoBase64") ?: byIdDoc.getString("photo")
                                )
                                onVerified(student, null)
                            } else {
                                studentsRef.whereEqualTo("studentName", studentKey).limit(1).get()
                                    .addOnSuccessListener { nameSnap ->
                                        val nameDoc = nameSnap.documents.firstOrNull()
                                        if (nameDoc != null) {
                                            val student = VerifiedQrStudent(
                                                studentId = nameDoc.id,
                                                studentName = nameDoc.getString("studentName") ?: nameDoc.getString("name") ?: "Student",
                                                beltRank = nameDoc.getString("beltRank") ?: nameDoc.getString("belt") ?: "",
                                                status = nameDoc.getString("status") ?: "ACTIVE",
                                                photoBase64 = nameDoc.getString("photoBase64") ?: nameDoc.getString("photo")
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
            }
            .addOnFailureListener { onError(it.message ?: "Student lookup failed.") }
    }

    fun markPresentFromQr(
        student: VerifiedQrStudent,
        date: String,
        onSuccess: (String) -> Unit,
        onError: (String) -> Unit
    ) {
        val attendanceRef = academyCollection("attendance", onError) ?: return
        val data = mapOf(
            "studentId" to student.studentId,
            "studentName" to student.studentName,
            "date" to date,
            "status" to "PRESENT",
            "markedVia" to "QR",
            "timestamp" to System.currentTimeMillis()
        )
        attendanceRef.document("${date}_${student.studentId}").set(data)
            .addOnSuccessListener { onSuccess("Marked present") }
            .addOnFailureListener { onError(it.message ?: "Failed to mark present.") }
    }
}
