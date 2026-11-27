package com.example.travelloop.data.repository

import com.example.travelloop.domain.repository.AuthRepository
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.auth.OtpType
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.auth.providers.builtin.OTP
import io.github.jan.supabase.auth.user.UserInfo
import io.github.jan.supabase.auth.status.SessionStatus
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class AuthRepositoryImpl @Inject constructor(
    private val auth: Auth
) : AuthRepository {

    override val currentUser: Flow<UserInfo?> = auth.sessionStatus.map { status ->
        when (status) {
            is SessionStatus.Authenticated -> status.session.user
            else -> null
        }
    }

    override fun getCurrentUser(): UserInfo? {
        return auth.currentSessionOrNull()?.user
    }

    override suspend fun signUp(identifier: String, mpin: String) {
        val email = if (identifier.contains("@")) identifier else "$identifier@travelloop.local"
        auth.signUpWith(Email) {
            this.email = email
            this.password = mpin
        }
    }

    override suspend fun signIn(identifier: String, mpin: String) {
        val email = if (identifier.contains("@")) identifier else "$identifier@travelloop.local"
        auth.signInWith(Email) {
            this.email = email
            this.password = mpin
        }
    }

    override suspend fun signOut() {
        auth.signOut()
    }

    override fun isUserLoggedIn(): Boolean {
        return auth.currentSessionOrNull() != null
    }

    override suspend fun signInWithPhone(phone: String) {
        auth.signInWith(OTP) {
            this.phone = phone
        }
    }

    override suspend fun verifyOtp(phone: String, code: String) {
        auth.verifyPhoneOtp(
            type = OtpType.Phone.SMS,
            phone = phone,
            token = code
        )
    }
}
