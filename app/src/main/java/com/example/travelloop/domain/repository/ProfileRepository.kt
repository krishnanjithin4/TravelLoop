package com.example.travelloop.domain.repository

import com.example.travelloop.domain.model.UserProfile

interface ProfileRepository {
    suspend fun getProfile(id: String): UserProfile?
    suspend fun updateProfile(profile: UserProfile)
}
