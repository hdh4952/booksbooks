package com.example.booksbooks.ui.detail

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.booksbooks.data.local.Book
import com.example.booksbooks.data.repository.BookRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class BookDetailViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = BookRepository.get(app)

    private val _book = MutableStateFlow<Book?>(null)
    val book: StateFlow<Book?> = _book

    fun load(id: Long) {
        viewModelScope.launch { _book.value = repo.getById(id) }
    }

    fun save(updated: Book) {
        viewModelScope.launch {
            repo.update(updated)
            _book.value = updated
        }
    }

    suspend fun delete() {
        val current = _book.value ?: return
        repo.delete(current)
    }
}
