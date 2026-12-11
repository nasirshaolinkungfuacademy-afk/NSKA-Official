package com.nska.app

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query

data class StudentProfile(
    val id: String = "",
    val name: String = "",
    val beltRank: String = "White Belt",
    val phone: String = "",
    val status: String = "ACTIVE",
    val photoBase64: String = "",
    val photoUrl: String = "",
    val academyLogoBase64: String = "",
    val academyName: String = "",
    val createdByUid: String = "",
    val createdAt: Timestamp? = null
)

object StudentImageHelper {
    fun decodeBase64ToBitmap(base64OrDataUri: String?): Bitmap? {
        if (base64OrDataUri.isNullOrBlank()) return null
        return try {
            val cleanBase64 = if (base64OrDataUri.contains(",")) {
                base64OrDataUri.substringAfter(",")
            } else {
                base64OrDataUri
            }
            val bytes = Base64.decode(cleanBase64.trim(), Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        } catch (_: Exception) {
            null
        }
    }
}

object StudentRepository {

    private fun currentOwnerUid(): String? {
        return FirebaseAuth.getInstance().currentUser?.uid
    }

    private fun studentsCollection(
        db: FirebaseFirestore = FirebaseFirestore.getInstance(),
        academyUid: String? = currentOwnerUid()
    ) = if (!academyUid.isNullOrBlank()) {
        db.collection("academies")
            .document(academyUid)
            .collection("students")
    } else {
        null
    }

    fun fetchAcademyLogoBase64(
        db: FirebaseFirestore = FirebaseFirestore.getInstance(),
        academyUid: String? = currentOwnerUid(),
        onResult: (String, String) -> Unit
    ) {
        val uid = academyUid
        if (uid.isNullOrBlank()) {
            onResult("", "")
            return
        }

        db.collection("academies")
            .document(uid)
            .get()
            .addOnSuccessListener { doc ->
                val logo = doc.getString("logoBase64")
                    ?: doc.getString("academyLogoBase64")
                    ?: ""
                val academyName = doc.getString("name")
                    ?: doc.getString("academyName")
                    ?: ""
                onResult(logo, academyName)
            }
            .addOnFailureListener {
                onResult("", "")
            }
    }

    fun addStudent(
        name: String,
        beltRank: String,
        phone: String,
        photoBase64: String = "",
        academyLogoBase64: String = "",
        academyName: String = "",
        db: FirebaseFirestore = FirebaseFirestore.getInstance(),
        academyUid: String? = currentOwnerUid(),
        onSuccess: (String) -> Unit,
        onError: (String) -> Unit
    ) {
        val uid = academyUid
        val colRef = studentsCollection(db, uid)
        if (uid.isNullOrBlank() || colRef == null) {
            onError("Academy session not found.")
            return
        }

        val cleanName = name.trim()
        if (cleanName.isEmpty()) {
            onError("Please enter student name.")
            return
        }

        val docRef = colRef.document()
        val payload = hashMapOf<String, Any>(
            "id" to docRef.id,
            "name" to cleanName,
            "beltRank" to beltRank.trim().ifEmpty { "White Belt" },
            "phone" to phone.trim(),
            "status" to "ACTIVE",
            "photoBase64" to photoBase64.trim(),
            "photoUrl" to "",
            "academyLogoBase64" to academyLogoBase64.trim(),
            "academyName" to academyName.trim(),
            "createdByUid" to uid,
            "createdAt" to FieldValue.serverTimestamp()
        )

        docRef.set(payload)
            .addOnSuccessListener { onSuccess(docRef.id) }
            .addOnFailureListener { e ->
                onError(e.message ?: "Failed to add student.")
            }
    }

    fun fetchStudents(
        db: FirebaseFirestore = FirebaseFirestore.getInstance(),
        academyUid: String? = currentOwnerUid(),
        onResult: (List<StudentProfile>) -> Unit,
        onError: (String) -> Unit
    ) {
        val colRef = studentsCollection(db, academyUid)
        if (colRef == null) {
            onError("Academy session not found.")
            return
        }

        colRef.orderBy("createdAt", Query.Direction.DESCENDING)
            .get()
            .addOnSuccessListener { snapshot ->
                val list = snapshot.documents.mapNotNull { doc ->
                    doc.toObject(StudentProfile::class.java)?.copy(
                        id = doc.id.ifEmpty { doc.getString("id") ?: "" }
                    )
                }
                onResult(list)
            }
            .addOnFailureListener { e ->
                onError(e.message ?: "Failed to load students.")
            }
    }
}
