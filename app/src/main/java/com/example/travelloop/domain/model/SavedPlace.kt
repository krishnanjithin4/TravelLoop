package com.example.travelloop.domain.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class SavedPlace(
    @SerialName("id") val id: String? = null,
    @SerialName("user_id") val userId: String,
    @SerialName("nickname") val nickname: String,
    @SerialName("address") val address: String,
    @SerialName("latitude") val latitude: Double,
    @SerialName("longitude") val longitude: Double,
    @SerialName("place_id") val placeId: String? = null,
    @SerialName("category") val category: String? = null, // Home, Office, Other
    @SerialName("created_at") val createdAt: String? = null
)
