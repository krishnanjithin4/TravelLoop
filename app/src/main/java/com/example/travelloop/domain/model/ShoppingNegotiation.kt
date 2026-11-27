package com.example.travelloop.domain.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class ShoppingNegotiation(
    @SerialName("id") val id: String? = null,
    @SerialName("request_id") val requestId: String,
    @SerialName("sender_id") val senderId: String,
    @SerialName("proposed_amount") val proposedAmount: Double,
    @SerialName("note") val note: String? = null,
    @SerialName("status") val status: String = "PROPOSED", // PROPOSED, COUNTER_OFFERED, AGREED, DECLINED, WITHDRAWN
    @SerialName("created_at") val createdAt: String? = null,

    // UI Convenience fields
    val senderName: String? = null,
    val senderAvatar: String? = null,
    val isFromRequester: Boolean = false
)
