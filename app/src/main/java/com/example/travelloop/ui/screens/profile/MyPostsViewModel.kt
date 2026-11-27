package com.example.travelloop.ui.screens.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.travelloop.domain.model.Post
import com.example.travelloop.domain.repository.AuthRepository
import com.example.travelloop.domain.repository.PostRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed class MyPostsState {
    object Loading : MyPostsState()
    data class Success(val allPosts: List<Post>) : MyPostsState()
    data class Error(val message: String) : MyPostsState()
}

@HiltViewModel
class MyPostsViewModel @Inject constructor(
    private val postRepository: PostRepository,
    private val authRepository: AuthRepository,
    private val postgrest: io.github.jan.supabase.postgrest.Postgrest
) : ViewModel() {

    private val _state = MutableStateFlow<MyPostsState>(MyPostsState.Loading)
    val state = _state.asStateFlow()

    init {
        loadMyPosts()
    }

    fun loadMyPosts() {
        viewModelScope.launch {
            _state.value = MyPostsState.Loading
            try {
                val user = authRepository.getCurrentUser() ?: authRepository.currentUser.firstOrNull()
                if (user == null) {
                    _state.value = MyPostsState.Error("User session not found")
                    return@launch
                }

                val userPosts = postgrest.from("posts").select(
                    io.github.jan.supabase.postgrest.query.Columns.raw("*, travel_details(*), parcel_details(*), shopping_offer_details(*), announcement_details(*)")
                ) {
                    filter {
                        eq("user_id", user.id)
                    }
                }.decodeList<Post>()

                _state.value = MyPostsState.Success(userPosts)
            } catch (e: Exception) {
                _state.value = MyPostsState.Error(e.localizedMessage ?: "Failed to load posts")
            }
        }
    }

    fun cancelPost(postId: String) {
        viewModelScope.launch {
            try {
                val currentState = _state.value as? MyPostsState.Success ?: return@launch
                val post = currentState.allPosts.find { it.id == postId } ?: return@launch
                val updated = post.copy(status = "Cancelled")
                postRepository.updatePost(updated)
                loadMyPosts()
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun deletePost(postId: String) {
        viewModelScope.launch {
            try {
                postRepository.deletePost(postId)
                loadMyPosts()
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }
}
