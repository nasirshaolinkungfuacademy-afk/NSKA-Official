package com.nska.app

import com.google.firebase.firestore.FirebaseFirestore

object AnnouncementsRepository {

private val db: FirebaseFirestore
    get() = FirebaseFirestore.getInstance()

private val announcementsCollection
    get() = db.collection("announcements")

fun postAnnouncement(
    title: String,
    category: AnnouncementCategory,
    message: String,
    targetGroup: String,
    effectiveDate: String,
    onSuccess: () -> Unit,
    onError: (String) -> Unit
) {

    if (title.isBlank()) {
        onError("Please enter announcement title.")
        return
    }

    if (message.isBlank()) {
        onError("Please enter announcement message.")
        return
    }

    val announcement = hashMapOf(
        "title" to title.trim(),
        "category" to category.name,
        "message" to message.trim(),
        "targetGroup" to targetGroup.trim(),
        "effectiveDate" to effectiveDate.trim(),
        "timestamp" to System.currentTimeMillis()
    )

    announcementsCollection
        .add(announcement)
        .addOnSuccessListener {
            onSuccess()
        }
        .addOnFailureListener { exception ->
            onError(
                exception.message
                    ?: "Failed to publish announcement."
            )
        }
}

fun fetchAnnouncements(
    categoryFilter: AnnouncementCategory? = null,
    onResult: (List<AcademyAnnouncement>) -> Unit,
    onError: (String) -> Unit
) {

    announcementsCollection
        .get()
        .addOnSuccessListener { snapshot ->

            val announcements = snapshot.documents.map { document ->

                AcademyAnnouncement(
                    id = document.id,
                    title = document.getString("title") ?: "",
                    category = document.getString("category") ?: "",
                    message = document.getString("message") ?: "",
                    targetGroup = document.getString("targetGroup") ?: "ALL",
                    effectiveDate = document.getString("effectiveDate") ?: "",
                    timestamp = document.getLong("timestamp") ?: 0L
                )

            }.filter { announcement ->

                categoryFilter == null ||
                announcement.category == categoryFilter.name

            }.sortedByDescending { announcement ->
                announcement.timestamp
            }

            onResult(announcements)
        }
        .addOnFailureListener { exception ->

            onError(
                exception.message
                    ?: "Failed to load announcements."
            )
        }
}

fun deleteAnnouncement(
    announcementId: String,
    onSuccess: () -> Unit,
    onError: (String) -> Unit
) {

    if (announcementId.isBlank()) {
        onError("Invalid announcement ID.")
        return
    }

    announcementsCollection
        .document(announcementId)
        .delete()
        .addOnSuccessListener {
            onSuccess()
        }
        .addOnFailureListener { exception ->
            onError(
                exception.message
                    ?: "Failed to delete announcement."
            )
        }
}

}
