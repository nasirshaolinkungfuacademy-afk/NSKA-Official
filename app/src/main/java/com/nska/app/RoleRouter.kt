package com.nska.app

import android.content.Context
import android.content.Intent
import com.google.firebase.firestore.FirebaseFirestore

enum class UserRole(val value: String) {
    ACADEMY_REGISTRATION("academy_registration"),
    ACADEMY("academy"),
    ACCOUNTANT("accountant"),
    STAFF("staff"),
    COACH("coach"),
    STUDENT("student");

    companion object {
        fun fromValue(raw: String?): UserRole = when (raw?.trim()?.lowercase()) {
            "academy_registration", "registration" -> ACADEMY_REGISTRATION
            "academy", "admin", "academy_admin", "owner", "hq" -> ACADEMY
            "accountant", "accounts", "finance" -> ACCOUNTANT
            "staff", "reception", "desk" -> STAFF
            "student" -> STUDENT
            "coach", "instructor", "sifu" -> COACH
            else -> COACH
        }
    }
}

object RoleRouter {
    private const val PREFS_NAME = "academy_prefs"

    fun routeUser(
        context: Context,
        uid: String,
        db: FirebaseFirestore = FirebaseFirestore.getInstance(),
        onComplete: ((Boolean) -> Unit)? = null
    ) {
        db.collection("users").document(uid).get()
            .addOnSuccessListener { doc ->
                val rawRole = doc.getString("role")?.trim()?.lowercase()
                val role = UserRole.fromValue(rawRole)
                val academyId = doc.getString("academyId")?.trim().orEmpty().ifEmpty { uid }
                val studentId = doc.getString("studentId")?.trim().orEmpty()

                context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                    .edit()
                    .putString("user_role", role.value)
                    .putString("academy_id", academyId)
                    .putString("student_id", studentId)
                    .apply()

                val targetIntent = when (role) {
                    UserRole.ACADEMY_REGISTRATION ->
                        Intent(context, AcademyProfileActivity::class.java)
                    UserRole.ACADEMY,
                    UserRole.ACCOUNTANT,
                    UserRole.STAFF ->
                        Intent(context, AcademyDashboardActivity::class.java)
                    UserRole.COACH ->
                        Intent(context, MainActivity::class.java)
                    UserRole.STUDENT ->
                        Intent(context, StudentDashboardActivity::class.java).apply {
                            putExtra("STUDENT_ID", studentId.ifEmpty { uid })
                        }
                }.apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                }

                context.startActivity(targetIntent)
                onComplete?.invoke(true)
            }
            .addOnFailureListener {
                onComplete?.invoke(false)
            }
    }
}
