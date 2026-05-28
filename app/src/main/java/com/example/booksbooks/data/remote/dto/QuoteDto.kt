package com.example.booksbooks.data.remote.dto

import com.google.gson.annotations.SerializedName

data class QuoteItem(
    @SerializedName("q") val quote: String? = null,
    @SerializedName("a") val author: String? = null,
    @SerializedName("h") val html: String? = null
)
