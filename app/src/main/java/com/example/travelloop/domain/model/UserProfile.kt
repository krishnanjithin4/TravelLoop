package com.example.travelloop.domain.model

import kotlinx.serialization.Serializable

@Serializable
data class UserProfile(
    val id: String,
    val username: String? = null,
    val full_name: String? = null,
    val avatar_url: String? = null,
    val gender: String? = null,
    val bio: String? = null,
    val vehicle_details: String? = null,
    val languages: String? = null,
    val dob: String? = null,
    val phone: String? = null,
    val home_address: String? = null,
    val home_lat: Double? = null,
    val home_lng: Double? = null,
    val office_address: String? = null,
    val office_lat: Double? = null,
    val office_lng: Double? = null,
    val created_at: String? = null
)
