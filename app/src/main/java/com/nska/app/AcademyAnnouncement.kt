package com.nska.app

data class AcademyAnnouncement(
val id: String = "",
val title: String = "",
val category: String = "",
val message: String = "",
val targetGroup: String = "ALL",
val effectiveDate: String = "",
val timestamp: Long = 0L
)
