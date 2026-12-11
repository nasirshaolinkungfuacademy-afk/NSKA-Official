package com.nska.app

import com.google.firebase.auth.FirebaseAuth

object DataHelper {
    private var activeOwnerUid: String? = null

    val students = ArrayList<Student>()
    val staffList = ArrayList<String>()
    val attendance = ArrayList<String>()
    val studentsMap = mutableMapOf<String, String>()

    data class Student(
        val name: String,
        val father: String = "",
        val phone: String = "",
        val belt: String = "White Belt",
        val rank: String = "Beginner",
        val fee: String = "0",
        val paid: String = "No"
    )

    fun currentOwnerUid(): String {
        return FirebaseAuth.getInstance().currentUser?.uid ?: "guest"
    }

    fun ensureCurrentOwner() {
        val currentUid = currentOwnerUid()
        if (activeOwnerUid != null && activeOwnerUid != currentUid) {
            clearAll()
        }
        activeOwnerUid = currentUid
    }

    fun findStudentByName(name: String): Student? {
        ensureCurrentOwner()
        return students.find { it.name.equals(name.trim(), ignoreCase = true) }
    }

    fun clearAll() {
        students.clear()
        staffList.clear()
        attendance.clear()
        studentsMap.clear()
    }

    fun resetOwnerTracking() {
        clearAll()
        activeOwnerUid = null
    }
}
