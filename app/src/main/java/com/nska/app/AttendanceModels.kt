package com.nska.app

import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query

enum class AttendanceRecordStatus(val label: String) {
    PRESENT("Present"),
    ABSENT("Absent"),
    LEAVE("Leave")
}

typealias AttendanceStatus = AttendanceRecordStatus

data class AttendanceRecord(
    val id: String = "",
    val studentId: String = "",
    val studentName: String = "",
    val date: String = "",
    val status: String = AttendanceRecordStatus.PRESENT.name,
    val note: String = "",
    val markedByUid: String = "",
    val createdAt: Timestamp? = null
)

object AttendanceRepository {

    private fun currentOwnerUid(): String? {
        return FirebaseAuth.getInstance().currentUser?.uid
    }

    private fun attendanceCollection(
        db: FirebaseFirestore = FirebaseFirestore.getInstance(),
        academyUid: String? = currentOwnerUid()
    ) = if (!academyUid.isNullOrBlank()) {
        db.collection("academies")
            .document(academyUid)
            .collection("attendance")
    } else {
        null
    }

    fun saveAttendance(
        studentId: String,
        studentName: String,
        date: String,
        status: AttendanceRecordStatus,
        note: String = "",
        db: FirebaseFirestore = FirebaseFirestore.getInstance(),
        academyUid: String? = currentOwnerUid(),
        onSuccess: (String) -> Unit,
        onError: (String) -> Unit
    ) {
        val uid = academyUid
        val colRef = attendanceCollection(db, uid)
        if (uid.isNullOrBlank() || colRef == null) {
            onError("Academy session not found.")
            return
        }

        val cleanStudentName = studentName.trim()
        val cleanDate = date.trim()
        if (cleanStudentName.isEmpty() || cleanDate.isEmpty()) {
            onError("Please enter student name and date.")
            return
        }

        val cleanStudentId = studentId.trim().ifEmpty {
            cleanStudentName.lowercase().replace("\\s+".toRegex(), "_")
        }

        val docId = "${cleanDate}_${cleanStudentId}"
        val docRef = colRef.document(docId)

        val payload = hashMapOf<String, Any>(
            "id" to docRef.id,
            "studentId" to cleanStudentId,
            "studentName" to cleanStudentName,
            "date" to cleanDate,
            "status" to status.name,
            "note" to note.trim(),
            "markedByUid" to uid,
            "createdAt" to FieldValue.serverTimestamp()
        )

        docRef.set(payload)
            .addOnSuccessListener { onSuccess(docRef.id) }
            .addOnFailureListener { e ->
                onError(e.message ?: "Failed to save attendance.")
            }
    }

    fun fetchAttendanceByDate(
        date: String,
        db: FirebaseFirestore = FirebaseFirestore.getInstance(),
        academyUid: String? = currentOwnerUid(),
        onResult: (List<AttendanceRecord>) -> Unit,
        onError: (String) -> Unit
    ) {
        val colRef = attendanceCollection(db, academyUid)
        if (colRef == null) {
            onError("Academy session not found.")
            return
        }

        val cleanDate = date.trim()
        if (cleanDate.isEmpty()) {
            onError("Please enter a date.")
            return
        }

        colRef.whereEqualTo("date", cleanDate)
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .get()
            .addOnSuccessListener { snapshot ->
                val list = snapshot.documents.mapNotNull { doc ->
                    doc.toObject(AttendanceRecord::class.java)?.copy(
                        id = doc.id.ifEmpty { doc.getString("id") ?: "" }
                    )
                }
                onResult(list)
            }
            .addOnFailureListener { e ->
                onError(e.message ?: "Failed to load attendance.")
            }
    }
}
