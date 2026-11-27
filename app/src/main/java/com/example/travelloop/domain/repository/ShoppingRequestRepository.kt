package com.example.travelloop.domain.repository

import com.example.travelloop.domain.model.*
import kotlinx.coroutines.flow.Flow

interface ShoppingRequestRepository {
    suspend fun createRequest(request: ShoppingRequest): String
    suspend fun getRequestById(id: String): ShoppingRequest?
    fun getOpenRequests(countryCode: String, typeFilter: String? = null): Flow<List<ShoppingRequest>>
    fun getSentRequests(userId: String): Flow<List<ShoppingRequest>>
    fun getHelpingRequests(userId: String): Flow<List<ShoppingRequest>>
    fun getReceivedRequestsForPost(postId: String): Flow<List<ShoppingRequest>>

    suspend fun updateRequestStatus(id: String, status: ShoppingRequestStatus)
    suspend fun updateItemStatus(
        itemId: String,
        status: ItemStatus,
        subName: String? = null,
        subPrice: Double? = null,
        subStatus: String? = null
    )
    suspend fun updateActualAmount(id: String, amount: Double, receiptUrl: String?)
    suspend fun proposeCounterFee(requestId: String, counterFee: Double, note: String?)

    // Offers
    suspend fun createHelperOffer(offer: ShoppingHelperOffer)
    fun getOffersForRequest(requestId: String): Flow<List<ShoppingHelperOffer>>
    suspend fun acceptHelperOffer(requestId: String, offerId: String, helperId: String)

    // Delivery Confirmation
    suspend fun generateConfirmationCode(requestId: String): String
    suspend fun confirmHandover(requestId: String, code: String): Boolean

    // Reviews
    suspend fun submitReview(review: ShoppingReview)
    suspend fun getReviewsForUser(userId: String): List<ShoppingReview>

    // Lookup & Fetching
    suspend fun getRequestForPostAndUser(postId: String, userId: String): ShoppingRequest?

    // Tea Amount Negotiation & Mutual Confirmation
    suspend fun submitTeaAmountProposal(requestId: String, senderId: String, amount: Double, note: String?, status: String)
    fun getNegotiationHistory(requestId: String): Flow<List<ShoppingNegotiation>>
    suspend fun confirmShoppingAssignment(requestId: String, userId: String): ShoppingRequest?
    suspend fun withdrawRequest(requestId: String)
    suspend fun declineRequest(requestId: String)

    // Saved Shopping Lists
    fun getSavedShoppingLists(userId: String): Flow<List<SavedShoppingList>>
    suspend fun saveShoppingList(list: SavedShoppingList): String
    suspend fun deleteSavedShoppingList(listId: String)
}
