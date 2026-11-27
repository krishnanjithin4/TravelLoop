package com.example.travelloop.ui.screens.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.travelloop.domain.model.UserProfile
import com.example.travelloop.domain.repository.ProfileRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.storage.storage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class EditProfileState(
    val profile: UserProfile? = null,
    val isLoading: Boolean = false,
    val isSaving: Boolean = false,
    val error: String? = null,
    val saveSuccess: Boolean = false
)

@HiltViewModel
class EditProfileViewModel @Inject constructor(
    private val profileRepository: ProfileRepository,
    private val auth: Auth,
    private val supabaseClient: io.github.jan.supabase.SupabaseClient
) : ViewModel() {

    private val _state = MutableStateFlow(EditProfileState())
    val state = _state.asStateFlow()

    init {
        loadProfile()
    }

    private fun loadProfile() {
        val userId = auth.currentSessionOrNull()?.user?.id ?: return
        viewModelScope.launch {
            _state.value = _state.value.copy(isLoading = true)
            try {
                val profile = profileRepository.getProfile(userId)
                _state.value = _state.value.copy(profile = profile, isLoading = false)
            } catch (e: Exception) {
                _state.value = _state.value.copy(error = e.localizedMessage, isLoading = false)
            }
        }
    }

    fun saveProfile(profile: UserProfile) {
        viewModelScope.launch {
            _state.value = _state.value.copy(isSaving = true)
            try {
                profileRepository.updateProfile(profile)
                _state.value = _state.value.copy(isSaving = false, saveSuccess = true)
            } catch (e: Exception) {
                _state.value = _state.value.copy(error = e.localizedMessage, isSaving = false)
            }
        }
    }

    fun uploadAvatarBitmap(context: android.content.Context, bitmap: android.graphics.Bitmap) {
        val userId = auth.currentSessionOrNull()?.user?.id ?: return
        viewModelScope.launch {
            _state.value = _state.value.copy(isSaving = true)
            try {
                val scaledBitmap = android.graphics.Bitmap.createScaledBitmap(bitmap, 512, 512, true)
                val stream = java.io.ByteArrayOutputStream()
                scaledBitmap.compress(android.graphics.Bitmap.CompressFormat.JPEG, 85, stream)
                val bytes = stream.toByteArray()

                val bucket = supabaseClient.storage.from("avatars")
                val fileName = "$userId/avatar_${System.currentTimeMillis()}.jpg"
                bucket.upload(path = fileName, data = bytes)

                val publicUrl = bucket.publicUrl(fileName)
                println("TravelLoop: Avatar uploaded to Supabase Storage -> $publicUrl")

                val current = _state.value.profile ?: profileRepository.getProfile(userId)
                val updated = (current ?: UserProfile(id = userId)).copy(avatar_url = publicUrl)

                profileRepository.updateProfile(updated)
                _state.value = _state.value.copy(profile = updated, isSaving = false, saveSuccess = true)
            } catch (e: Exception) {
                println("TravelLoop: Supabase Storage upload exception: ${e.message}")
                e.printStackTrace()
                try {
                    val scaledBitmap = android.graphics.Bitmap.createScaledBitmap(bitmap, 256, 256, true)
                    val stream = java.io.ByteArrayOutputStream()
                    scaledBitmap.compress(android.graphics.Bitmap.CompressFormat.JPEG, 75, stream)
                    val base64 = android.util.Base64.encodeToString(stream.toByteArray(), android.util.Base64.NO_WRAP)
                    val avatarUrl = "data:image/jpeg;base64,$base64"

                    val current = _state.value.profile ?: profileRepository.getProfile(userId)
                    val updated = (current ?: UserProfile(id = userId)).copy(avatar_url = avatarUrl)
                    profileRepository.updateProfile(updated)
                    _state.value = _state.value.copy(profile = updated, isSaving = false, saveSuccess = true)
                } catch (ex: Exception) {
                    _state.value = _state.value.copy(error = e.localizedMessage, isSaving = false)
                }
            }
        }
    }

    fun removeAvatar() {
        val userId = auth.currentSessionOrNull()?.user?.id ?: return
        viewModelScope.launch {
            _state.value = _state.value.copy(isSaving = true)
            try {
                val current = _state.value.profile ?: profileRepository.getProfile(userId)
                val updated = (current ?: UserProfile(id = userId)).copy(avatar_url = "")
                profileRepository.updateProfile(updated)
                _state.value = _state.value.copy(profile = updated, isSaving = false)
            } catch (e: Exception) {
                _state.value = _state.value.copy(error = e.localizedMessage, isSaving = false)
            }
        }
    }

    fun uploadAvatarUri(context: android.content.Context, uri: android.net.Uri) {
        viewModelScope.launch {
            _state.value = _state.value.copy(isSaving = true)
            try {
                val bitmap = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.P) {
                    android.graphics.ImageDecoder.decodeBitmap(android.graphics.ImageDecoder.createSource(context.contentResolver, uri))
                } else {
                    @Suppress("DEPRECATION")
                    android.provider.MediaStore.Images.Media.getBitmap(context.contentResolver, uri)
                }
                uploadAvatarBitmap(context, bitmap)
            } catch (e: Exception) {
                _state.value = _state.value.copy(error = e.localizedMessage, isSaving = false)
            }
        }
    }

    fun resetSuccess() {
        _state.value = _state.value.copy(saveSuccess = false)
    }
}
