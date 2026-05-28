package com.example.booksbooks.data.repository

import android.content.Context
import com.example.booksbooks.BuildConfig
import com.example.booksbooks.data.local.AppDatabase
import com.example.booksbooks.data.local.Book
import com.example.booksbooks.data.local.BookDao
import com.example.booksbooks.data.remote.NetworkModule
import com.example.booksbooks.data.remote.dto.QuoteItem
import com.example.booksbooks.data.remote.dto.VolumeInfo
import com.example.booksbooks.data.remote.dto.WeatherResponse
import com.example.booksbooks.util.Result
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import retrofit2.HttpException

class BookRepository(private val dao: BookDao) {

    fun observeByStatus(status: String): Flow<List<Book>> = dao.getAllByStatus(status)

    fun observeAll(): Flow<List<Book>> = dao.getAll()

    suspend fun getById(id: Long): Book? = withContext(Dispatchers.IO) { dao.getById(id) }

    suspend fun insert(book: Book): Long = withContext(Dispatchers.IO) { dao.insert(book) }

    suspend fun update(book: Book) = withContext(Dispatchers.IO) { dao.update(book) }

    suspend fun delete(book: Book) = withContext(Dispatchers.IO) { dao.delete(book) }

    suspend fun countByStatus(status: String): Int =
        withContext(Dispatchers.IO) { dao.getCountByStatus(status) }

    suspend fun searchByIsbn(isbn: String): Result<VolumeInfo> = withContext(Dispatchers.IO) {
        runSearch(query = "isbn:$isbn", notFoundMsg = "해당 ISBN의 책을 찾을 수 없습니다")
    }

    suspend fun searchByQuery(query: String): Result<VolumeInfo> = withContext(Dispatchers.IO) {
        runSearch(query = query, notFoundMsg = "검색 결과가 없습니다")
    }

    private suspend fun runSearch(query: String, notFoundMsg: String): Result<VolumeInfo> {
        var lastError: Throwable? = null
        val key = BuildConfig.BOOKS_API_KEY.ifBlank { null }
        repeat(2) { attempt ->
            try {
                val resp = NetworkModule.googleBooksApi.searchByIsbn(query, key)
                val info = resp.items?.firstOrNull()?.volumeInfo
                return if (info == null) Result.Error(notFoundMsg) else Result.Success(info)
            } catch (e: HttpException) {
                lastError = e
                if (e.code() == 429 && attempt == 0) {
                    delay(1500L)
                } else {
                    val msg = when (e.code()) {
                        429 -> "Google Books 호출 한도 초과. 잠시 후 다시 시도해 주세요"
                        in 500..599 -> "Google Books 서버 오류 (${e.code()})"
                        else -> "네트워크 오류 (HTTP ${e.code()})"
                    }
                    return Result.Error(msg, e)
                }
            } catch (t: Throwable) {
                return Result.Error("네트워크 오류: ${t.localizedMessage ?: "알 수 없는 오류"}", t)
            }
        }
        return Result.Error("네트워크 오류: ${lastError?.localizedMessage ?: ""}", lastError)
    }

    suspend fun fetchWeather(city: String = "Busan"): Result<WeatherResponse> =
        withContext(Dispatchers.IO) {
            val key = BuildConfig.WEATHER_API_KEY
            if (key.isBlank()) return@withContext Result.Error("Weather API 키가 없습니다")
            try {
                val resp = NetworkModule.weatherApi.getCurrentWeather(city, key)
                Result.Success(resp)
            } catch (t: Throwable) {
                Result.Error("날씨를 가져오지 못했습니다: ${t.localizedMessage ?: ""}", t)
            }
        }

    suspend fun fetchTodayQuote(): Result<QuoteItem> = withContext(Dispatchers.IO) {
        try {
            val items = NetworkModule.quoteApi.getTodayQuote()
            val first = items.firstOrNull()
            if (first == null) Result.Error("명언을 받지 못했습니다")
            else Result.Success(first)
        } catch (t: Throwable) {
            Result.Error("명언을 가져오지 못했습니다: ${t.localizedMessage ?: ""}", t)
        }
    }

    companion object {
        @Volatile private var INSTANCE: BookRepository? = null
        fun get(context: Context): BookRepository {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: BookRepository(AppDatabase.get(context).bookDao())
                    .also { INSTANCE = it }
            }
        }
    }
}
