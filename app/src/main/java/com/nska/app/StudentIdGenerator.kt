package com.nska.app.utils

import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query

object StudentIdGenerator {

    fun generateNextStudentCode(
        db: FirebaseFirestore,
        prefix: String = "NSKA",
        onResult: (String) -> Unit,
        onError: (Exception) -> Unit
    ) {
        db.collection("students")
            .orderBy("studentCode", Query.Direction.DESCENDING)
            .limit(1)
            .get()
            .addOnSuccessListener { snapshot ->
                if (snapshot.isEmpty) {
                    onResult("${prefix}001")
                } else {
                    val lastCode = snapshot.documents[0].getString("studentCode") ?: "${prefix}000"
                    val numericPart = lastCode.removePrefix(prefix).toIntOrNull() ?: 0
                    val nextNumber = numericPart + 1
                    val formattedCode = String.format("%s%03d", prefix, nextNumber)
                    onResult(formattedCode)
                }
            }
            .addOnFailureListener { exception ->
                onError(exception)
            }
    }
}
