package com.example.travelloop.ui.screens.post

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.travelloop.domain.model.*
import com.example.travelloop.domain.repository.*
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed class PostDetailsState {
    object Loading : PostDetailsState()
    data class Success(
        val post: Post,
        val ownerProfile: UserProfile?,
        val currentUserId: String?,
        val requestStatus: RequestStatus? = null,
        val shoppingRequest: ShoppingRequest? = null,
        val userDistanceToStart: String? = null
    ) : PostDetailsState()
    data class Error(val message: String) : PostDetailsState()
}

sealed class JoinRequestActionState {
    object Idle : JoinRequestActionState()
    object Loading : JoinRequestActionState()
    object Success : JoinRequestActionState()
    data class Error(val message: String) : JoinRequestActionState()
}

@HiltViewModel
class PostDetailsViewModel @Inject constructor(
    private val postRepository: PostRepository,
    private val profileRepository: ProfileRepository,
    private val authRepository: AuthRepository,
    private val joinRequestRepository: JoinRequestRepository,
    private val shoppingRequestRepository: ShoppingRequestRepository,
    private val locationService: com.example.travelloop.data.location.LocationService,
    val directionsService: com.example.travelloop.data.location.DirectionsService
) : ViewModel() {

    private val _state = MutableStateFlow<PostDetailsState>(PostDetailsState.Loading)
    val state = _state.asStateFlow()

    private val _actionState = MutableStateFlow<JoinRequestActionState>(JoinRequestActionState.Idle)
    val actionState = _actionState.asStateFlow()

    fun fetchPost(postId: String) {
        viewModelScope.launch {
            _state.value = PostDetailsState.Loading
            try {
                val post = postRepository.getPostById(postId)
                if (post != null) {
                    val ownerProfile = profileRepository.getProfile(post.userId)
                    val currentUser = authRepository.getCurrentUser() ?: authRepository.currentUser.firstOrNull()
                    
                    var existingRequestStatus: RequestStatus? = null
                    var existingShoppingRequest: ShoppingRequest? = null
                    
                    if (currentUser != null) {
                        try {
                            if (post.type == PostType.SHOPPING) {
                                var foundReq = shoppingRequestRepository.getRequestForPostAndUser(postId, currentUser.id)
                                if (foundReq == null) {
                                    val sentList = shoppingRequestRepository.getSentRequests(currentUser.id).firstOrNull() ?: emptyList()
                                    foundReq = sentList.filter { it.postId == postId }.let { list ->
                                        list.firstOrNull { it.status.isActive }
                                            ?: list.maxByOrNull { it.createdAt ?: "" }
                                            ?: list.firstOrNull()
                                    }
                                }
                                if (foundReq == null) {
                                    val helpingList = shoppingRequestRepository.getHelpingRequests(currentUser.id).firstOrNull() ?: emptyList()
                                    foundReq = helpingList.find { it.postId == postId || it.id == postId }
                                }
                                existingShoppingRequest = foundReq
                            } else {
                                val requests = joinRequestRepository.getSentRequests(currentUser.id).firstOrNull() ?: emptyList()
                                existingRequestStatus = requests.find { it.postId == postId }?.status
                            }
                        } catch (e: Exception) {
                            e.printStackTrace()
                        }
                    }

                    var userDistanceToStart: String? = null
                    try {
                        val currLocation = locationService.getCurrentLocation()
                        if (currLocation != null && post.travelDetails?.originLat != null && post.travelDetails.originLng != null) {
                            val route = directionsService.getRoute(
                                com.google.android.gms.maps.model.LatLng(currLocation.latitude, currLocation.longitude),
                                com.google.android.gms.maps.model.LatLng(post.travelDetails.originLat, post.travelDetails.originLng)
                            )
                            if (route != null) {
                                val km = route.distanceMeters / 1000.0
                                val distText = if (km < 10) String.format(java.util.Locale.getDefault(), "%.1f km", km) else "${km.toInt()} km"
                                val mins = route.durationSeconds / 60
                                val durText = if (mins < 60) "≈ $mins min" else "${mins / 60} hr ${mins % 60} min"
                                userDistanceToStart = "$distText ($durText)"
                            }
                        }
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }

                    // Deduct accepted join request seats from initial total capacity
                    val acceptedRequests = try {
                        joinRequestRepository.getReceivedRequests(post.userId).firstOrNull()?.filter { it.postId == postId && it.status == RequestStatus.ACCEPTED } ?: emptyList()
                    } catch (e: Exception) {
                        emptyList()
                    }

                    val acceptedSeats = acceptedRequests.sumOf { it.seatsRequested }
                    val initialTotal = post.travelDetails?.seatsCount ?: post.rawSeatsAvailable ?: 5
                    val actualAvailable = (initialTotal - acceptedSeats).coerceAtLeast(0)

                    val adjustedPost = post.copy(
                        rawSeatsAvailable = actualAvailable
                    )

                    _state.value = PostDetailsState.Success(
                        post = adjustedPost,
                        ownerProfile = ownerProfile,
                        currentUserId = currentUser?.id,
                        requestStatus = existingRequestStatus,
                        shoppingRequest = existingShoppingRequest,
                        userDistanceToStart = userDistanceToStart
                    )
                } else {
                    _state.value = PostDetailsState.Error("Post not found")
                }
            } catch (e: Exception) {
                _state.value = PostDetailsState.Error(e.localizedMessage ?: "Failed to fetch post")
            }
        }
    }

    fun cancelPost(postId: String) {
        viewModelScope.launch {
            _actionState.value = JoinRequestActionState.Loading
            try {
                val currentState = _state.value as? PostDetailsState.Success ?: return@launch
                val updatedPost = currentState.post.copy(status = "Cancelled")
                postRepository.updatePost(updatedPost)
                _actionState.value = JoinRequestActionState.Success
                fetchPost(postId)
            } catch (e: Exception) {
                _actionState.value = JoinRequestActionState.Error(e.localizedMessage ?: "Failed to cancel post")
            }
        }
    }

    fun deletePost(postId: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            _actionState.value = JoinRequestActionState.Loading
            try {
                postRepository.deletePost(postId)
                _actionState.value = JoinRequestActionState.Success
                onSuccess()
            } catch (e: Exception) {
                _actionState.value = JoinRequestActionState.Error(e.localizedMessage ?: "Failed to delete post")
            }
        }
    }

    fun updatePost(post: Post) {
        viewModelScope.launch {
            _actionState.value = JoinRequestActionState.Loading
            try {
                postRepository.updatePost(post)
                _actionState.value = JoinRequestActionState.Success
                fetchPost(post.id!!)
            } catch (e: Exception) {
                _actionState.value = JoinRequestActionState.Error(e.localizedMessage ?: "Failed to update post")
            }
        }
    }

    fun requestToJoin(postId: String, ownerId: String) {
        viewModelScope.launch {
            val currentState = _state.value as? PostDetailsState.Success ?: return@launch
            val currentUserId = currentState.currentUserId ?: return@launch
            
            _actionState.value = JoinRequestActionState.Loading
            try {
                val request = JoinRequest(
                    postId = postId,
                    senderId = currentUserId,
                    ownerId = ownerId,
                    seatsRequested = 1,
                    status = RequestStatus.PENDING
                )
                joinRequestRepository.createRequest(request)
                _actionState.value = JoinRequestActionState.Success
                // Refresh to show pending state
                fetchPost(postId)
            } catch (e: Exception) {
                _actionState.value = JoinRequestActionState.Error(e.localizedMessage ?: "Failed to request join")
            }
        }
    }

    fun requestShoppingHelp(request: ShoppingRequest) {
        viewModelScope.launch {
            _actionState.value = JoinRequestActionState.Loading
            try {
                val currentState = _state.value as? PostDetailsState.Success
                val userId = currentState?.currentUserId 
                    ?: authRepository.getCurrentUser()?.id 
                    ?: authRepository.currentUser.firstOrNull()?.id 
                    ?: ""

                // Security Check: Requester cannot request on their own post
                if (currentState?.post?.userId == userId) {
                    _actionState.value = JoinRequestActionState.Error("You cannot request shopping help on your own post.")
                    return@launch
                }

                val fullRequest = request.copy(
                    requesterId = userId,
                    status = ShoppingRequestStatus.OPEN
                )

                val newRequestId = shoppingRequestRepository.createRequest(fullRequest)
                val createdRequest = fullRequest.copy(id = newRequestId)

                if (currentState != null) {
                    _state.value = currentState.copy(
                        shoppingRequest = createdRequest
                    )
                }

                _actionState.value = JoinRequestActionState.Success
                if (createdRequest.postId != null) {
                    val updatedState = _state.value as? PostDetailsState.Success
                    if (updatedState != null) {
                        _state.value = updatedState.copy(shoppingRequest = createdRequest)
                    }
                    // Fetch in background without overriding loading state
                    viewModelScope.launch {
                        val refreshed = shoppingRequestRepository.getRequestForPostAndUser(createdRequest.postId, userId)
                        val currState = _state.value as? PostDetailsState.Success
                        if (currState != null && refreshed != null) {
                            _state.value = currState.copy(shoppingRequest = refreshed)
                        }
                    }
                }
            } catch (e: Exception) {
                _actionState.value = JoinRequestActionState.Error(e.localizedMessage ?: "Failed to send shopping request")
            }
        }
    }

    fun withdrawShoppingRequest(requestId: String, postId: String) {
        viewModelScope.launch {
            try {
                shoppingRequestRepository.withdrawRequest(requestId)
                fetchPost(postId)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun confirmShoppingAssignment(requestId: String, postId: String) {
        viewModelScope.launch {
            try {
                val currentState = _state.value as? PostDetailsState.Success
                val userId = currentState?.currentUserId ?: return@launch
                val updatedReq = shoppingRequestRepository.confirmShoppingAssignment(requestId, userId)
                if (currentState != null && updatedReq != null) {
                    _state.value = currentState.copy(shoppingRequest = updatedReq)
                }
                fetchPost(postId)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun submitTeaAmountProposal(requestId: String, amount: Double, note: String?, status: String, postId: String) {
        viewModelScope.launch {
            try {
                val currentState = _state.value as? PostDetailsState.Success
                val userId = currentState?.currentUserId ?: return@launch
                shoppingRequestRepository.submitTeaAmountProposal(requestId, userId, amount, note, status)
                fetchPost(postId)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun updateShoppingRequestStatus(requestId: String, status: ShoppingRequestStatus) {
        viewModelScope.launch {
            try {
                shoppingRequestRepository.updateRequestStatus(requestId, status)
                val currentState = _state.value as? PostDetailsState.Success
                if (currentState != null) {
                    fetchPost(currentState.post.id!!)
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }
}
