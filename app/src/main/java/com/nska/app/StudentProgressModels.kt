package com.nska.app

import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query

enum class ProgressUpdateType(val label: String) {
    BELT("Belt Update"),
    ATTENDANCE("Attendance Update")
}

data class StudentProgressUpdate(
    val id: String = "",
    val studentId: String = "",
    val studentName: String = "",
    val updateType: String = ProgressUpdateType.BELT.name,
    val title: String = "",
    val detail: String = "",
    val beltOrAttendanceValue: String = "",
    val createdByUid: String = "",
    val createdAt: Timestamp? = null
)

object StudentProgressRepository {

    private fun currentOwnerUid(): String? {
        return FirebaseAuth.getInstance().currentUser?.uid
    }

    private fun progressCollection(
        studentId: String,
        db: FirebaseFirestore = FirebaseFirestore.getInstance(),
        academyUid: String? = currentOwnerUid()
    ) = if (!academyUid.isNullOrBlank() && studentId.isNotBlank()) {
        db.collection("academies")
            .document(academyUid)
            .collection("students")
            .document(studentId)
            .collection("progressUpdates")
    } else {
        null
    }

    fun addProgressUpdate(
        studentId: String,
        studentName: String,
        updateType: ProgressUpdateType,
        title: String,
        beltOrAttendanceValue: String,
        detail: String,
        db: FirebaseFirestore = FirebaseFirestore.getInstance(),
        academyUid: String? = currentOwnerUid(),
        onSuccess: (String) -> Unit,
        onError: (String) -> Unit
    ) {
        val uid = academyUid
        val colRef = progressCollection(studentId, db, uid)
        if (uid.isNullOrBlank() || colRef == null) {
            onError("Academy or student ID missing.")
            return
        }

        val cleanTitle = title.trim()
        val cleanValue = beltOrAttendanceValue.trim()
        if (cleanTitle.isEmpty() || cleanValue.isEmpty()) {
            onError("Please enter title and belt/attendance value.")
            return
        }

        val docRef = colRef.document()
        val payload = hashMapOf<String, Any>(
            "id" to docRef.id,
            "studentId" to studentId.trim(),
            "studentName" to studentName.trim(),
            "updateType" to updateType.name,
            "title" to cleanTitle,
            "beltOrAttendanceValue" to cleanValue,
            "detail" to detail.trim(),
            "createdByUid" to uid,
            "createdAt" to FieldValue.serverTimestamp()
        )

        docRef.set(payload)
            .addOnSuccessListener { onSuccess(docRef.id) }
            .addOnFailureListener { e ->
                onError(e.message ?: "Failed to save progress update.")
            }
    }

    fun fetchProgressUpdates(
        studentId: String,
        db: FirebaseFirestore = FirebaseFirestore.getInstance(),
        academyUid: String? = currentOwnerUid(),
        onResult: (List<StudentProgressUpdate>) -> Unit,
        onError: (String) -> Unit
    ) {
        val colRef = progressCollection(studentId, db, academyUid)
        if (colRef == null) {
            onError("Academy or student ID missing.")
            return
        }

        colRef.orderBy("createdAt", Query.Direction.DESCENDING)
            .get()
            .addOnSuccessListener { snapshot ->
                val list = snapshot.documents.mapNotNull { doc ->
                    doc.toObject(StudentProgressUpdate::class.java)?.copy(
                        id = doc.id.ifEmpty { doc.getString("id") ?: "" }
                    )
                }
                onResult(list)
            }
            .addOnFailureListener { e ->
                onError(e.message ?: "Failed to load progress updates.")
            }
    }
}
