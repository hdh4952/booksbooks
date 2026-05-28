package com.example.booksbooks.data.remote.dto

import com.google.gson.annotations.SerializedName

data class WeatherResponse(
    @SerializedName("name") val name: String? = null,
    @SerializedName("weather") val weather: List<WeatherInfo>? = null,
    @SerializedName("main") val main: MainInfo? = null
)

data class WeatherInfo(
    @SerializedName("id") val id: Int? = null,
    @SerializedName("main") val main: String? = null,
    @SerializedName("description") val description: String? = null,
    @SerializedName("icon") val icon: String? = null
)

data class MainInfo(
    @SerializedName("temp") val temp: Double? = null,
    @SerializedName("feels_like") val feelsLike: Double? = null,
    @SerializedName("humidity") val humidity: Int? = null
)
