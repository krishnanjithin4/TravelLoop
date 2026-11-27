package com.example.travelloop.domain.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
enum class ShoppingRequestStatus {
    @SerialName("OPEN") OPEN,
    @SerialName("OFFERED") OFFERED,
    @SerialName("COUNTER_OFFERED") COUNTER_OFFERED,
    @SerialName("AMOUNT_AGREED") AMOUNT_AGREED,
    @SerialName("AWAITING_CONFIRMATION") AWAITING_CONFIRMATION,
    @SerialName("ACCEPTED") ACCEPTED,
    @SerialName("SHOPPING") SHOPPING,
    @SerialName("READY_FOR_HANDOVER") READY_FOR_HANDOVER,
    @SerialName("DELIVERED") DELIVERED,
    @SerialName("COMPLETED") COMPLETED,
    @SerialName("CANCELLED") CANCELLED,
    @SerialName("WITHDRAWN") WITHDRAWN,
    @SerialName("DECLINED") DECLINED,
    @SerialName("EXPIRED") EXPIRED
}

enum class LogicalShoppingStatus {
    NOT_REQUESTED,
    PENDING,
    NEGOTIATING,
    ACCEPTED,
    DECLINED,
    CANCELLED,
    COMPLETED
}

val ShoppingRequestStatus?.logicalStatus: LogicalShoppingStatus
    get() = when (this) {
        null -> LogicalShoppingStatus.NOT_REQUESTED
        ShoppingRequestStatus.OPEN, ShoppingRequestStatus.OFFERED -> LogicalShoppingStatus.PENDING
        ShoppingRequestStatus.COUNTER_OFFERED -> LogicalShoppingStatus.NEGOTIATING
        ShoppingRequestStatus.ACCEPTED,
        ShoppingRequestStatus.AMOUNT_AGREED,
        ShoppingRequestStatus.AWAITING_CONFIRMATION,
        ShoppingRequestStatus.SHOPPING,
        ShoppingRequestStatus.READY_FOR_HANDOVER,
        ShoppingRequestStatus.DELIVERED -> LogicalShoppingStatus.ACCEPTED
        ShoppingRequestStatus.DECLINED -> LogicalShoppingStatus.DECLINED
        ShoppingRequestStatus.CANCELLED,
        ShoppingRequestStatus.WITHDRAWN,
        ShoppingRequestStatus.EXPIRED -> LogicalShoppingStatus.CANCELLED
        ShoppingRequestStatus.COMPLETED -> LogicalShoppingStatus.COMPLETED
    }

val ShoppingRequestStatus.isActive: Boolean
    get() = this in listOf(
        ShoppingRequestStatus.OPEN,
        ShoppingRequestStatus.OFFERED,
        ShoppingRequestStatus.COUNTER_OFFERED,
        ShoppingRequestStatus.AMOUNT_AGREED,
        ShoppingRequestStatus.AWAITING_CONFIRMATION,
        ShoppingRequestStatus.ACCEPTED,
        ShoppingRequestStatus.SHOPPING,
        ShoppingRequestStatus.READY_FOR_HANDOVER,
        ShoppingRequestStatus.DELIVERED
    )

@Serializable
enum class ItemStatus {
    @SerialName("PENDING") PENDING,
    @SerialName("FOUND") FOUND,
    @SerialName("UNAVAILABLE") UNAVAILABLE,
    @SerialName("SUBSTITUTION_PROPOSED") SUBSTITUTION_PROPOSED,
    @SerialName("PURCHASED") PURCHASED
}

