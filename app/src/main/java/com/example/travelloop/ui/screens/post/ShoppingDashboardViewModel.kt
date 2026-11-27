package com.example.travelloop.ui.screens.post

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.travelloop.domain.model.ShoppingRequest
import com.example.travelloop.domain.model.ShoppingRequestStatus
import com.example.travelloop.domain.repository.AuthRepository
import com.example.travelloop.domain.repository.PostRepository
import com.example.travelloop.domain.repository.ShoppingRequestRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ShoppingDashboardState(
    val requests: List<ShoppingRequest> = emptyList(),
    val acceptedCount: Int = 0,
    val maxRequests: Int = 1,
    val currentUserId: String? = null,
    val isPostOwner: Boolean = false,
    val isLoading: Boolean = false,
    val error: String? = null
)

@HiltViewModel
class ShoppingDashboardViewModel @Inject constructor(
    private val postRepository: PostRepository,
    private val shoppingRequestRepository: ShoppingRequestRepository,
    private val authRepository: AuthRepository
) : ViewModel() {

    private val _state = MutableStateFlow(ShoppingDashboardState())
    val state = _state.asStateFlow()
    private var currentPostId: String? = null

    fun loadDashboard(postId: String) {
        currentPostId = postId
        viewModelScope.launch {
            _state.value = _state.value.copy(isLoading = _state.value.requests.isEmpty())
            try {
                val currentUser = authRepository.getCurrentUser() ?: authRepository.currentUser.firstOrNull()
                val post = postRepository.getPostById(postId)
                val isOwner = currentUser != null && post != null && post.userId == currentUser.id

                if (post != null) {
                    if (!isOwner) {
                        _state.value = _state.value.copy(
                            currentUserId = currentUser?.id,
                            isPostOwner = false,
                            isLoading = false,
                            error = "Access Restricted: Only the host of this shopping trip can view and manage incoming requests."
                        )
                        return@launch
                    }

                    shoppingRequestRepository.getReceivedRequestsForPost(postId).collect { requests ->
                        val accepted = requests.count {
                            it.status == ShoppingRequestStatus.ACCEPTED ||
                            it.status == ShoppingRequestStatus.SHOPPING ||
                            it.status == ShoppingRequestStatus.READY_FOR_HANDOVER ||
                            it.status == ShoppingRequestStatus.DELIVERED ||
                            it.status == ShoppingRequestStatus.COMPLETED
                        }
                        _state.value = _state.value.copy(
                            requests = requests,
                            acceptedCount = accepted,
                            maxRequests = post.maxRequests ?: 1,
                            currentUserId = currentUser?.id,
                            isPostOwner = true,
                            isLoading = false,
                            error = null
                        )
                    }
                }
            } catch (e: Exception) {
                _state.value = _state.value.copy(error = e.localizedMessage, isLoading = false)
            }
        }
    }

    fun updateRequestStatus(requestId: String, status: ShoppingRequestStatus) {
        viewModelScope.launch {
            try {
                val currentUser = authRepository.getCurrentUser() ?: authRepository.currentUser.firstOrNull()
                val target = _state.value.requests.find { it.id == requestId }
                if (target == null) return@launch

                // Security check: Never allow requester to accept or update their own request
                if (target.requesterId == currentUser?.id) {
                    _state.value = _state.value.copy(error = "Requesters cannot accept or process their own requests.")
                    return@launch
                }

                // Security check: Only post owner / helper can change status
                if (!_state.value.isPostOwner) {
                    _state.value = _state.value.copy(error = "Only the post owner can manage incoming requests.")
                    return@launch
                }

                // Optimistically update status in state
                val updatedRequests = _state.value.requests.map {
                    if (it.id == requestId) it.copy(status = status) else it
                }
                val accepted = updatedRequests.count {
                    it.status == ShoppingRequestStatus.ACCEPTED ||
                    it.status == ShoppingRequestStatus.SHOPPING ||
                    it.status == ShoppingRequestStatus.READY_FOR_HANDOVER ||
                    it.status == ShoppingRequestStatus.DELIVERED ||
                    it.status == ShoppingRequestStatus.COMPLETED
                }
                _state.value = _state.value.copy(
                    requests = updatedRequests,
                    acceptedCount = accepted
                )

                shoppingRequestRepository.updateRequestStatus(requestId, status)
                currentPostId?.let { loadDashboard(it) }
            } catch (e: Exception) {
                e.printStackTrace()
                _state.value = _state.value.copy(error = e.localizedMessage)
            }
        }
    }

    fun updateActualAmount(requestId: String, amount: Double) {
        viewModelScope.launch {
            try {
                if (!_state.value.isPostOwner) return@launch
                shoppingRequestRepository.updateActualAmount(requestId, amount, null)
                shoppingRequestRepository.updateRequestStatus(requestId, ShoppingRequestStatus.READY_FOR_HANDOVER)
                currentPostId?.let { loadDashboard(it) }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }
}
