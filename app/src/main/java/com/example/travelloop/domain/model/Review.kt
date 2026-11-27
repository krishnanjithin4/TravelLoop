package com.example.travelloop.domain.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
enum class ReviewedRole {
    @SerialName("DRIVER") DRIVER,
    @SerialName("PASSENGER") PASSENGER
}

@Serializable
data class MemberReview(
    @SerialName("id") val id: String? = null,
    @SerialName("reviewer_id") val reviewerId: String,
    @SerialName("reviewee_id") val revieweeId: String,
    @SerialName("journey_id") val journeyId: String,
    @SerialName("reviewed_role") val reviewedRole: ReviewedRole,
    @SerialName("rating") val rating: Double,
    @SerialName("behavior_score") val behaviorScore: Int? = 5,
    @SerialName("punctuality_score") val punctualityScore: Int? = 5,
    @SerialName("cleanliness_score") val cleanlinessScore: Int? = 5,
    @SerialName("comment") val comment: String? = null,
    @SerialName("created_at") val createdAt: String? = null,
    
    @SerialName("reviewer_name") val reviewerName: String? = null
)
