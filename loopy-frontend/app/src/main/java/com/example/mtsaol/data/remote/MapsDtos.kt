package com.example.mtsaol.data.remote

data class PlaceAutocompleteItemDto(
    val placeId: String? = null,
    val description: String? = null,
    val mainText: String? = null,
    val secondaryText: String? = null
)

data class ResolvedPlaceDto(
    val placeId: String? = null,
    val formattedAddress: String? = null,
    val latitude: Double = 0.0,
    val longitude: Double = 0.0
)

data class DistanceEstimateDto(
    val distanceMeters: Double = 0.0,
    val durationSeconds: Double = 0.0
)
