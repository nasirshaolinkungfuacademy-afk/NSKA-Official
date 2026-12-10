package com.nska.app

object DataHelper {
    var students = ArrayList<Student>()
    var staffList = ArrayList<String>()
    var attendance = ArrayList<String>()
    val studentsMap = mutableMapOf<String, String>()

    data class Student(
        var name: String,
        var father: String,
        var phone: String,
        var belt: String,
        var rank: String,
        var fee: String,
        var paid: String
    )
}
