package com.example.booksbooks.data.remote

import com.example.booksbooks.data.remote.dto.QuoteItem
import retrofit2.http.GET

interface QuoteApi {
    @GET("api/today")
    suspend fun getTodayQuote(): List<QuoteItem>
}
