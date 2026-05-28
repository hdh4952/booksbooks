package com.example.booksbooks.ui.main

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.booksbooks.data.local.Book
import com.example.booksbooks.data.repository.BookRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class Stats(val reading: Int, val finished: Int, val wishlist: Int)

class MainViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = BookRepository.get(app)

    val reading: StateFlow<List<Book>> = repo.observeByStatus(Book.STATUS_READING)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val finished: StateFlow<List<Book>> = repo.observeByStatus(Book.STATUS_FINISHED)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val wishlist: StateFlow<List<Book>> = repo.observeByStatus(Book.STATUS_WISHLIST)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _stats = MutableStateFlow(Stats(0, 0, 0))
    val stats: StateFlow<Stats> = _stats

    fun refreshStats() {
        viewModelScope.launch {
            val r = repo.countByStatus(Book.STATUS_READING)
            val f = repo.countByStatus(Book.STATUS_FINISHED)
            val w = repo.countByStatus(Book.STATUS_WISHLIST)
            _stats.value = Stats(r, f, w)
        }
    }
}
