package com.nska.app

import android.graphics.Bitmap
import android.graphics.Color
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.zxing.BarcodeFormat
import com.google.zxing.MultiFormatWriter

data class StudentIdCardData(
    val academyUid: String = "",
    val academyName: String = "UNIVERSAL WARRIOR ACADEMY",
    val academyLogoBase64: String = "",
    val studentId: String = "",
    val studentName: String = "",
    val beltRank: String = "White Belt",
    val phone: String = "",
    val status: String = "ACTIVE",
    val photoBase64: String = ""
) {
    fun toQrPayload(): String {
        return "NSKA|$academyUid|$studentId|$studentName"
    }
}

object QrCodeGenerator {
    fun generateQrBitmap(content: String, sizePx: Int = 512): Bitmap? {
        if (content.isBlank()) return null
        return try {
            val bitMatrix = MultiFormatWriter().encode(
                content,
                BarcodeFormat.QR_CODE,
                sizePx,
                sizePx
            )
            val width = bitMatrix.width
            val height = bitMatrix.height
            val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.RGB_565)
            for (x in 0 until width) {
                for (y in 0 until height) {
                    bitmap.setPixel(x, y, if (bitMatrix[x, y]) Color.BLACK else Color.WHITE)
                }
            }
            bitmap
        } catch (_: Exception) {
            null
        }
    }
}

object QrIdCardRepository {

    private fun currentOwnerUid(): String? {
        return FirebaseAuth.getInstance().currentUser?.uid
    }

    fun findStudentForCard(
        queryText: String,
        db: FirebaseFirestore = FirebaseFirestore.getInstance(),
        academyUid: String? = currentOwnerUid(),
        onResult: (StudentIdCardData) -> Unit,
        onError: (String) -> Unit
    ) {
        val uid = academyUid
        if (uid.isNullOrBlank()) {
            onError("Academy session not found.")
            return
        }

        val cleanQuery = queryText.trim()
        if (cleanQuery.isEmpty()) {
            onError("Please enter student name or ID.")
            return
        }

        val academyRef = db.collection("academies").document(uid)
        academyRef.get()
            .addOnSuccessListener { academyDoc ->
                val academyName = academyDoc.getString("name")
                    ?: academyDoc.getString("academyName")
                    ?: "UNIVERSAL WARRIOR ACADEMY"
                val academyLogo = academyDoc.getString("logoBase64")
                    ?: academyDoc.getString("academyLogoBase64")
                    ?: ""

                academyRef.collection("students")
                    .get()
                    .addOnSuccessListener { snapshot ->
                        val matchedDoc = snapshot.documents.firstOrNull { doc ->
                            val idMatch = doc.id.equals(cleanQuery, ignoreCase = true)
                            val name = doc.getString("name") ?: ""
                            val nameMatch = name.equals(cleanQuery, ignoreCase = true) ||
                                name.contains(cleanQuery, ignoreCase = true)
                            idMatch || nameMatch
                        }

                        if (matchedDoc == null) {
                            onError("No student found matching \"$cleanQuery\".")
                        } else {
                            onResult(
                                StudentIdCardData(
                                    academyUid = uid,
                                    academyName = academyName,
                                    academyLogoBase64 = matchedDoc.getString("academyLogoBase64")
                                        ?.ifBlank { academyLogo } ?: academyLogo,
                                    studentId = matchedDoc.id,
                                    studentName = matchedDoc.getString("name") ?: cleanQuery,
                                    beltRank = matchedDoc.getString("beltRank") ?: "White Belt",
                                    phone = matchedDoc.getString("phone") ?: "",
                                    status = matchedDoc.getString("status") ?: "ACTIVE",
                                    photoBase64 = matchedDoc.getString("photoBase64") ?: ""
                                )
                            )
                        }
                    }
                    .addOnFailureListener { e ->
                        onError(e.message ?: "Failed to search student.")
                    }
            }
            .addOnFailureListener { e ->
                onError(e.message ?: "Failed to load academy details.")
            }
    }
}
