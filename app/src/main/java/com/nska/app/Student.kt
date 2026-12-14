package com.nska.app.models

data class Student(
    var uid: String = "",                 // Firestore Document ID
    var studentCode: String = "",         // Auto-generated e.g., NSKA001
    var fullName: String = "",
    var fatherName: String = "",
    var phone: String = "",
    var style: String = "Shaolin Kung Fu", // Shaolin Kung Fu, Sanda, Karate, etc.
    var belt: String = "White Belt",
    var monthlyFeePkr: Int = 3000,
    var password: String = "",            // Student Dashboard login password
    var status: String = "Active",        // Active / Inactive
    var joinedDate: Long = System.currentTimeMillis()
)
