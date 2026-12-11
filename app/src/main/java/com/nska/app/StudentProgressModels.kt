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
        academyUid: String? = currentOwner
      
