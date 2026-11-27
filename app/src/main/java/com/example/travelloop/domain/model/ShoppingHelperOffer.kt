package com.example.travelloop.domain.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class ShoppingHelperOffer(
    @SerialName("id") val id: String? = null,
    @SerialName("request_id") val requestId: String,
    @SerialName("helper_id") val helperId: String,
    @SerialName("status") val status: String = "PENDING", // PENDING, ACCEPTED, DECLINED, CANCELLED
    @SerialName("expected_shopping_time") val expectedShoppingTime: String? = null,
    @SerialName("expected_delivery_time") val expectedDeliveryTime: String? = null,
    @SerialName("notes") val notes: String? = null,
    @SerialName("requested_contribution") val requestedContribution: Double? = 0.0,
    @SerialName("created_at") val createdAt: String? = null,

    // UI Convenience fields
    val helperName: String? = null,
    val helperAvatar: String? = null,
    val helperRating: Double? = null
)
