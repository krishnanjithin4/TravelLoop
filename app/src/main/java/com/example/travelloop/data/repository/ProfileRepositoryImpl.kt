package com.example.travelloop.data.repository

import com.example.travelloop.domain.model.UserProfile
import com.example.travelloop.domain.repository.ProfileRepository
import io.github.jan.supabase.postgrest.Postgrest
import javax.inject.Inject

class ProfileRepositoryImpl @Inject constructor(
    private val postgrest: Postgrest
) : ProfileRepository {

    override suspend fun getProfile(id: String): UserProfile? {
        return postgrest.from("profiles").select {
            filter {
                eq("id", id)
            }
        }.decodeSingleOrNull<UserProfile>()
    }

    override suspend fun updateProfile(profile: UserProfile) {
        postgrest.from("profiles").upsert(profile)
    }
}
