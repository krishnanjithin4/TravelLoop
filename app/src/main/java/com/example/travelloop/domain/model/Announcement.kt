package com.example.travelloop.domain.model

import kotlinx.serialization.Serializable

@Serializable
data class Announcement(
    val id: String,
    val category: String, // General, Traffic, etc.
    val title: String,
    val location: String,
    val time: String,
    val description: String,
    val imageUrl: String? = null
)
