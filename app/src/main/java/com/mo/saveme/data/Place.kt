package com.mo.saveme.data

data class Place(
    val id: String,
    val name: String,
    val lat: Double,
    val lon: Double,
    val address: String?,
    val phone: String?,
    val distanceMeters: Double
)

data class SearchResult(
    val places: List<Place> = emptyList(),
    val serviceId: String = "",
    val fromCache: Boolean = false,
    val offline: Boolean = false,
    val source: String = "osm",
    val error: String? = null
)
