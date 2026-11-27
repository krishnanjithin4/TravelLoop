package com.example.travelloop.ui.screens.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.travelloop.domain.model.Post
import com.example.travelloop.domain.repository.PostRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed class SearchState {
    object Idle : SearchState()
    object Loading : SearchState()
    data class Success(val results: List<Post>) : SearchState()
    data class Error(val message: String) : SearchState()
}

@HiltViewModel
class SearchViewModel @Inject constructor(
    private val postRepository: PostRepository
) : ViewModel() {

    private val _state = MutableStateFlow<SearchState>(SearchState.Idle)
    val state = _state.asStateFlow()

    fun search(origin: String, destination: String, date: String = "", timePref: String = "") {
        viewModelScope.launch {
            _state.value = SearchState.Loading
            try {
                val cleanOrigin = if (origin == "Current Location") "" else origin.trim()
                val cleanDest = if (destination == "Choose destination") "" else destination.trim()

                val allPosts = if (cleanOrigin.isNotBlank() && cleanDest.isNotBlank()) {
                    postRepository.searchPosts(cleanOrigin, cleanDest)
                } else {
                    postRepository.getPosts()
                }

                val filtered = allPosts.filter { post ->
                    val originMatch = cleanOrigin.isBlank() || (post.origin?.contains(cleanOrigin, ignoreCase = true) == true)
                    val destMatch = cleanDest.isBlank() || (post.destination?.contains(cleanDest, ignoreCase = true) == true)
                    originMatch && destMatch && post.status != "Cancelled" && post.status != "Completed"
                }

                _state.value = SearchState.Success(filtered)
            } catch (e: Exception) {
                _state.value = SearchState.Error(e.localizedMessage ?: "Search failed")
            }
        }
    }
}
