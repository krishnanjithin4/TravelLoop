package com.example.travelloop.domain.repository

import com.example.travelloop.domain.model.Post
import com.example.travelloop.domain.model.PostCategory
import com.example.travelloop.domain.model.PostType
import com.example.travelloop.domain.model.TravelSubtype
import kotlinx.coroutines.flow.Flow

interface PostRepository {
    suspend fun createPost(post: Post)
    suspend fun getPosts(
        type: PostType? = null,
        subType: TravelSubtype? = null,
        category: PostCategory? = null,
        searchQuery: String? = null
    ): List<Post>
    fun getPostsFlow(type: PostType? = null): Flow<List<Post>>
    suspend fun getPostById(id: String): Post?
    suspend fun searchPosts(origin: String, destination: String): List<Post>
    suspend fun updatePost(post: Post)
    suspend fun deletePost(id: String)
}
