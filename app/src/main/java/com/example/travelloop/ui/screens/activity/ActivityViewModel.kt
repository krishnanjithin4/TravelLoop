package com.example.travelloop.ui.screens.activity

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.travelloop.domain.model.*
import com.example.travelloop.domain.repository.*
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ActivityState(
    val isLoading: Boolean = false,
    val requestsReceived: List<JoinRequest> = emptyList(),
    val requestsSent: List<JoinRequest> = emptyList(),
    val shoppingRequestsSent: List<ShoppingRequest> = emptyList(),
    val shoppingRequestsHelping: List<ShoppingRequest> = emptyList(),
    val journeys: List<Journey> = emptyList(),
    val hiddenItems: Set<String> = emptySet()
)

@HiltViewModel
class ActivityViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val joinRequestRepository: JoinRequestRepository,
    private val journeyRepository: JourneyRepository,
    private val postRepository: PostRepository,
    private val profileRepository: ProfileRepository,
    private val shoppingRequestRepository: ShoppingRequestRepository,
    private val auth: io.github.jan.supabase.auth.Auth
) : ViewModel() {

    private val _state = MutableStateFlow(ActivityState())
    val state = _state.asStateFlow()

    init {
        observeActivity()
    }

    fun observeActivity() {
        viewModelScope.launch {
            _state.value = _state.value.copy(isLoading = true)
            try {
                val userId = auth.currentSessionOrNull()?.user?.id 
                    ?: authRepository.getCurrentUser()?.id 
                    ?: authRepository.currentUser.filterNotNull().first().id

                println("TravelLoop: Activity observing requests for userId = $userId")

                // Fetch received requests safely
                val received = try {
                    joinRequestRepository.getReceivedRequests(userId).firstOrNull() ?: emptyList()
                } catch (e: Exception) {
                    println("TravelLoop: Activity received requests error: ${e.message}")
                    emptyList()
                }

                // Fetch sent requests safely
                val sent = try {
                    joinRequestRepository.getSentRequests(userId).firstOrNull() ?: emptyList()
                } catch (e: Exception) {
                    println("TravelLoop: Activity sent requests error: ${e.message}")
                    emptyList()
                }

                // Fetch journeys safely
                val journeys = try {
                    journeyRepository.getJourneys(userId).firstOrNull() ?: emptyList()
                } catch (e: Exception) {
                    emptyList()
                }

                val shopSent = try {
                    shoppingRequestRepository.getSentRequests(userId).firstOrNull() ?: emptyList()
                } catch (e: Exception) {
                    emptyList()
                }

                val shopHelping = try {
                    shoppingRequestRepository.getHelpingRequests(userId).firstOrNull() ?: emptyList()
                } catch (e: Exception) {
                    emptyList()
                }

                println("TravelLoop: Activity loaded ${received.size} received, ${sent.size} sent requests, ${shopSent.size} shopSent, ${shopHelping.size} shopHelping")

                val enrichedReceived = received.map { req ->
                    val post = postRepository.getPostById(req.postId)
                    val profile = profileRepository.getProfile(req.senderId)
                    req.copy(
                        senderName = profile?.full_name ?: profile?.username ?: "Passenger",
                        senderPhone = profile?.phone,
                        postOrigin = post?.origin ?: "Origin",
                        postDestination = post?.destination ?: "Destination",
                        scheduledTime = post?.scheduledTime ?: "Today"
                    )
                }

                val enrichedSent = sent.map { req ->
                    val post = postRepository.getPostById(req.postId)
                    val profile = profileRepository.getProfile(req.ownerId)
                    req.copy(
                        senderName = profile?.full_name ?: profile?.username ?: "Host",
                        senderPhone = profile?.phone,
                        postOrigin = post?.origin ?: "Origin",
                        postDestination = post?.destination ?: "Destination",
                        scheduledTime = post?.scheduledTime ?: "Today"
                    )
                }

                _state.value = ActivityState(
                    requestsReceived = enrichedReceived,
                    requestsSent = enrichedSent,
                    shoppingRequestsSent = shopSent,
                    shoppingRequestsHelping = shopHelping,
                    journeys = journeys,
                    isLoading = false,
                    hiddenItems = _state.value.hiddenItems
                )
            } catch (e: Exception) {
                println("TravelLoop: Activity observe error: ${e.message}")
                _state.value = _state.value.copy(isLoading = false)
                e.printStackTrace()
            }
        }
    }

    fun acceptRequest(request: JoinRequest) {
        viewModelScope.launch {
            try {
                joinRequestRepository.updateRequestStatus(request.id!!, RequestStatus.ACCEPTED)

                // Atomic seat count reduction
                val post = postRepository.getPostById(request.postId)
                if (post != null) {
                    val currentSeats = post.seatsAvailable ?: 1
                    val newSeats = (currentSeats - request.seatsRequested).coerceAtLeast(0)
                    val currentTravel = post.travelDetails ?: TravelDetails()
                    val updatedTravel = currentTravel.copy(seatsCount = newSeats)
                    val updatedPost = post.copy(
                        rawSeatsAvailable = newSeats,
                        travelDetails = updatedTravel
                    )
                    postRepository.updatePost(updatedPost)
                }
                observeActivity()
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun declineRequest(request: JoinRequest) {
        viewModelScope.launch {
            try {
                joinRequestRepository.updateRequestStatus(request.id!!, RequestStatus.DECLINED)
                observeActivity()
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun hideItem(itemId: String) {
        _state.value = _state.value.copy(
            hiddenItems = _state.value.hiddenItems + itemId
        )
    }

    fun undoHide(itemId: String) {
        _state.value = _state.value.copy(
            hiddenItems = _state.value.hiddenItems - itemId
        )
    }
}
