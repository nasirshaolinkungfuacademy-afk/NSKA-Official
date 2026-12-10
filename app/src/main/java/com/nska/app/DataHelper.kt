package com.nska.app

object DataHelper {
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

    fun findStudentByName(name: String): Student? {
        return students.find { it.name.equals(name.trim(), ignoreCase = true) }
    }

    fun clearAll() {
        students.clear()
        staffList.clear()
        attendance.clear()
        studentsMap.clear()
    }
}
