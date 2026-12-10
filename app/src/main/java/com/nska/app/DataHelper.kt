package com.nska.app

object DataHelper {
    data class Student(
        var name: String,
        var father: String,
        var phone: String,
        var belt: String,
        var rank: String,
        var fee: String,
        var paid: String
    )
    data class Staff(
        var name: String,
        var phone: String,
        var role: String,
        var resignation: String
    )
    val students = ArrayList<Student>()
    val staffList = ArrayList<Staff>()
    val attendance = ArrayList<String>()
}
