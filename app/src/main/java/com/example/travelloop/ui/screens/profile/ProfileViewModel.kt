package com.example.travelloop.ui.screens.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.travelloop.domain.model.*
import com.example.travelloop.domain.repository.ProfileRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.postgrest.Postgrest
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ProfileStatsData(
    val activePostsCount: Int = 0,
    val connectionsCount: Int = 0,
    val savedAlertsCount: Int = 0,
    val driverRating: Double? = null,
    val driverReviewCount: Int = 0,
    val driverCompletedJourneys: Int = 0,
    val driverCancellations: Int = 0,
    val passengerRating: Double? = null,
    val passengerReviewCount: Int = 0,
    val passengerCompletedTrips: Int = 0,
    val passengerCancellations: Int = 0
)

@HiltViewModel
class ProfileViewModel @Inject constructor(
    private val profileRepository: ProfileRepository,
    private val auth: Auth,
    private val postgrest: Postgrest
) : ViewModel() {

    private val _profile = MutableStateFlow<UserProfile?>(null)
    val profile = _profile.asStateFlow()

    private val _savedPlaces = MutableStateFlow<List<SavedPlace>>(emptyList())
    val savedPlaces = _savedPlaces.asStateFlow()

    private val _stats = MutableStateFlow(ProfileStatsData())
    val stats = _stats.asStateFlow()

    init {
        fetchProfile()
        fetchSavedPlaces()
        fetchStats()
    }

    private fun fetchProfile() {
        val userId = auth.currentSessionOrNull()?.user?.id ?: return
        viewModelScope.launch {
            try {
                val userProfile = profileRepository.getProfile(userId)
                _profile.value = userProfile
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun fetchSavedPlaces() {
        val userId = auth.currentSessionOrNull()?.user?.id ?: return
        viewModelScope.launch {
            try {
                val places = postgrest.from("saved_places").select {
                    filter { eq("user_id", userId) }
                }.decodeList<SavedPlace>()
                _savedPlaces.value = places
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun fetchStats() {
        val userId = auth.currentSessionOrNull()?.user?.id ?: return
        viewModelScope.launch {
            try {
                val posts = try {
                    postgrest.from("posts").select {
                        filter { eq("user_id", userId) }
                    }.decodeList<Post>()
                } catch (e: Exception) { emptyList() }

                val activeCount = posts.count { it.status == "Active" || it.status == "In Progress" }
                val driverCompleted = posts.count { it.status == "Completed" }
                val driverCancelled = posts.count { it.status == "Cancelled" }

                val requests = try {
                    postgrest.from("join_requests").select {
                        filter { eq("sender_id", userId) }
                    }.decodeList<JoinRequest>()
                } catch (e: Exception) { emptyList() }

                val passengerCompleted = requests.count { it.status == RequestStatus.ACCEPTED }
                val passengerCancelled = requests.count { it.status == RequestStatus.DECLINED }

                val reviews = try {
                    postgrest.from("member_reviews").select {
                        filter { eq("reviewee_id", userId) }
                    }.decodeList<MemberReview>()
                } catch (e: Exception) { emptyList() }

                val driverReviews = reviews.filter { it.reviewedRole == ReviewedRole.DRIVER }
                val passengerReviews = reviews.filter { it.reviewedRole == ReviewedRole.PASSENGER }

                val avgDriverRating = if (driverReviews.isNotEmpty()) driverReviews.map { it.rating }.average() else null
                val avgPassengerRating = if (passengerReviews.isNotEmpty()) passengerReviews.map { it.rating }.average() else null

                _stats.value = ProfileStatsData(
                    activePostsCount = activeCount,
                    connectionsCount = passengerCompleted + driverCompleted,
                    savedAlertsCount = _savedPlaces.value.size,
                    driverRating = avgDriverRating,
                    driverReviewCount = driverReviews.size,
                    driverCompletedJourneys = driverCompleted,
                    driverCancellations = driverCancelled,
                    passengerRating = avgPassengerRating,
                    passengerReviewCount = passengerReviews.size,
                    passengerCompletedTrips = passengerCompleted,
                    passengerCancellations = passengerCancelled
                )
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun logout(onSuccess: () -> Unit) {
        viewModelScope.launch {
            try {
                auth.signOut()
                onSuccess()
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun deleteAccount(onSuccess: () -> Unit) {
        val userId = auth.currentSessionOrNull()?.user?.id ?: return
        viewModelScope.launch {
            try {
                postgrest.from("profiles").delete {
                    filter { eq("id", userId) }
                }
                auth.signOut()
                onSuccess()
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun saveCurrentLocation(nickname: String, address: String, lat: Double, lng: Double) {
        val userId = auth.currentSessionOrNull()?.user?.id ?: return
        viewModelScope.launch {
            try {
                val place = SavedPlace(
                    userId = userId,
                    nickname = nickname,
                    address = address,
                    latitude = lat,
                    longitude = lng
                )
                postgrest.from("saved_places").insert(place)
                fetchSavedPlaces()
                fetchStats()
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun deleteSavedPlace(placeId: String) {
        viewModelScope.launch {
            try {
                postgrest.from("saved_places").delete {
                    filter {
                        eq("id", placeId)
                    }
                }
                fetchSavedPlaces()
                fetchStats()
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }
}
