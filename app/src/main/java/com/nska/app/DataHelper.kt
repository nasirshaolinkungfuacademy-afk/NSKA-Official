package com.nska.app

object DataHelper {
    data class Student(var name: String, var father: String, var phone: String, var belt: String, var fee: String, var paid: String)
    val students = ArrayList<Student>()
    val attendance = ArrayList<String>()
}
