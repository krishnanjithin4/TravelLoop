package com.example.travelloop.ui.screens.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.travelloop.domain.model.Announcement
import com.example.travelloop.domain.model.Post
import com.example.travelloop.domain.model.PostCategory
import com.example.travelloop.domain.model.PostType
import com.example.travelloop.domain.repository.AuthRepository
import com.example.travelloop.domain.repository.PostRepository
import com.example.travelloop.domain.repository.ProfileRepository
import com.example.travelloop.data.location.LocationService
import com.google.android.gms.maps.model.LatLng
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch
import javax.inject.Inject

data class HomeState(
    val userName: String = "Traveler",
    val currentLocationName: String = "Locating...",
    val currentLatLng: LatLng? = null,
    val nearbyTrips: List<Post> = emptyList(),
    val isLoading: Boolean = false,
    val isLocating: Boolean = false,
    val locationError: String? = null
)

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val profileRepository: ProfileRepository,
    private val postRepository: PostRepository,
    private val locationService: LocationService
) : ViewModel() {

    private val _state = MutableStateFlow(HomeState())
    val state = _state.asStateFlow()

    init {
        loadHomeData()
        refreshLocation()
    }

    fun refreshLocation() {
        viewModelScope.launch {
            _state.value = _state.value.copy(isLocating = true, locationError = null)
            val location = locationService.getCurrentLocation()
            if (location != null) {
                val latLng = LatLng(location.latitude, location.longitude)
                val readableName = locationService.getReadableLocationName(latLng)
                _state.value = _state.value.copy(
                    currentLocationName = readableName,
                    currentLatLng = latLng,
                    isLocating = false
                )
                loadHomeData()
            } else {
                _state.value = _state.value.copy(
                    isLocating = false,
                    locationError = "Location unavailable",
                    currentLocationName = "Choose location"
                )
            }
        }
    }

    fun loadHomeData() {
        viewModelScope.launch {
            _state.value = _state.value.copy(isLoading = true)
            
            try {
                // 1. Fetch User Profile Name
                val user = authRepository.getCurrentUser() ?: authRepository.currentUser.firstOrNull()
                if (user != null) {
                    val profile = profileRepository.getProfile(user.id)
                    if (profile != null) {
                        _state.value = _state.value.copy(userName = profile.full_name?.split(" ")?.firstOrNull() ?: "Traveler")
                    }
                }

                // 2. Fetch Active/Upcoming Posts
                val posts = postRepository.getPosts()
                
                // Prioritize active posts
                val activePosts = posts.filter { it.status != "Cancelled" && it.status != "Completed" }

                _state.value = _state.value.copy(
                    nearbyTrips = activePosts.take(10)
                )
            } catch (e: Exception) {
                _state.value = _state.value.copy(nearbyTrips = emptyList())
                e.printStackTrace()
            } finally {
                _state.value = _state.value.copy(isLoading = false)
            }
        }
    }

    fun logout() {
        viewModelScope.launch {
            authRepository.signOut()
        }
    }
}
