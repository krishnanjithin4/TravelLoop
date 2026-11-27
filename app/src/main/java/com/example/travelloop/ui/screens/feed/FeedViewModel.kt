package com.example.travelloop.ui.screens.feed

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.travelloop.domain.model.Post
import com.example.travelloop.domain.model.PostCategory
import com.example.travelloop.domain.model.PostType
import com.example.travelloop.domain.model.TravelSubtype
import com.example.travelloop.domain.repository.PostRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import javax.inject.Inject

import com.example.travelloop.domain.model.ShoppingRequest
import com.example.travelloop.domain.repository.AuthRepository
import com.example.travelloop.domain.repository.ShoppingRequestRepository

data class FeedFilters(
    val type: PostType? = null,
    val subType: TravelSubtype? = null,
    val category: PostCategory? = null,
    val searchQuery: String = "",
    val sortBy: String = "Best Match",
    val selectedDateIndex: Int = 0,
    val originFilter: String = "",
    val destinationFilter: String = ""
)

sealed class FeedState {
    object Loading : FeedState()
    data class Success(
        val posts: List<Post>,
        val userShoppingRequests: Map<String, ShoppingRequest> = emptyMap()
    ) : FeedState()
    data class Error(val message: String) : FeedState()
}

@HiltViewModel
class FeedViewModel @Inject constructor(
    private val postRepository: PostRepository,
    private val shoppingRequestRepository: ShoppingRequestRepository,
    private val authRepository: AuthRepository,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val _filters = MutableStateFlow(FeedFilters(
        type = savedStateHandle.get<String>("postType")?.let {
            try { PostType.valueOf(it) } catch (e: Exception) { null }
        }
    ))
    val filters = _filters.asStateFlow()

    private val _state = MutableStateFlow<FeedState>(FeedState.Loading)
    val state = _state.asStateFlow()

    private val _searchQuery = MutableStateFlow("")

    init {
        setupSearchDebounce()
        
        // Observe postType changes from SavedStateHandle
        viewModelScope.launch {
            savedStateHandle.getStateFlow<String?>("postType", null).collect { typeStr ->
                val newType = typeStr?.let {
                    try { PostType.valueOf(it) } catch (e: Exception) { null }
                }
                if (_filters.value.type != newType) {
                    _filters.value = _filters.value.copy(type = newType)
                    fetchPosts()
                }
            }
        }
    }

    @OptIn(FlowPreview::class)
    private fun setupSearchDebounce() {
        viewModelScope.launch {
            _searchQuery
                .debounce(400)
                .distinctUntilChanged()
                .collect { query ->
                    _filters.value = _filters.value.copy(searchQuery = query)
                    fetchPosts()
                }
        }
    }

    fun onSearchQueryChange(query: String) {
        _searchQuery.value = query
    }

    fun setPostType(type: PostType?) {
        _filters.value = _filters.value.copy(type = type)
        fetchPosts()
    }
    
    fun setDateIndex(index: Int) {
        _filters.value = _filters.value.copy(selectedDateIndex = index)
        fetchPosts()
    }

    fun setSortBy(sort: String) {
        _filters.value = _filters.value.copy(sortBy = sort)
        fetchPosts()
    }

    fun applyRefinedFilters(origin: String, destination: String, date: String, timePref: String) {
        val cleanOrigin = if (origin == "Current location") "" else origin.trim()
        val cleanDest = if (destination == "Choose destination") "" else destination.trim()
        
        _filters.value = _filters.value.copy(
            originFilter = cleanOrigin,
            destinationFilter = cleanDest
        )
        fetchPosts()
    }

    fun fetchPosts() {
        viewModelScope.launch {
            _state.value = FeedState.Loading
            try {
                val currentFilters = _filters.value
                val posts = if (currentFilters.originFilter.isNotBlank() && currentFilters.destinationFilter.isNotBlank()) {
                    postRepository.searchPosts(currentFilters.originFilter, currentFilters.destinationFilter)
                } else {
                    postRepository.getPosts(
                        type = currentFilters.type,
                        subType = currentFilters.subType,
                        category = currentFilters.category,
                        searchQuery = currentFilters.searchQuery
                    )
                }
                
                val activePosts = posts.filter { it.status != "Cancelled" && it.status != "Completed" }

                // Strict Date Filtering
                val dateFilteredPosts = if (currentFilters.selectedDateIndex >= 0) {
                    val cal = Calendar.getInstance()
                    cal.add(Calendar.DAY_OF_YEAR, currentFilters.selectedDateIndex)
                    val targetDate = cal.time
                    val sdf = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault())
                    val targetDateStr = sdf.format(targetDate)

                    activePosts.filter { post ->
                        val postDate = post.departureDate ?: ""
                        postDate.equals(targetDateStr, ignoreCase = true) ||
                        com.example.travelloop.domain.util.ScheduleEvaluator.isActiveOn(post, targetDate)
                    }
                } else {
                    activePosts
                }

                // Client-side sorting
                val sortedPosts = when (currentFilters.sortBy) {
                    "Soonest" -> dateFilteredPosts.sortedBy { it.scheduledTime }
                    "Cheapest" -> dateFilteredPosts.sortedBy { it.contributionAmount }
                    "Nearest" -> dateFilteredPosts.sortedBy { it.distanceKm }
                    "Best Match" -> dateFilteredPosts.sortedByDescending { it.seatsAvailable }
                    else -> dateFilteredPosts
                }

                val currentUserId = authRepository.getCurrentUser()?.id
                    ?: authRepository.currentUser.firstOrNull()?.id
                    ?: ""

                val shoppingRequestsMap = if (currentUserId.isNotBlank()) {
                    try {
                        val requests = shoppingRequestRepository.getSentRequests(currentUserId).firstOrNull() ?: emptyList()
                        requests.filter { it.postId != null }.associateBy { it.postId!! }
                    } catch (e: Exception) {
                        emptyMap<String, ShoppingRequest>()
                    }
                } else emptyMap<String, ShoppingRequest>()
                
                _state.value = FeedState.Success(
                    posts = sortedPosts,
                    userShoppingRequests = shoppingRequestsMap
                )
            } catch (e: Exception) {
                _state.value = FeedState.Error(e.localizedMessage ?: "Failed to fetch posts")
            }
        }
    }
}
