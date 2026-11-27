package com.example.travelloop.domain.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class ShoppingReview(
    @SerialName("id") val id: String? = null,
    @SerialName("request_id") val requestId: String,
    @SerialName("reviewer_id") val reviewerId: String,
    @SerialName("reviewee_id") val revieweeId: String,
    @SerialName("role") val role: String, // 'HELPER' or 'REQUESTER'
    @SerialName("rating") val rating: Int,
    @SerialName("communication_rating") val communicationRating: Int? = 5,
    @SerialName("reliability_rating") val reliabilityRating: Int? = 5,
    @SerialName("punctuality_rating") val punctualityRating: Int? = 5,
    @SerialName("handling_rating") val handlingRating: Int? = 5,
    @SerialName("comment") val comment: String? = null,
    @SerialName("created_at") val createdAt: String? = null,

    val reviewerName: String? = null,
    val reviewerAvatar: String? = null
)
