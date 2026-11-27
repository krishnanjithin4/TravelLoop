package com.example.travelloop.domain.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
enum class JourneyStatus {
    @SerialName("SCHEDULED") SCHEDULED,
    @SerialName("STARTED") STARTED,
    @SerialName("APPROACHING_PICKUP") APPROACHING_PICKUP,
    @SerialName("REACHED_PICKUP") REACHED_PICKUP,
    @SerialName("EN_ROUTE") EN_ROUTE,
    @SerialName("APPROACHING_DESTINATION") APPROACHING_DESTINATION,
    @SerialName("COMPLETED") COMPLETED,
    @SerialName("CANCELLED") CANCELLED
}

@Serializable
data class Journey(
    @SerialName("id") val id: String? = null,
    @SerialName("post_id") val postId: String,
    @SerialName("host_id") val hostId: String,
    @SerialName("status") val status: JourneyStatus = JourneyStatus.SCHEDULED,
    @SerialName("start_time") val startTime: String? = null,
    @SerialName("completion_time") val completionTime: String? = null,
    @SerialName("current_lat") val currentLat: Double? = null,
    @SerialName("current_lng") val currentLng: Double? = null,
    @SerialName("last_location_update") val lastLocationUpdate: String? = null,
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("updated_at") val updatedAt: String? = null
)
