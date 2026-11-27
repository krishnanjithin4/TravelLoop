package com.example.travelloop.domain.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
enum class RequestStatus {
    @SerialName("PENDING") PENDING,
    @SerialName("ACCEPTED") ACCEPTED,
    @SerialName("DECLINED") DECLINED,
    @SerialName("CANCELLED") CANCELLED
}

@Serializable
data class JoinRequest(
    @SerialName("id") val id: String? = null,
    @SerialName("post_id") val postId: String,
    @SerialName("sender_id") val senderId: String,
    @SerialName("owner_id") val ownerId: String,
    @SerialName("seats_requested") val seatsRequested: Int = 1,
    @SerialName("status") val status: RequestStatus = RequestStatus.PENDING,
    @SerialName("message") val message: String? = null,
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("updated_at") val updatedAt: String? = null,
    
    // Optional fields for UI convenience (joined from other tables)
    @SerialName("sender_name") val senderName: String? = null,
    @SerialName("sender_phone") val senderPhone: String? = null,
    @SerialName("post_origin") val postOrigin: String? = null,
    @SerialName("post_destination") val postDestination: String? = null,
    @SerialName("scheduled_time") val scheduledTime: String? = null
)
