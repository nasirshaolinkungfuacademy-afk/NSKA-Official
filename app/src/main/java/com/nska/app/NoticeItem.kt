package com.nska.app.model

data class NoticeItem(
    val id: String = "",
    val category: String = "General",
    val title: String = "",
    val description: String = "",
    val publishedDate: String = "",
    val authorName: String = "",
    val updatedAt: Long = 0L
)
