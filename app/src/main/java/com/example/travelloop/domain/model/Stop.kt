package com.example.travelloop.domain.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class Stop(
    @SerialName("id") val id: String? = null,
    @SerialName("post_id") val postId: String = "",
    @SerialName("name") val name: String,
    @SerialName("order_index") val orderIndex: Int,
    @SerialName("arrival_time") val arrivalTime: String? = null,
    @SerialName("departure_time") val departureTime: String? = null,
    @SerialName("status") val status: String = "Upcoming", // Upcoming, Reached, Skipped
    @SerialName("is_completed") val isCompleted: Boolean = false
)
