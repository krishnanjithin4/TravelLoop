package com.example.travelloop.domain.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
enum class PassengerStatus {
    @SerialName("REQUESTED") REQUESTED,
    @SerialName("JOINED") JOINED,
    @SerialName("BOARDED") BOARDED,
    @SerialName("LEFT") LEFT,
    @SerialName("CANCELLED") CANCELLED
}

@Serializable
data class Passenger(
    @SerialName("id") val id: String? = null,
    @SerialName("post_id") val postId: String,
    @SerialName("user_id") val userId: String,
    @SerialName("status") val status: PassengerStatus = PassengerStatus.REQUESTED,
    @SerialName("pickup_point") val pickupPoint: String? = null,
    @SerialName("drop_point") val dropPoint: String? = null,
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("full_name") val fullName: String? = null, // Joined from profiles
    @SerialName("gender") val gender: String? = null
)
