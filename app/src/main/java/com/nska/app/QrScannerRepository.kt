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
        val cleanId = studentId.trim().ifEmpty { "UNKNOWN" }
        val cleanName = studentName.trim().ifEmpty { "STUDENT" }
        val cleanStatus = status.trim().uppercase().ifEmpty { "ACTIVE" }
        return "NSKA|ID:$cleanId|NAME:$cleanName|STATUS:$cleanStatus"
    }
}

object QrIdCardRepository {

    private val auth: FirebaseAuth by lazy { FirebaseAuth.getInstance() }
    private val db: FirebaseFirestore by lazy { FirebaseFirestore.getInstance() }

    fun findStudentForCard(
        queryText: String,
        onResult: (StudentIdCardData) -> Unit,
        onError: (String) -> Unit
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
                        val studentIdField = ((doc.get("studentId") ?: doc.get("id"))?.toString()?.trim() ?: "")
                            .equals(trimmed, ignoreCase = true)
                        val nameField = ((doc.get("name") ?: doc.get("studentName"))?.toString()?.trim() ?: "")
                            .contains(trimmed, ignoreCase = true)
                        docIdMatch || studentIdField || nameField
                    }

                    if (matchedDoc == null) {
                        onError("No student found matching \"$trimmed\".")
                        return@addOnSuccessListener
                    }

                    val data = matchedDoc.data.orEmpty()
                    val resolvedId = (data["studentId"] ?: data["id"])?.toString()?.trim()
                        ?.takeIf { it.isNotEmpty() } ?: matchedDoc.id
                    val resolvedName = (data["name"] ?: data["studentName"])?.toString()?.trim()
                        ?.takeIf { it.isNotEmpty() } ?: trimmed
                    val resolvedBelt = (data["beltRank"] ?: data["belt"])?.toString()?.trim()
                        ?.takeIf { it.isNotEmpty() } ?: "White Belt"
                    val resolvedPhone = (data["phone"] ?: data["phoneNumber"])?.toString()?.trim() ?: ""
                    val resolvedStatus = data["status"]?.toString()?.trim()
                        ?.takeIf { it.isNotEmpty() } ?: "ACTIVE"
                    val resolvedPhoto = (data["photoBase64"] ?: data["imageBase64"]) as? String

                    val card = StudentIdCardData(
                        studentId = resolvedId,
                        studentName = resolvedName,
                        academyName = resolvedAcademy,
                        beltRank = resolvedBelt,
                        phone = resolvedPhone,
                        status = resolvedStatus,
                        photoBase64 = resolvedPhoto,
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
