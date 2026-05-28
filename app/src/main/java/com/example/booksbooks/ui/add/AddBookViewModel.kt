package com.example.booksbooks.ui.add

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.booksbooks.data.local.Book
import com.example.booksbooks.data.remote.dto.VolumeInfo
import com.example.booksbooks.data.repository.BookRepository
import com.example.booksbooks.util.Result
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

sealed class SearchUiState {
    object Idle : SearchUiState()
    object Loading : SearchUiState()
    data class Loaded(val isbn: String?, val info: VolumeInfo) : SearchUiState()
    data class Error(val message: String) : SearchUiState()
}

class AddBookViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = BookRepository.get(app)

    private val _state = MutableStateFlow<SearchUiState>(SearchUiState.Idle)
    val state: StateFlow<SearchUiState> = _state

    private val _selectedStatus = MutableStateFlow(Book.STATUS_READING)
    val selectedStatus: StateFlow<String> = _selectedStatus

    fun setStatus(status: String) { _selectedStatus.value = status }

    fun searchByIsbn(isbn: String) {
        if (isbn.isBlank()) return
        viewModelScope.launch {
            _state.value = SearchUiState.Loading
            _state.value = when (val r = repo.searchByIsbn(isbn)) {
                is Result.Success -> SearchUiState.Loaded(isbn, r.data)
                is Result.Error -> SearchUiState.Error(r.message)
                else -> SearchUiState.Idle
            }
        }
    }

    fun searchByQuery(query: String) {
        val trimmed = query.trim()
        if (trimmed.isBlank()) return
        val cleaned = trimmed.replace("-", "").replace(" ", "")
        if (cleaned.matches(Regex("\\d{10}|\\d{13}"))) {
            searchByIsbn(cleaned)
            return
        }
        viewModelScope.launch {
            _state.value = SearchUiState.Loading
            _state.value = when (val r = repo.searchByQuery(trimmed)) {
                is Result.Success -> SearchUiState.Loaded(null, r.data)
                is Result.Error -> SearchUiState.Error(r.message)
                else -> SearchUiState.Idle
            }
        }
    }

    suspend fun saveBook(): Long {
        val current = _state.value
        if (current !is SearchUiState.Loaded) return -1L
        val info = current.info
        val isbn = current.isbn ?: info.industryIdentifiers
            ?.firstOrNull { it.type == "ISBN_13" || it.type == "ISBN_10" }
            ?.identifier
        val now = System.currentTimeMillis()
        val status = _selectedStatus.value
        val book = Book(
            isbn = isbn,
            title = info.title ?: "(제목 없음)",
            author = info.authors?.joinToString(", ") ?: "",
            publisher = info.publisher,
            description = info.description,
            coverUrl = info.imageLinks?.thumbnail?.replace("http://", "https://"),
            pageCount = info.pageCount,
            status = status,
            startedAt = if (status == Book.STATUS_READING) now else null,
            finishedAt = if (status == Book.STATUS_FINISHED) now else null
        )
        return repo.insert(book)
    }

    fun reset() { _state.value = SearchUiState.Idle }
}
