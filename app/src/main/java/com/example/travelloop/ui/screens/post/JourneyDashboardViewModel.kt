package com.example.travelloop.ui.screens.post

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.travelloop.domain.model.*
import com.example.travelloop.domain.repository.*
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class PassengerRequestInfo(
    val requestId: String,
    val senderId: String,
    val passengerName: String,
    val passengerPhone: String?,
    val seatsRequested: Int,
    val status: RequestStatus,
    val message: String?
)

sealed class JourneyDashboardState {
    object Loading : JourneyDashboardState()
    data class Success(
        val journey: Journey,
        val post: Post,
        val requests: List<PassengerRequestInfo>
    ) : JourneyDashboardState()
    data class Error(val message: String) : JourneyDashboardState()
}

@HiltViewModel
class JourneyDashboardViewModel @Inject constructor(
    private val journeyRepository: JourneyRepository,
    private val passengerRepository: PassengerRepository,
    private val postRepository: PostRepository,
    private val joinRequestRepository: JoinRequestRepository,
    private val profileRepository: ProfileRepository
) : ViewModel() {

    private val _state = MutableStateFlow<JourneyDashboardState>(JourneyDashboardState.Loading)
    val state = _state.asStateFlow()

    fun fetchJourney(journeyId: String) {
        viewModelScope.launch {
            _state.value = JourneyDashboardState.Loading
            try {
                val post = postRepository.getPostById(journeyId)
                if (post != null) {
                    val statusEnum = when (post.status) {
                        "In Progress" -> JourneyStatus.STARTED
                        "Completed" -> JourneyStatus.COMPLETED
                        "Cancelled" -> JourneyStatus.CANCELLED
                        else -> JourneyStatus.SCHEDULED
                    }
                    val fallbackJourney = Journey(
                        id = post.id ?: journeyId,
                        postId = post.id ?: journeyId,
                        hostId = post.userId,
                        status = statusEnum,
                        startTime = post.scheduledTime
                    )

                    // Fetch passenger join requests received for this post
                    val requestsInfo = try {
                        val rawRequests = joinRequestRepository.getReceivedRequests(post.userId).firstOrNull() ?: emptyList()
                        val postRequests = rawRequests.filter { it.postId == post.id }
                        postRequests.map { req ->
                            val profile = profileRepository.getProfile(req.senderId)
                            PassengerRequestInfo(
                                requestId = req.id ?: "",
                                senderId = req.senderId,
                                passengerName = profile?.full_name ?: "Passenger",
                                passengerPhone = profile?.phone,
                                seatsRequested = req.seatsRequested,
                                status = req.status,
                                message = req.message
                            )
                        }
                    } catch (e: Exception) {
                        emptyList()
                    }

                    // Calculate actual remaining seats after deducting accepted passenger requests
                    val acceptedSeats = requestsInfo.filter { it.status == RequestStatus.ACCEPTED }.sumOf { it.seatsRequested }
                    val initialTotal = post.travelDetails?.seatsCount ?: post.rawSeatsAvailable ?: 1
                    val actualAvailable = (initialTotal - acceptedSeats).coerceAtLeast(0)

                    val currentTravel = post.travelDetails ?: TravelDetails()
                    val updatedTravel = currentTravel.copy(seatsCount = actualAvailable)
                    val adjustedPost = post.copy(
                        rawSeatsAvailable = actualAvailable,
                        travelDetails = updatedTravel
                    )

                    _state.value = JourneyDashboardState.Success(
                        journey = fallbackJourney,
                        post = adjustedPost,
                        requests = requestsInfo
                    )
                } else {
                    _state.value = JourneyDashboardState.Error("Post/Journey not found")
                }
            } catch (e: Exception) {
                _state.value = JourneyDashboardState.Error(e.localizedMessage ?: "Failed to fetch journey details")
            }
        }
    }

    fun updateStatus(journeyId: String, status: JourneyStatus) {
        viewModelScope.launch {
            try {
                val post = postRepository.getPostById(journeyId)
                if (post != null) {
                    val statusStr = when (status) {
                        JourneyStatus.STARTED -> "In Progress"
                        JourneyStatus.COMPLETED -> "Completed"
                        JourneyStatus.CANCELLED -> "Cancelled"
                        else -> "Active"
                    }
                    postRepository.updatePost(post.copy(status = statusStr))
                }
                try {
                    journeyRepository.updateJourneyStatus(journeyId, status)
                } catch (e: Exception) {
                    e.printStackTrace()
                }
                fetchJourney(journeyId)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun updateRequestStatus(requestId: String, status: RequestStatus, journeyId: String) {
        viewModelScope.launch {
            try {
                // 1. Update request status in Supabase
                joinRequestRepository.updateRequestStatus(requestId, status)

                // 2. If approved/accepted, reduce available seats on the post
                if (status == RequestStatus.ACCEPTED) {
                    val request = joinRequestRepository.getRequestById(requestId)
                    val post = postRepository.getPostById(journeyId)
                    if (request != null && post != null) {
                        val currentSeats = post.seatsAvailable ?: 1
                        val newSeats = (currentSeats - request.seatsRequested).coerceAtLeast(0)
                        val currentTravel = post.travelDetails ?: TravelDetails()
                        val updatedTravel = currentTravel.copy(seatsCount = newSeats)
                        val updatedPost = post.copy(
                            rawSeatsAvailable = newSeats,
                            travelDetails = updatedTravel
                        )
                        postRepository.updatePost(updatedPost)
                        println("TravelLoop: Accepted request ${request.id}. Available seats updated to $newSeats.")
                    }
                }

                fetchJourney(journeyId)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }
}
