package com.example.travelloop.ui.screens.post

import com.example.travelloop.domain.model.*
import kotlin.math.*

sealed class PostDraft {
    abstract val type: PostType
    abstract val category: PostCategory
    
    data class Travel(
        override val category: PostCategory = PostCategory.OFFER,
        val subType: TravelSubtype = TravelSubtype.GENERAL,
        val origin: String = "",
        val destination: String = "",
        val originLat: Double? = null,
        val originLng: Double? = null,
        val destLat: Double? = null,
        val destLng: Double? = null,
        val routeInfo: RouteInfo? = null,
        val date: String = "",
        val time: String = "",
        val seatsCount: Int = 1,
        val passengerCount: Int = 1,
        val contribution: String = "",
        val vehicleModel: String = "",
        val hasAc: Boolean = true,
        val luggageType: String = "Cabin",
        val preferences: List<String> = emptyList(),
        val isRecurring: Boolean = false,
        val recurringDays: Set<Weekday> = setOf(Weekday.MONDAY, Weekday.TUESDAY, Weekday.WEDNESDAY, Weekday.THURSDAY, Weekday.FRIDAY),
        val startDate: String = "",
        val endDate: String = "",
        val isOngoing: Boolean = true,
        // Airport
        val airportName: String = "",
        val flightNumber: String = "",
        val isAirportPickup: Boolean = false,
        // Office
        val officeName: String = "",
        // Event
        val eventName: String = ""
    ) : PostDraft() {
        override val type: PostType = PostType.TRAVEL
    }

    data class Parcel(
        override val category: PostCategory = PostCategory.OFFER,
        val origin: String = "",
        val destination: String = "",
        val originLat: Double? = null,
        val originLng: Double? = null,
        val destLat: Double? = null,
        val destLng: Double? = null,
        val routeInfo: RouteInfo? = null,
        val date: String = "",
        val time: String = "",
        val parcelCategory: String = "Documents",
        val size: String = "Medium",
        val weightKg: String = "",
        val dimensions: String = "",
        val isFragile: Boolean = false,
        val isPerishable: Boolean = false,
        val declaredValue: String = "",
        val deliveryFee: String = "",
        val maxDetour: String = "5",
        val instructions: String = "",
        val prohibitedItems: Set<String> = emptySet()
    ) : PostDraft() {
        override val type: PostType = PostType.PARCEL
    }

    data class Shopping(
        override val category: PostCategory = PostCategory.OFFER,
        val shopName: String = "",
        val deliveryArea: String = "",
        val originLat: Double? = null,
        val originLng: Double? = null,
        val destLat: Double? = null,
        val destLng: Double? = null,
        val routeInfo: RouteInfo? = null,
        val maxDetour: String = "5",
        val date: String = "",
        val startTime: String = "",
        val endTime: String = "",
        val isFlexible: Boolean = false,
        val categories: Set<String> = emptySet(),
        val customCategory: String = "",
        val capacityType: String = "Medium order",
        val maxWeight: String = "",
        val maxOrderValue: String = "",
        val contribution: String = "",
        val restrictions: Set<String> = emptySet(),
        val maxRequests: Int = 3,
        val notes: String = ""
    ) : PostDraft() {
        override val type: PostType = PostType.SHOPPING
    }

    data class Announcement(
        val title: String = "",
        val announcementCategory: String = "General",
        val location: String = "",
        val originLat: Double? = null,
        val originLng: Double? = null,
        val radius: Double = 5.0,
        val description: String = "",
        val imageUrl: String? = null,
        val urgency: String = "Normal",
        val startsAt: String = "Now",
        val expiryDate: String = "No expiry",
        val externalLink: String = ""
    ) : PostDraft() {
        override val type: PostType = PostType.OTHER
        override val category: PostCategory = PostCategory.OFFER
    }

    fun calculateDistance(): Double? {
        val (lat1, lon1, lat2, lon2) = when (this) {
            is Travel -> if (originLat != null && originLng != null && destLat != null && destLng != null) 
                listOf(originLat, originLng, destLat, destLng) else return null
            is Parcel -> if (originLat != null && originLng != null && destLat != null && destLng != null) 
                listOf(originLat, originLng, destLat, destLng) else return null
            is Shopping -> if (originLat != null && originLng != null && destLat != null && destLng != null) 
                listOf(originLat, originLng, destLat, destLng) else return null
            is Announcement -> return null
        }

        val r = 6371.0 // Earth radius in km
        val dLat = Math.toRadians(lat2!! - lat1!!)
        val dLon = Math.toRadians(lon2!! - lon1!!)
        val a = sin(dLat / 2) * sin(dLat / 2) +
                cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
                sin(dLon / 2) * sin(dLon / 2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return r * c
    }
}
