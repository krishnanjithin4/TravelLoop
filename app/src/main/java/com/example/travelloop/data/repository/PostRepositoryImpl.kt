package com.example.travelloop.data.repository

import com.example.travelloop.domain.model.Post
import com.example.travelloop.domain.model.PostCategory
import com.example.travelloop.domain.model.PostType
import com.example.travelloop.domain.model.TravelSubtype
import com.example.travelloop.domain.repository.PostRepository
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.postgrest.query.Columns
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.*
import javax.inject.Inject

class PostRepositoryImpl @Inject constructor(
    private val postgrest: Postgrest
) : PostRepository {

    private val json = Json {
        encodeDefaults = true
        ignoreUnknownKeys = true
    }

    @Serializable
    private data class CreatePostParams(
        @SerialName("p_user_id") val userId: String,
        @SerialName("p_type") val type: String,
        @SerialName("p_category") val category: String,
        @SerialName("p_title") val title: String? = "",
        @SerialName("p_origin") val origin: String? = "",
        @SerialName("p_destination") val destination: String? = "",
        @SerialName("p_scheduled_time") val scheduledTime: String? = "",
        @SerialName("p_travel_details") val travelDetails: com.example.travelloop.domain.model.TravelDetails? = null,
        @SerialName("p_parcel_details") val parcelDetails: com.example.travelloop.domain.model.ParcelDetails? = null,
        @SerialName("p_shopping_details") val shoppingDetails: com.example.travelloop.domain.model.ShoppingOfferDetails? = null,
        @SerialName("p_announcement_details") val announcementDetails: com.example.travelloop.domain.model.AnnouncementDetails? = null
    )

    override suspend fun createPost(post: Post) {
        val params = CreatePostParams(
            userId = post.userId,
            type = post.type.name,
            category = post.category.name,
            title = post.title,
            origin = post.origin,
            destination = post.destination,
            scheduledTime = post.scheduledTime,
            travelDetails = post.travelDetails,
            parcelDetails = post.parcelDetails,
            shoppingDetails = post.shoppingDetails,
            announcementDetails = post.announcementDetails
        )
        try {
            println("TravelLoop: Creating post for user ${post.userId} of type ${post.type}")
            postgrest.rpc("create_full_post", json.encodeToJsonElement(params).jsonObject)
            println("TravelLoop: RPC Success.")
        } catch (e: Exception) {
            println("TravelLoop: RPC Failed. Error: ${e.message}")
            e.printStackTrace()
            throw e
        }
    }

    override suspend fun getPosts(
        type: PostType?,
        subType: TravelSubtype?,
        category: PostCategory?,
        searchQuery: String?
    ): List<Post> {
        val activeCountryCode = com.example.travelloop.ui.util.CountryManager.activeCountry.code

        val rawList = postgrest.from("posts").select(
            Columns.raw("*, travel_details(*), parcel_details(*), shopping_offer_details(*), announcement_details(*)")
        ) {
            filter {
                if (type != null) eq("type", type.name)
                if (category != null) eq("category", category.name)
                if (!searchQuery.isNullOrBlank()) {
                    or {
                        ilike("origin", "%$searchQuery%")
                        ilike("destination", "%$searchQuery%")
                        ilike("title", "%$searchQuery%")
                    }
                }
                neq("status", "Cancelled")
                neq("status", "Completed")
            }
        }.decodeList<Post>()

        // Country filtering for public discovery
        val filtered = rawList.filter { post ->
            val postCountry = post.countryCode ?: "OM"
            if (postCountry.equals(activeCountryCode, ignoreCase = true)) {
                true
            } else {
                val text = "${post.origin ?: ""} ${post.destination ?: ""} ${post.title ?: ""}"
                when (activeCountryCode) {
                    "IN" -> text.contains("India", ignoreCase = true) || text.contains("Cochin", ignoreCase = true) || text.contains("Delhi", ignoreCase = true) || text.contains("Mumbai", ignoreCase = true) || text.contains("COK", ignoreCase = true) || text.contains("DEL", ignoreCase = true) || text.contains("BOM", ignoreCase = true)
                    "OM" -> text.contains("Oman", ignoreCase = true) || text.contains("Muscat", ignoreCase = true) || text.contains("Salalah", ignoreCase = true) || text.contains("MCT", ignoreCase = true) || text.contains("SLL", ignoreCase = true)
                    "AE" -> text.contains("UAE", ignoreCase = true) || text.contains("Dubai", ignoreCase = true) || text.contains("Abu Dhabi", ignoreCase = true) || text.contains("DXB", ignoreCase = true) || text.contains("AUH", ignoreCase = true)
                    "SA" -> text.contains("Saudi", ignoreCase = true) || text.contains("Jeddah", ignoreCase = true) || text.contains("Riyadh", ignoreCase = true) || text.contains("JED", ignoreCase = true) || text.contains("RUH", ignoreCase = true)
                    "QA" -> text.contains("Qatar", ignoreCase = true) || text.contains("Doha", ignoreCase = true) || text.contains("DOH", ignoreCase = true)
                    "KW" -> text.contains("Kuwait", ignoreCase = true) || text.contains("KWI", ignoreCase = true)
                    "BH" -> text.contains("Bahrain", ignoreCase = true) || text.contains("BAH", ignoreCase = true)
                    else -> true
                }
            }
        }

        // Auto-complete un-ended rides past their scheduled date
        try {
            val now = java.util.Calendar.getInstance()
            val sdf = java.text.SimpleDateFormat("MMM dd, yyyy", java.util.Locale.getDefault())
            filtered.forEach { post ->
                post.departureDate?.let { dateStr ->
                    try {
                        val postDate = sdf.parse(dateStr)
                        if (postDate != null) {
                            val postCal = java.util.Calendar.getInstance()
                            postCal.time = postDate
                            postCal.add(java.util.Calendar.DAY_OF_YEAR, 1)
                            if (now.after(postCal)) {
                                updatePost(post.copy(status = "Completed"))
                            }
                        }
                    } catch (e: Exception) {}
                }
            }
        } catch (e: Exception) {}

        // Calculate actual remaining seats for each post by deducting accepted join requests
        val processedList = filtered.map { post ->
            val id = post.id ?: return@map post
            val acceptedSeats = try {
                postgrest.from("join_requests").select {
                    filter {
                        eq("post_id", id)
                        eq("status", "ACCEPTED")
                    }
                }.decodeList<com.example.travelloop.domain.model.JoinRequest>().sumOf { it.seatsRequested }
            } catch (e: Exception) { 0 }

            if (acceptedSeats > 0) {
                val initialSeats = post.travelDetails?.seatsCount ?: post.rawSeatsAvailable ?: 1
                val remaining = (initialSeats - acceptedSeats).coerceAtLeast(0)
                val updatedTravel = post.travelDetails?.copy(seatsCount = remaining)
                post.copy(rawSeatsAvailable = remaining, travelDetails = updatedTravel)
            } else {
                post
            }
        }

        return processedList
    }

    override fun getPostsFlow(type: PostType?): Flow<List<Post>> = flow {
        emit(getPosts(type))
    }

    override suspend fun getPostById(id: String): Post? {
        return postgrest.from("posts").select(
            Columns.raw("*, travel_details(*), parcel_details(*), shopping_offer_details(*), announcement_details(*)")
        ) {
            filter {
                eq("id", id)
            }
        }.decodeSingleOrNull<Post>()
    }

    override suspend fun searchPosts(origin: String, destination: String): List<Post> {
        return postgrest.from("posts").select(
            Columns.raw("*, travel_details(*), parcel_details(*), shopping_offer_details(*), announcement_details(*)")
        ) {
            filter {
                and {
                    ilike("origin", "%$origin%")
                    ilike("destination", "%$destination%")
                }
                neq("status", "Cancelled")
                neq("status", "Completed")
            }
        }.decodeList<Post>()
    }

    override suspend fun updatePost(post: Post) {
        val id = post.id ?: return
        try {
            println("TravelLoop: Updating post $id")
            println("TravelLoop: New scheduledTime=${post.scheduledTime}")
            println("TravelLoop: New travelDetails=${post.travelDetails}")

            // 1. Update posts table core & summary fields
            val postJson = buildJsonObject {
                put("status", post.status)
                post.title?.let { put("title", it) }
                post.origin?.let { put("origin", it) }
                post.destination?.let { put("destination", it) }
                post.scheduledTime?.let { put("scheduled_time", it) }
                post.contributionAmount?.let { put("contribution_amount", it) }
                post.vehicleModel?.let { put("vehicle_model", it) }
                post.seatsAvailable?.let { put("seats_available", it) }
            }

            postgrest.from("posts").update(postJson) {
                filter { eq("id", id) }
            }

            // 2. Update travel_details table
            if (post.type == PostType.TRAVEL && post.travelDetails != null) {
                val travel = post.travelDetails
                val travelJson = buildJsonObject {
                    put("post_id", id)
                    travel.subType?.let { put("sub_type", it.name) }
                    put("seats_count", travel.seatsCount)
                    put("passenger_count", travel.passengerCount)
                    travel.contributionAmount?.let { put("contribution_amount", it) }
                    travel.vehicleModel?.let { put("vehicle_model", it) }
                }
                
                try {
                    postgrest.from("travel_details").update(travelJson) {
                        filter { eq("post_id", id) }
                    }
                } catch (e: Exception) {
                    println("TravelLoop: travel_details update exception: ${e.message}")
                }
            }

            // 3. Update parcel_details
            post.parcelDetails?.let { parcel ->
                try {
                    postgrest.from("parcel_details").update(
                        buildJsonObject {
                            parcel.deliveryFee?.let { put("delivery_fee", it) }
                        }
                    ) {
                        filter { eq("post_id", id) }
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }

            // 4. Update shopping_offer_details
            post.shoppingDetails?.let { shopping ->
                try {
                    postgrest.from("shopping_offer_details").update(
                        buildJsonObject {
                            shopping.helperContribution?.let { put("helper_contribution", it) }
                        }
                    ) {
                        filter { eq("post_id", id) }
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }

            // 5. Update announcement_details
            post.announcementDetails?.let { announcement ->
                try {
                    postgrest.from("announcement_details").update(
                        buildJsonObject {
                            announcement.title.let { put("title", it) }
                            announcement.description.let { put("description", it) }
                        }
                    ) {
                        filter { eq("post_id", id) }
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
            
            println("TravelLoop: Post $id updated successfully in Supabase.")
        } catch (e: Exception) {
            println("TravelLoop: Failed to update post $id in Supabase: ${e.message}")
            e.printStackTrace()
            throw e
        }
    }

    override suspend fun deletePost(id: String) {
        try {
            println("TravelLoop: Deleting/Cancelling post $id in Supabase...")

            // 1. Soft-delete by setting status = "Cancelled" so query filters hide it immediately
            try {
                postgrest.from("posts").update(
                    mapOf("status" to "Cancelled")
                ) {
                    filter { eq("id", id) }
                }
            } catch (e: Exception) {
                println("TravelLoop: Update status error: ${e.message}")
            }

            // 2. Clean up child detail records
            try { postgrest.from("travel_details").delete { filter { eq("post_id", id) } } } catch (e: Exception) { println("TravelLoop: travel_details delete notice: ${e.message}") }
            try { postgrest.from("parcel_details").delete { filter { eq("post_id", id) } } } catch (e: Exception) { println("TravelLoop: parcel_details delete notice: ${e.message}") }
            try { postgrest.from("shopping_offer_details").delete { filter { eq("post_id", id) } } } catch (e: Exception) { println("TravelLoop: shopping_offer_details delete notice: ${e.message}") }
            try { postgrest.from("announcement_details").delete { filter { eq("post_id", id) } } } catch (e: Exception) { println("TravelLoop: announcement_details delete notice: ${e.message}") }
            try { postgrest.from("join_requests").delete { filter { eq("post_id", id) } } } catch (e: Exception) { println("TravelLoop: join_requests delete notice: ${e.message}") }
            try { postgrest.from("shopping_requests").delete { filter { eq("post_id", id) } } } catch (e: Exception) { println("TravelLoop: shopping_requests delete notice: ${e.message}") }

            // 3. Attempt physical hard delete from posts
            try {
                postgrest.from("posts").delete {
                    filter {
                        eq("id", id)
                    }
                }
            } catch (e: Exception) {
                println("TravelLoop: Hard delete posts notice: ${e.message}")
            }

            println("TravelLoop: Post $id deleted/cancelled successfully.")
        } catch (e: Exception) {
            println("TravelLoop: Delete post failed for $id: ${e.message}")
            e.printStackTrace()
            throw e
        }
    }
}
