package com.example.travelloop.ui.screens.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.travelloop.domain.model.UserProfile
import com.example.travelloop.domain.repository.AuthRepository
import com.example.travelloop.domain.repository.ProfileRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.auth.status.SessionStatus
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed class ProfileState {
    object Idle : ProfileState()
    object Loading : ProfileState()
    object Success : ProfileState()
    data class Error(val message: String) : ProfileState()
}

@HiltViewModel
class ProfileSetupViewModel @Inject constructor(
    private val profileRepository: ProfileRepository,
    private val auth: Auth
) : ViewModel() {

    private val _profileState = MutableStateFlow<ProfileState>(ProfileState.Idle)
    val profileState = _profileState.asStateFlow()

    fun saveProfile(fullName: String, username: String, gender: String, vehicleDetails: String) {
        if (fullName.isBlank() || username.isBlank()) {
            _profileState.value = ProfileState.Error("Please fill all fields")
            return
        }

        viewModelScope.launch {
            _profileState.value = ProfileState.Loading
            
            // Wait for authentication session to be active
            val currentSession = auth.sessionStatus.filterIsInstance<SessionStatus.Authenticated>()
                .firstOrNull()?.session
            
            val userId = currentSession?.user?.id ?: auth.currentSessionOrNull()?.user?.id
            
            if (userId == null) {
                _profileState.value = ProfileState.Error("User not authenticated. Please log in again.")
                return@launch
            }

            try {
                val profile = UserProfile(
                    id = userId,
                    full_name = fullName,
                    username = username,
                    gender = gender,
                    vehicle_details = vehicleDetails
                )
                profileRepository.updateProfile(profile)
                _profileState.value = ProfileState.Success
            } catch (e: Exception) {
                _profileState.value = ProfileState.Error(e.localizedMessage ?: "Failed to save profile")
            }
        }
    }
}
