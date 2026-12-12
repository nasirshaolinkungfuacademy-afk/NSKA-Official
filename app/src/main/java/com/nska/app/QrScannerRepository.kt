package com.nska.app

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

data class StudentIdCardData(
    val studentId: String = "",
    val studentName: String = "",
    val academyName: String = "NSKA",
    val beltRank: String = "White Belt",
    val phone: String = "",
    val status: String = "ACTIVE",
    val photoBase64: String? = null,
    val academyLogoBase64: String? = null
) {
    fun toQrPayload(): String {
        return "NSKA|ID:$studentId|NAME:$studentName|STATUS:${status.uppercase()}"
    }
}

object QrIdCardRepository {

    private val auth: FirebaseAuth by lazy { FirebaseAuth.getInstance() }
    private val db: FirebaseFirestore by lazy { FirebaseFirestore.getInstance() }

    fun findStudentForCard(
        queryText: String,
        onResult: (StudentIdCardData) -> Unit,
        onError: (Any?) -> Unit
    ) {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            onError("User not signed in.")
            return
        }

        val trimmed = queryText.trim()
        val studentsRef = db.collection("academies")
            .document(uid)
            .collection("students")

        StudentRepository.fetchAcademyLogoBase64 { logoBase64, academyName ->
            val resolvedAcademy = academyName.takeIf { it.isNotBlank() } ?: "Nasir Shaolin Kung Fu Academy"

            studentsRef.get()
                .addOnSuccessListener { snapshot ->
                    val matchedDoc = snapshot.documents.firstOrNull { doc ->
                        val docIdMatch = doc.id.equals(trimmed, ignoreCase = true)
                        val studentIdField = (doc.getString("studentId")
                            ?: doc.getString("id")
                            ?: "").equals(trimmed, ignoreCase = true)
                        val nameField = (doc.getString("name")
                            ?: doc.getString("studentName")
                            ?: "").contains(trimmed, ignoreCase = true)
                        docIdMatch || studentIdField || nameField
                    }

                    if (matchedDoc == null) {
                        onError("No student found matching \"$trimmed\".")
                        return@addOnSuccessListener
                    }

                    val data = matchedDoc.data.orEmpty()
                    val card = StudentIdCardData(
                        studentId = (data["studentId"] as? String)?.takeIf { it.isNotBlank() } ?: matchedDoc.id,
                        studentName = (data["name"] as? String)
                            ?: (data["studentName"] as? String)
                            ?: trimmed,
                        academyName = resolvedAcademy,
                        beltRank = (data["beltRank"] as? String)
                            ?: (data["belt"] as? String)
                            ?: "White Belt",
                        phone = (data["phone"] as? String)
                            ?: (data["phoneNumber"] as? String)
                            ?: "",
                        status = (data["status"] as? String) ?: "ACTIVE",
                        photoBase64 = (data["photoBase64"] as? String) ?: (data["imageBase64"] as? String),
                        academyLogoBase64 = logoBase64
                    )
                    onResult(card)
                }
                .addOnFailureListener { exception ->
                    onError(exception.localizedMessage ?: "Failed to fetch student record.")
                }
        }
    }
}
