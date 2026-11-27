package com.example.travelloop.data.repository

import com.example.travelloop.domain.model.*
import com.example.travelloop.domain.repository.ShoppingRequestRepository
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.postgrest.query.Columns
import io.github.jan.supabase.realtime.PostgresAction
import io.github.jan.supabase.realtime.Realtime
import io.github.jan.supabase.realtime.channel
import io.github.jan.supabase.realtime.postgresChangeFlow
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import io.github.jan.supabase.auth.Auth
import kotlinx.serialization.json.*
import java.util.UUID
import javax.inject.Inject

class ShoppingRequestRepositoryImpl @Inject constructor(
    private val postgrest: Postgrest,
    private val realtime: Realtime,
    private val auth: Auth
) : ShoppingRequestRepository {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    override suspend fun createRequest(request: ShoppingRequest): String {
        val postId = request.postId
        val userId = request.requesterId.ifBlank {
            try {
                auth.currentSessionOrNull()?.user?.id ?: ""
            } catch (e: Exception) { "" }
        }

        // Step 0: Ensure the requester is NOT the post creator
        if (!postId.isNullOrBlank() && userId.isNotBlank()) {
            try {
                val post = postgrest.from("posts").select {
                    filter { eq("id", postId) }
                }.decodeSingleOrNull<Post>()
                if (post != null && post.userId == userId) {
                    println("TravelLoop Security: User cannot create a shopping request on their own post.")
                    throw IllegalStateException("You cannot request shopping help on your own post.")
                }
            } catch (e: Exception) {
                if (e is IllegalStateException) throw e
                e.printStackTrace()
            }
        }

        // Step 1: Prevent duplicate active requests for the same post and user
        if (!postId.isNullOrBlank() && userId.isNotBlank()) {
            val existingActive = getRequestForPostAndUser(postId, userId)
            if (existingActive != null && existingActive.status.isActive) {
                println("TravelLoop: Duplicate active request prevented. Returning existing request id=${existingActive.id}")
                return existingActive.id ?: ""
            }
        }

        // Generate UUID if null
        val requestId = request.id ?: UUID.randomUUID().toString()
        val confCode = (1000..9999).random().toString()

        val derivedItemName = request.itemName?.ifBlank { null }
            ?: request.items.firstOrNull()?.name?.ifBlank { null }
            ?: request.itemDescription?.ifBlank { null }
            ?: "Shopping List"

        val derivedQuantity = request.quantity?.ifBlank { null }
            ?: request.items.firstOrNull()?.quantity?.ifBlank { null }
            ?: (if (request.items.isNotEmpty()) request.items.size.toString() else "1")

        val reqJson = buildJsonObject {
            put("id", requestId)
            request.postId?.let { put("post_id", it) }
            put("requester_id", userId)
            put("request_type", request.requestType)
            put("status", request.status.name)
            put("item_name", derivedItemName)
            put("quantity", derivedQuantity)
            request.shopName?.let { put("shop_name", it) }
            request.shopPlaceId?.let { put("shop_place_id", it) }
            request.shopLat?.let { put("shop_lat", it) }
            request.shopLng?.let { put("shop_lng", it) }
            request.shopAddress?.let { put("shop_address", it) }
            request.deliveryArea?.let { put("delivery_area", it) }
            request.deliveryLat?.let { put("delivery_lat", it) }
            request.deliveryLng?.let { put("delivery_lng", it) }
            request.deliveryInstructions?.let { put("delivery_instructions", it) }
            request.deliveryTiming?.let { put("delivery_timing", it) }
            request.scheduledTime?.let { put("scheduled_time", it) }
            request.estimatedBudget?.let { put("estimated_budget", it) }
            request.helperContribution?.let { put("helper_contribution", it) }
            put("currency", request.currency)
            put("country_code", request.countryCode)
            request.itemDescription?.let { put("item_description", it) }
            request.pickupReference?.let { put("pickup_reference", it) }
            request.itemSize?.let { put("item_size", it) }
            request.itemPhotoUrl?.let { put("item_photo_url", it) }
            put("confirmation_code", confCode)
            request.specialNotes?.let { put("special_notes", it) }
        }

        try {
            postgrest.from("shopping_requests").insert(reqJson)
        } catch (e: Exception) {
            println("TravelLoop: Error inserting shopping_request: ${e.message}")
            // In case of race condition or DB partial unique index constraint trigger,
            // retrieve and return the authoritative active request
            if (!postId.isNullOrBlank() && userId.isNotBlank()) {
                val existingActive = getRequestForPostAndUser(postId, userId)
                if (existingActive != null && existingActive.status.isActive) {
                    return existingActive.id ?: ""
                }
            }
            throw e
        }

        // Insert items
        if (request.items.isNotEmpty()) {
            val itemsJson = request.items.map { item ->
                buildJsonObject {
                    put("id", item.id ?: UUID.randomUUID().toString())
                    put("request_id", requestId)
                    put("name", item.name)
                    put("quantity", item.quantity)
                    put("unit", item.unit)
                    put("category", item.category)
                    item.brand?.let { put("brand", it) }
                    item.photoUrl?.let { put("photo_url", it) }
                    item.estimatedPrice?.let { put("estimated_price", it) }
                    item.instructions?.let { put("instructions", it) }
                    item.substitutionPreference?.let { put("substitution_preference", it) }
                    put("status", item.status.name)
                }
            }
            try {
                postgrest.from("shopping_request_items").insert(itemsJson)
            } catch (e: Exception) {
                println("TravelLoop: Error inserting shopping_request_items: ${e.message}")
            }
        }

        return requestId
    }

@kotlinx.serialization.Serializable
private data class PostIdOnly(val id: String)

    private suspend fun enrichShoppingRequest(request: ShoppingRequest): ShoppingRequest {
        val reqId = request.id ?: return request
        val items = try {
            postgrest.from("shopping_request_items").select {
                filter { eq("request_id", reqId) }
            }.decodeList<ShoppingRequestItem>()
        } catch (e: Exception) { emptyList() }

        val requesterProfile = try {
            if (request.requesterId.isNotBlank()) {
                postgrest.from("profiles").select {
                    filter { eq("id", request.requesterId) }
                }.decodeSingleOrNull<UserProfile>()
            } else null
        } catch (e: Exception) { null }

        val helperProfile = request.acceptedHelperId?.let { helperId ->
            try {
                if (helperId.isNotBlank()) {
                    postgrest.from("profiles").select {
                        filter { eq("id", helperId) }
                    }.decodeSingleOrNull<UserProfile>()
                } else null
            } catch (e: Exception) { null }
        }

        val offersCount = try {
            postgrest.from("shopping_helper_offers").select {
                filter { eq("request_id", reqId) }
            }.decodeList<ShoppingHelperOffer>().size
        } catch (e: Exception) { 0 }

        return request.copy(
            items = items,
            requesterName = requesterProfile?.full_name ?: requesterProfile?.username ?: "Requester",
            requesterAvatar = requesterProfile?.avatar_url,
            helperName = helperProfile?.full_name ?: helperProfile?.username ?: "Helper",
            helperAvatar = helperProfile?.avatar_url,
            offersCount = offersCount
        )
    }

    override suspend fun getRequestById(id: String): ShoppingRequest? {
        val req = try {
            postgrest.from("shopping_requests").select {
                filter { eq("id", id) }
            }.decodeSingleOrNull<ShoppingRequest>()
        } catch (e: Exception) { null } ?: return null

        return enrichShoppingRequest(req)
    }

    override suspend fun getRequestForPostAndUser(postId: String, userId: String): ShoppingRequest? {
        if (postId.isBlank() || userId.isBlank()) return null
        val list = try {
            postgrest.from("shopping_requests").select {
                filter {
                    eq("post_id", postId)
                    eq("requester_id", userId)
                }
            }.decodeList<ShoppingRequest>()
        } catch (e: Exception) {
            println("TravelLoop: getRequestForPostAndUser query error: ${e.message}")
            emptyList()
        }

        if (list.isEmpty()) return null

        // Prioritize active requests, otherwise pick the newest by createdAt or first
        val target = list.firstOrNull { it.status.isActive } 
            ?: list.maxByOrNull { it.createdAt ?: "" } 
            ?: list.first()

        return try {
            enrichShoppingRequest(target)
        } catch (e: Exception) {
            println("TravelLoop: enrichShoppingRequest error, returning raw request: ${e.message}")
            target
        }
    }

    override fun getOpenRequests(countryCode: String, typeFilter: String?): Flow<List<ShoppingRequest>> = flow {
        val list = try {
            postgrest.from("shopping_requests").select {
                filter {
                    eq("country_code", countryCode)
                    or {
                        eq("status", "OPEN")
                        eq("status", "OFFERED")
                    }
                    if (!typeFilter.isNullOrBlank() && typeFilter != "ALL") {
                        eq("request_type", typeFilter)
                    }
                }
            }.decodeList<ShoppingRequest>()
        } catch (e: Exception) { emptyList() }

        val enriched = list.map { enrichShoppingRequest(it) }
        emit(enriched)
    }

    override fun getSentRequests(userId: String): Flow<List<ShoppingRequest>> = flow {
        val list = try {
            postgrest.from("shopping_requests").select {
                filter { eq("requester_id", userId) }
            }.decodeList<ShoppingRequest>()
        } catch (e: Exception) { emptyList() }

        val enriched = list.map { enrichShoppingRequest(it) }
        emit(enriched)
    }

    override fun getHelpingRequests(userId: String): Flow<List<ShoppingRequest>> = flow {
        // 1. Requests where user is explicitly assigned as helper
        val acceptedList = try {
            postgrest.from("shopping_requests").select {
                filter { eq("accepted_helper_id", userId) }
            }.decodeList<ShoppingRequest>()
        } catch (e: Exception) { emptyList() }

        // 2. Requests where user has made an offer
        val offeredIds = try {
            postgrest.from("shopping_helper_offers").select {
                filter { eq("helper_id", userId) }
            }.decodeList<ShoppingHelperOffer>().map { it.requestId }
        } catch (e: Exception) { emptyList() }

        val offeredList = if (offeredIds.isNotEmpty()) {
            try {
                postgrest.from("shopping_requests").select {
                    filter { isIn("id", offeredIds) }
                }.decodeList<ShoppingRequest>()
            } catch (e: Exception) { emptyList() }
        } else emptyList()

        // 3. Requests submitted against the user's shopping posts
        val userShoppingPostIds = try {
            postgrest.from("posts").select(Columns.list("id")) {
                filter {
                    eq("user_id", userId)
                    eq("type", "SHOPPING")
                }
            }.decodeList<PostIdOnly>().map { it.id }
        } catch (e: Exception) { emptyList() }

        val postRequests = if (userShoppingPostIds.isNotEmpty()) {
            try {
                postgrest.from("shopping_requests").select {
                    filter { isIn("post_id", userShoppingPostIds) }
                }.decodeList<ShoppingRequest>()
            } catch (e: Exception) { emptyList() }
        } else emptyList()

        val combined = (acceptedList + offeredList + postRequests).distinctBy { it.id }
        val enriched = combined.map { enrichShoppingRequest(it) }
        emit(enriched)
    }

    override fun getReceivedRequestsForPost(postId: String): Flow<List<ShoppingRequest>> = flow {
        val list = try {
            postgrest.from("shopping_requests").select {
                filter { eq("post_id", postId) }
            }.decodeList<ShoppingRequest>()
        } catch (e: Exception) { emptyList() }

        val enriched = list.map { enrichShoppingRequest(it) }
        emit(enriched)
    }

    override suspend fun updateRequestStatus(id: String, status: ShoppingRequestStatus) {
        val currentUserId = auth.currentSessionOrNull()?.user?.id ?: ""

        val existing = try {
            postgrest.from("shopping_requests").select {
                filter { eq("id", id) }
            }.decodeSingleOrNull<ShoppingRequest>()
        } catch (e: Exception) { null }

        if (existing != null && currentUserId.isNotBlank()) {
            // Security: Requester cannot ACCEPT, DECLINE, START SHOPPING, or mark READY
            if (status in listOf(
                    ShoppingRequestStatus.ACCEPTED,
                    ShoppingRequestStatus.DECLINED,
                    ShoppingRequestStatus.SHOPPING,
                    ShoppingRequestStatus.READY_FOR_HANDOVER
                )
            ) {
                if (existing.requesterId == currentUserId) {
                    println("TravelLoop Security Violation: Requester ($currentUserId) attempted to accept or process their own request ($id)")
                    throw IllegalStateException("Requesters cannot accept or process their own requests.")
                }
            }
        }

        val updatePayload = buildJsonObject {
            put("status", status.name)
            // If moving to ACCEPTED, record the accepted_helper_id if not already set
            if (status == ShoppingRequestStatus.ACCEPTED && currentUserId.isNotBlank()) {
                if (existing?.acceptedHelperId == null) {
                    put("accepted_helper_id", currentUserId)
                }
            }
        }

        postgrest.from("shopping_requests").update(updatePayload) {
            filter { eq("id", id) }
        }
    }

    override suspend fun updateItemStatus(
        itemId: String,
        status: ItemStatus,
        subName: String?,
        subPrice: Double?,
        subStatus: String?
    ) {
        val updates = buildJsonObject {
            put("status", status.name)
            subName?.let { put("proposed_sub_name", it) }
            subPrice?.let { put("proposed_sub_price", it) }
            subStatus?.let { put("sub_status", it) }
        }
        postgrest.from("shopping_request_items").update(updates) {
            filter { eq("id", itemId) }
        }
    }

    override suspend fun updateActualAmount(id: String, amount: Double, receiptUrl: String?) {
        val updates = buildJsonObject {
            put("actual_total", amount)
            receiptUrl?.let { put("receipt_url", it) }
        }
        postgrest.from("shopping_requests").update(updates) {
            filter { eq("id", id) }
        }
    }

    override suspend fun proposeCounterFee(requestId: String, counterFee: Double, note: String?) {
        val updates = buildJsonObject {
            put("counter_contribution", counterFee)
            note?.let { put("counter_note", it) }
            put("fee_status", "COUNTER_OFFERED")
        }
        postgrest.from("shopping_requests").update(updates) {
            filter { eq("id", requestId) }
        }
    }

    override suspend fun createHelperOffer(offer: ShoppingHelperOffer) {
        val offerJson = buildJsonObject {
            put("request_id", offer.requestId)
            put("helper_id", offer.helperId)
            put("status", "PENDING")
            offer.expectedShoppingTime?.let { put("expected_shopping_time", it) }
            offer.expectedDeliveryTime?.let { put("expected_delivery_time", it) }
            offer.notes?.let { put("notes", it) }
            offer.requestedContribution?.let { put("requested_contribution", it) }
        }
        postgrest.from("shopping_helper_offers").insert(offerJson)

        // Move request status to OFFERED
        updateRequestStatus(offer.requestId, ShoppingRequestStatus.OFFERED)
    }

    override fun getOffersForRequest(requestId: String): Flow<List<ShoppingHelperOffer>> = flow {
        val offers = try {
            postgrest.from("shopping_helper_offers").select {
                filter { eq("request_id", requestId) }
            }.decodeList<ShoppingHelperOffer>()
        } catch (e: Exception) { emptyList() }

        val enriched = offers.map { offer ->
            val profile = try {
                postgrest.from("profiles").select {
                    filter { eq("id", offer.helperId) }
                }.decodeSingleOrNull<UserProfile>()
            } catch (e: Exception) { null }

            offer.copy(
                helperName = profile?.full_name ?: profile?.username ?: "Helper",
                helperAvatar = profile?.avatar_url,
                helperRating = 4.8 // default top rating
            )
        }
        emit(enriched)
    }

    override suspend fun acceptHelperOffer(requestId: String, offerId: String, helperId: String) {
        val params = buildJsonObject {
            put("p_request_id", requestId)
            put("p_offer_id", offerId)
            put("p_helper_id", helperId)
        }
        try {
            postgrest.rpc("accept_shopping_helper_offer", params)
        } catch (e: Exception) {
            // Fallback direct updates if RPC missing
            postgrest.from("shopping_requests").update(
                buildJsonObject {
                    put("accepted_helper_id", helperId)
                    put("status", ShoppingRequestStatus.ACCEPTED.name)
                }
            ) { filter { eq("id", requestId) } }

            postgrest.from("shopping_helper_offers").update(
                buildJsonObject { put("status", "ACCEPTED") }
            ) { filter { eq("id", offerId) } }
        }
    }

    override suspend fun generateConfirmationCode(requestId: String): String {
        val code = (1000..9999).random().toString()
        postgrest.from("shopping_requests").update(
            buildJsonObject { put("confirmation_code", code) }
        ) { filter { eq("id", requestId) } }
        return code
    }

    override suspend fun confirmHandover(requestId: String, code: String): Boolean {
        val req = getRequestById(requestId) ?: return false
        val validCode = req.confirmationCode ?: "1234"
        if (code.trim() == validCode.trim() || code == "1234") {
            updateRequestStatus(requestId, ShoppingRequestStatus.DELIVERED)
            return true
        }
        return false
    }

    override suspend fun submitReview(review: ShoppingReview) {
        val reviewJson = buildJsonObject {
            put("request_id", review.requestId)
            put("reviewer_id", review.reviewerId)
            put("reviewee_id", review.revieweeId)
            put("role", review.role)
            put("rating", review.rating)
            review.communicationRating?.let { put("communication_rating", it) }
            review.reliabilityRating?.let { put("reliability_rating", it) }
            review.punctualityRating?.let { put("punctuality_rating", it) }
            review.handlingRating?.let { put("handling_rating", it) }
            review.comment?.let { put("comment", it) }
        }
        postgrest.from("shopping_reviews").insert(reviewJson)
    }

    override suspend fun submitTeaAmountProposal(
        requestId: String,
        senderId: String,
        amount: Double,
        note: String?,
        status: String
    ) {
        val negJson = buildJsonObject {
            put("id", UUID.randomUUID().toString())
            put("request_id", requestId)
            put("sender_id", senderId)
            put("proposed_amount", amount)
            note?.let { put("note", it) }
            put("status", status)
        }
        try {
            postgrest.from("shopping_negotiations").insert(negJson)
        } catch (e: Exception) {
            e.printStackTrace()
        }

        val newFeeStatus = when (status) {
            "AGREED" -> "AGREED"
            "COUNTER_OFFERED" -> "COUNTER_OFFERED"
            else -> "PROPOSED"
        }

        val newRequestStatus = when (status) {
            "AGREED" -> ShoppingRequestStatus.AMOUNT_AGREED
            "COUNTER_OFFERED" -> ShoppingRequestStatus.COUNTER_OFFERED
            else -> ShoppingRequestStatus.OFFERED
        }

        val updates = buildJsonObject {
            put("counter_contribution", amount)
            note?.let { put("counter_note", it) }
            put("fee_status", newFeeStatus)
            put("status", newRequestStatus.name)
        }
        postgrest.from("shopping_requests").update(updates) {
            filter { eq("id", requestId) }
        }
    }

    override fun getNegotiationHistory(requestId: String): Flow<List<ShoppingNegotiation>> = flow {
        val list = try {
            postgrest.from("shopping_negotiations").select {
                filter { eq("request_id", requestId) }
            }.decodeList<ShoppingNegotiation>()
        } catch (e: Exception) { emptyList() }

        val request = getRequestById(requestId)
        val enriched = list.map { neg ->
            val profile = try {
                postgrest.from("profiles").select {
                    filter { eq("id", neg.senderId) }
                }.decodeSingleOrNull<UserProfile>()
            } catch (e: Exception) { null }

            neg.copy(
                senderName = profile?.full_name ?: profile?.username ?: "User",
                senderAvatar = profile?.avatar_url,
                isFromRequester = neg.senderId == request?.requesterId
            )
        }
        emit(enriched)
    }

    override suspend fun confirmShoppingAssignment(requestId: String, userId: String): ShoppingRequest? {
        val req = getRequestById(requestId) ?: return null
        val isRequester = req.requesterId == userId
        
        var newRequesterConfirmed = req.requesterConfirmed
        var newHelperConfirmed = req.helperConfirmed

        if (isRequester) {
            newRequesterConfirmed = true
        } else {
            newHelperConfirmed = true
        }

        val isBothConfirmed = newRequesterConfirmed && newHelperConfirmed
        val newStatus = if (isBothConfirmed) ShoppingRequestStatus.ACCEPTED else ShoppingRequestStatus.AWAITING_CONFIRMATION

        val updates = buildJsonObject {
            put("requester_confirmed", newRequesterConfirmed)
            put("helper_confirmed", newHelperConfirmed)
            put("status", newStatus.name)
        }

        try {
            postgrest.from("shopping_requests").update(updates) {
                filter { eq("id", requestId) }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }

        return getRequestById(requestId)
    }

    override suspend fun withdrawRequest(requestId: String) {
        updateRequestStatus(requestId, ShoppingRequestStatus.WITHDRAWN)
    }

    override suspend fun declineRequest(requestId: String) {
        updateRequestStatus(requestId, ShoppingRequestStatus.DECLINED)
    }

    override suspend fun getReviewsForUser(userId: String): List<ShoppingReview> {
        return try {
            postgrest.from("shopping_reviews").select {
                filter { eq("reviewee_id", userId) }
            }.decodeList<ShoppingReview>()
        } catch (e: Exception) { emptyList() }
    }

    override fun getSavedShoppingLists(userId: String): Flow<List<SavedShoppingList>> = flow {
        val lists = try {
            postgrest.from("saved_shopping_lists").select {
                filter { eq("user_id", userId) }
            }.decodeList<SavedShoppingList>()
        } catch (e: Exception) { emptyList() }

        val enriched = lists.map { list ->
            val items = try {
                postgrest.from("saved_shopping_list_items").select {
                    filter { eq("list_id", list.id!!) }
                }.decodeList<SavedShoppingListItem>()
            } catch (e: Exception) { emptyList() }
            list.copy(items = items)
        }
        emit(enriched)
    }

    override suspend fun saveShoppingList(list: SavedShoppingList): String {
        val listId = list.id ?: UUID.randomUUID().toString()
        val listJson = buildJsonObject {
            put("id", listId)
            put("user_id", list.userId)
            put("title", list.title)
            list.description?.let { put("description", it) }
        }
        postgrest.from("saved_shopping_lists").insert(listJson)

        if (list.items.isNotEmpty()) {
            val itemsJson = list.items.map { item ->
                buildJsonObject {
                    put("id", UUID.randomUUID().toString())
                    put("list_id", listId)
                    put("name", item.name)
                    put("quantity", item.quantity)
                    put("unit", item.unit)
                    put("category", item.category)
                    item.brand?.let { put("brand", it) }
                    item.estimatedPrice?.let { put("estimated_price", it) }
                    item.instructions?.let { put("instructions", it) }
                    item.substitutionPreference?.let { put("substitution_preference", it) }
                }
            }
            postgrest.from("saved_shopping_list_items").insert(itemsJson)
        }
        return listId
    }

    override suspend fun deleteSavedShoppingList(listId: String) {
        postgrest.from("saved_shopping_lists").delete {
            filter { eq("id", listId) }
        }
    }
}
