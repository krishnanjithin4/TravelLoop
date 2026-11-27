package com.example.travelloop.domain.repository

import io.github.jan.supabase.auth.user.UserInfo
import kotlinx.coroutines.flow.Flow

interface AuthRepository {
    val currentUser: Flow<UserInfo?>
    fun getCurrentUser(): UserInfo?
    suspend fun signUp(identifier: String, mpin: String)
    suspend fun signIn(identifier: String, mpin: String)
    suspend fun signOut()
    fun isUserLoggedIn(): Boolean
    suspend fun signInWithPhone(phone: String)
    suspend fun verifyOtp(phone: String, code: String)
}
