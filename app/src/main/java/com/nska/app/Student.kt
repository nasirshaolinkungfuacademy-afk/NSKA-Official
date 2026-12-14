package com.nska.app.models

data class Student(
    var uid: String = "",                  // Firestore document ID
    var academyPrefix: String = "NSKA",    // Academy code prefix (e.g., NSKA)
    var studentCode: String = "",          // Auto-generated code (e.g., NSKA001)
    var fullName: String = "",
    var fatherName: String = "",
    var phone: String = "",
    var address: String = "",              // Individual student/academy address
    var style: String = "",                // Martial arts style entered by user
    var belt: String = "",                 // Current belt rank
    var monthlyFee: String = "",           // Left empty so each user enters their own fee
    var password: String = "",             // Student dashboard login password
    var status: String = "Active",         // Active or Inactive
    var joinedDate: Long = System.currentTimeMillis()
)
