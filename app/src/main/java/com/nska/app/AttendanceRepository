package com.nska.app

import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import java.util.Date

fun saveAttendanceRecord(
    db: FirebaseFirestore,
    uid: String,
    academyName: String,
    studentId: String,
    studentName: String,
    status: String,
    onSuccess: (attendanceId: String) -> Unit,
    onError: (String) -> Unit
) {
    val now = Date()
    val dateString = AttendanceIdGenerator.todayDateString(now)
    val attendanceId = AttendanceIdGenerator.generateAttendanceId(
        studentId = studentId,
        studentName = studentName,
        date = now
    )

    val record = hashMapOf<String, Any>(
        "attendanceId" to attendanceId,
        "ownerUid" to uid,
        "academyId" to uid,
        "academyName" to academyName,
        "studentId" to studentId,
        "studentName" to studentName,
        "status" to status,
        "date" to dateString,
        "updatedAt" to FieldValue.serverTimestamp(),
        "createdAt" to FieldValue.serverTimestamp()
    )

    db.collection("academies")
        .document(uid)
        .collection("attendance")
        .document(attendanceId)
        .set(record, SetOptions.merge())
        .addOnSuccessListener { onSuccess(attendanceId) }
        .addOnFailureListener { e ->
            onError(e.localizedMessage ?: "Failed to save attendance record.")
        }
}
