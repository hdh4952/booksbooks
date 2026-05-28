package com.example.booksbooks.data.remote

import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

object NetworkModule {
    private val client: OkHttpClient by lazy {
        val logger = HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BASIC
        }
        val ua = okhttp3.Interceptor { chain ->
            val req = chain.request().newBuilder()
                .header("User-Agent", "BooksBooks/1.0 (Android)")
                .header("Accept", "application/json")
                .build()
            chain.proceed(req)
        }
        OkHttpClient.Builder()
            .addInterceptor(ua)
            .addInterceptor(logger)
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .build()
    }

    private fun retrofit(baseUrl: String): Retrofit = Retrofit.Builder()
        .baseUrl(baseUrl)
        .client(client)
        .addConverterFactory(GsonConverterFactory.create())
        .build()

    val googleBooksApi: GoogleBooksApi by lazy {
        retrofit("https://www.googleapis.com/").create(GoogleBooksApi::class.java)
    }

    val weatherApi: WeatherApi by lazy {
        retrofit("https://api.openweathermap.org/").create(WeatherApi::class.java)
    }

    val quoteApi: QuoteApi by lazy {
        retrofit("https://zenquotes.io/").create(QuoteApi::class.java)
    }
}
