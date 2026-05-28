package com.example.booksbooks.data.remote.dto

import com.google.gson.annotations.SerializedName

data class GoogleBooksResponse(
    @SerializedName("totalItems") val totalItems: Int = 0,
    @SerializedName("items") val items: List<VolumeItem>? = null
)

data class VolumeItem(
    @SerializedName("id") val id: String? = null,
    @SerializedName("volumeInfo") val volumeInfo: VolumeInfo? = null
)

data class VolumeInfo(
    @SerializedName("title") val title: String? = null,
    @SerializedName("authors") val authors: List<String>? = null,
    @SerializedName("publisher") val publisher: String? = null,
    @SerializedName("description") val description: String? = null,
    @SerializedName("imageLinks") val imageLinks: ImageLinks? = null,
    @SerializedName("pageCount") val pageCount: Int? = null,
    @SerializedName("industryIdentifiers") val industryIdentifiers: List<IndustryIdentifier>? = null
)

data class ImageLinks(
    @SerializedName("thumbnail") val thumbnail: String? = null,
    @SerializedName("smallThumbnail") val smallThumbnail: String? = null
)

data class IndustryIdentifier(
    @SerializedName("type") val type: String? = null,
    @SerializedName("identifier") val identifier: String? = null
)
