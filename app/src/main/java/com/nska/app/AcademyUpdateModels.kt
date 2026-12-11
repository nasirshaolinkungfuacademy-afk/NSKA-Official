package com.nska.app

import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query

// 1. Category
enum class AnnouncementCategory(val label: String) {
    GENERAL("General"),
    CLASS("Class"),
    EVENT("Event"),
    HOLIDAY("Holiday"),
    IMPORTANT("Important")
}

// 2. Model
data class AcademyAnnouncement(
    val id: String = "",
    val title: String = "",
    val category: String = "",
    val message: String = "",
    val targetGroup: String = "ALL",
    val effectiveDate: String = "",
    val timestamp: Long = System.currentTimeMillis()
)

// 3. Repository
object AnnouncementsRepository {

    private val db = FirebaseFirestore.getInstance()
    private val collection = db.collection("announcements")

    fun postAnnouncement(
        title: String,
        category: AnnouncementCategory,
        message: String,
        targetGroup: String,
        effectiveDate: String,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        if (title.isBlank() || message.isBlank()) {
            onError("Title and Message required")
            return
        }
        val data = hashMapOf(
            "title" to title,
            "category" to category.name,
            "message" to message,
            "targetGroup" to targetGroup,
            "effectiveDate" to effectiveDate,
            "timestamp" to System.currentTimeMillis()
        )
        collection.add(data)
            .addOnSuccessListener { onSuccess() }
            .addOnFailureListener { onError(it.message ?: "Failed to post") }
    }

    fun fetchAnnouncements(
        categoryFilter: String?,
        onResult: (List<AcademyAnnouncement>) -> Unit,
        onError: (String) -> Unit
    ) {
        collection.orderBy("timestamp", Query.Direction.DESCENDING)
            .get()
            .addOnSuccessListener { snapshot ->
                val list = snapshot.documents.map { doc ->
                    AcademyAnnouncement(
                        id = doc.id,
                        title = doc.getString("title") ?: "",
                        category = doc.getString("category") ?: "",
                        message = doc.getString("message") ?: "",
                        targetGroup = doc.getString("targetGroup") ?: "ALL",
                        effectiveDate = doc.getString("effectiveDate") ?: "",
                        timestamp = doc.getLong("timestamp") ?: 0L
                    )
                }
                onResult(list)
            }
            .addOnFailureListener { onError(it.message ?: "Failed to load") }
    }

    fun deleteAnnouncement(
        announcementId: String,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        collection.document(announcementId).delete()
            .addOnSuccessListener { onSuccess() }
            .addOnFailureListener { onError(it.message ?: "Failed to delete") }
    }
}