@Serializable
data class ShoppingRequestItem(
    @SerialName("id") val id: String? = null,
    @SerialName("request_id") val requestId: String? = null,
    @SerialName("name") val name: String,
    @SerialName("quantity") val quantity: String = "1",
    @SerialName("unit") val unit: String = "pcs",
    @SerialName("category") val category: String = "Groceries",
    @SerialName("brand") val brand: String? = null,
    @SerialName("photo_url") val photoUrl: String? = null,
    @SerialName("estimated_price") val estimatedPrice: Double? = null,
    @SerialName("instructions") val instructions: String? = null,
    @SerialName("substitution_preference") val substitutionPreference: String? = "Ask before substituting",
    @SerialName("status") val status: ItemStatus = ItemStatus.PENDING,
    @SerialName("proposed_sub_name") val proposedSubName: String? = null,
    @SerialName("proposed_sub_price") val proposedSubPrice: Double? = null,
    @SerialName("proposed_sub_photo") val proposedSubPhoto: String? = null,
    @SerialName("sub_status") val subStatus: String? = null // PENDING, APPROVED, REJECTED
)

@Serializable
data class ShoppingRequest(
    @SerialName("id") val id: String? = null,
    @SerialName("post_id") val postId: String? = null,
    @SerialName("requester_id") val requesterId: String,
    @SerialName("request_type") val requestType: String = "SHOPPING", // SHOPPING or PICKUP
    @SerialName("status") val status: ShoppingRequestStatus = ShoppingRequestStatus.OPEN,
    
    // Shop / Pickup Location
    @SerialName("shop_name") val shopName: String? = null,
    @SerialName("shop_place_id") val shopPlaceId: String? = null,
    @SerialName("shop_lat") val shopLat: Double? = null,
    @SerialName("shop_lng") val shopLng: Double? = null,
    @SerialName("shop_address") val shopAddress: String? = null,

    // Delivery Location
    @SerialName("delivery_area") val deliveryArea: String? = null,
    @SerialName("delivery_lat") val deliveryLat: Double? = null,
    @SerialName("delivery_lng") val deliveryLng: Double? = null,
    @SerialName("delivery_instructions") val deliveryInstructions: String? = null,
    @SerialName("delivery_timing") val deliveryTiming: String? = "As soon as convenient",
    @SerialName("scheduled_time") val scheduledTime: String? = null,

    // Financials & Counter-Offer Negotiation (Tea Amount)
    @SerialName("estimated_budget") val estimatedBudget: Double? = null,
    @SerialName("actual_total") val actualTotal: Double? = null,
    @SerialName("helper_contribution") val helperContribution: Double? = null, // Stores offered Tea Amount
    @SerialName("counter_contribution") val counterContribution: Double? = null,
    @SerialName("counter_note") val counterNote: String? = null,
    @SerialName("fee_status") val feeStatus: String? = "PROPOSED", // "PROPOSED", "COUNTER_OFFERED", "AGREED"
    @SerialName("currency") val currency: String = "OMR",
    @SerialName("country_code") val countryCode: String = "OM",

    // Mutual Confirmation
    @SerialName("requester_confirmed") val requesterConfirmed: Boolean = false,
    @SerialName("helper_confirmed") val helperConfirmed: Boolean = false,

    // Pickup & Collection specific
    @SerialName("item_name") val itemName: String? = null,
    @SerialName("quantity") val quantity: String? = null,
    @SerialName("item_description") val itemDescription: String? = null,
    @SerialName("pickup_reference") val pickupReference: String? = null,
    @SerialName("item_size") val itemSize: String? = "Medium",
    @SerialName("item_photo_url") val itemPhotoUrl: String? = null,
    
    // Assignment & Handover
    @SerialName("accepted_helper_id") val acceptedHelperId: String? = null,
    @SerialName("confirmation_code") val confirmationCode: String? = null,
    @SerialName("receipt_url") val receiptUrl: String? = null,
    @SerialName("special_notes") val specialNotes: String? = null,

    // Items
    val items: List<ShoppingRequestItem> = emptyList(),

    // Timestamps
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("updated_at") val updatedAt: String? = null,

    // UI Convenience fields (populated dynamically or from joins)
    val requesterName: String? = null,
    val requesterAvatar: String? = null,
    val helperName: String? = null,
    val helperAvatar: String? = null,
    val offersCount: Int = 0
) {
    val teaAmount: Double
        get() = helperContribution ?: 0.0
}
