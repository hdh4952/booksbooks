package com.example.booksbooks.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "books")
data class Book(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val isbn: String?,
    val title: String,
    val author: String,
    val publisher: String?,
    val description: String?,
    val coverUrl: String?,
    val pageCount: Int?,
    val status: String,
    val rating: Float = 0f,
    val memo: String = "",
    val currentPage: Int = 0,
    val startedAt: Long? = null,
    val finishedAt: Long? = null,
    val createdAt: Long = System.currentTimeMillis()
) {
    companion object {
        const val STATUS_READING = "READING"
        const val STATUS_FINISHED = "FINISHED"
        const val STATUS_WISHLIST = "WISHLIST"
    }
}
