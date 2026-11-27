package com.example.travelloop.domain.model

import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.*

object TravelDetailsSerializer : KSerializer<TravelDetails?> {
    override val descriptor: SerialDescriptor = PrimitiveSerialDescriptor("TravelDetailsSerializer", PrimitiveKind.STRING)
    override fun serialize(encoder: Encoder, value: TravelDetails?) {
        if (value != null) encoder.encodeSerializableValue(TravelDetails.serializer(), value) else encoder.encodeNull()
    }
    override fun deserialize(decoder: Decoder): TravelDetails? {
        return try {
            val jsonDecoder = decoder as? JsonDecoder ?: return null
            val element = jsonDecoder.decodeJsonElement()
            val json = Json { ignoreUnknownKeys = true; isLenient = true }
            when (element) {
                is JsonArray -> if (element.isNotEmpty()) json.decodeFromJsonElement(TravelDetails.serializer(), element[0]) else null
                is JsonObject -> json.decodeFromJsonElement(TravelDetails.serializer(), element)
                else -> null
            }
        } catch (e: Exception) { null }
    }
}

object ParcelDetailsSerializer : KSerializer<ParcelDetails?> {
    override val descriptor: SerialDescriptor = PrimitiveSerialDescriptor("ParcelDetailsSerializer", PrimitiveKind.STRING)
    override fun serialize(encoder: Encoder, value: ParcelDetails?) {
        if (value != null) encoder.encodeSerializableValue(ParcelDetails.serializer(), value) else encoder.encodeNull()
    }
    override fun deserialize(decoder: Decoder): ParcelDetails? {
        return try {
            val jsonDecoder = decoder as? JsonDecoder ?: return null
            val element = jsonDecoder.decodeJsonElement()
            val json = Json { ignoreUnknownKeys = true; isLenient = true }
            when (element) {
                is JsonArray -> if (element.isNotEmpty()) json.decodeFromJsonElement(ParcelDetails.serializer(), element[0]) else null
                is JsonObject -> json.decodeFromJsonElement(ParcelDetails.serializer(), element)
                else -> null
            }
        } catch (e: Exception) { null }
    }
}

object ShoppingOfferDetailsSerializer : KSerializer<ShoppingOfferDetails?> {
    override val descriptor: SerialDescriptor = PrimitiveSerialDescriptor("ShoppingOfferDetailsSerializer", PrimitiveKind.STRING)
    override fun serialize(encoder: Encoder, value: ShoppingOfferDetails?) {
        if (value != null) encoder.encodeSerializableValue(ShoppingOfferDetails.serializer(), value) else encoder.encodeNull()
    }
    override fun deserialize(decoder: Decoder): ShoppingOfferDetails? {
        return try {
            val jsonDecoder = decoder as? JsonDecoder ?: return null
            val element = jsonDecoder.decodeJsonElement()
            val json = Json { ignoreUnknownKeys = true; isLenient = true }
            when (element) {
                is JsonArray -> if (element.isNotEmpty()) json.decodeFromJsonElement(ShoppingOfferDetails.serializer(), element[0]) else null
                is JsonObject -> json.decodeFromJsonElement(ShoppingOfferDetails.serializer(), element)
                else -> null
            }
        } catch (e: Exception) { null }
    }
}

object AnnouncementDetailsSerializer : KSerializer<AnnouncementDetails?> {
    override val descriptor: SerialDescriptor = PrimitiveSerialDescriptor("AnnouncementDetailsSerializer", PrimitiveKind.STRING)
    override fun serialize(encoder: Encoder, value: AnnouncementDetails?) {
        if (value != null) encoder.encodeSerializableValue(AnnouncementDetails.serializer(), value) else encoder.encodeNull()
    }
    override fun deserialize(decoder: Decoder): AnnouncementDetails? {
        return try {
            val jsonDecoder = decoder as? JsonDecoder ?: return null
            val element = jsonDecoder.decodeJsonElement()
            val json = Json { ignoreUnknownKeys = true; isLenient = true }
            when (element) {
                is JsonArray -> if (element.isNotEmpty()) json.decodeFromJsonElement(AnnouncementDetails.serializer(), element[0]) else null
                is JsonObject -> json.decodeFromJsonElement(AnnouncementDetails.serializer(), element)
                else -> null
            }
        } catch (e: Exception) { null }
    }
}

@Serializable
enum class PostType {
    @SerialName("TRAVEL") TRAVEL,
    @SerialName("PARCEL") PARCEL,
    @SerialName("SHOPPING") SHOPPING,
    @SerialName("OTHER") OTHER
}

@Serializable
enum class PostCategory {
    @SerialName("OFFER") OFFER,
    @SerialName("NEED") NEED
}

@Serializable
enum class TravelSubtype {
    @SerialName("GENERAL") GENERAL,
    @SerialName("AIRPORT") AIRPORT,
    @SerialName("OFFICE") OFFICE,
    @SerialName("EVENT") EVENT,
    @SerialName("TOURIST") TOURIST,
    @SerialName("COMMUNITY") COMMUNITY
}

@Serializable
enum class Weekday {
    @SerialName("MONDAY") MONDAY,
    @SerialName("TUESDAY") TUESDAY,
    @SerialName("WEDNESDAY") WEDNESDAY,
    @SerialName("THURSDAY") THURSDAY,
    @SerialName("FRIDAY") FRIDAY,
    @SerialName("SATURDAY") SATURDAY,
    @SerialName("SUNDAY") SUNDAY;

    val shortName: String
        get() = when (this) {
            MONDAY -> "Mon"
            TUESDAY -> "Tue"
            WEDNESDAY -> "Wed"
            THURSDAY -> "Thu"
            FRIDAY -> "Fri"
            SATURDAY -> "Sat"
            SUNDAY -> "Sun"
        }
}

@Serializable
data class RouteInfo(
    val distanceMeters: Int,
    val durationSeconds: Int,
    val encodedPolyline: String? = null,
    val originName: String? = null,
    val destinationName: String? = null
)

@Serializable
data class Post(
    @SerialName("id") val id: String? = null,
    @SerialName("user_id") val userId: String,
    @SerialName("type") val type: PostType,
    @SerialName("category") val category: PostCategory,
    @SerialName("status") val status: String = "Active",
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("updated_at") val updatedAt: String? = null,
    
    // Core summary fields for list view
    @SerialName("title") val title: String? = null,
    @SerialName("origin") val origin: String? = null,
    @SerialName("destination") val destination: String? = null,
    @SerialName("scheduled_time") val scheduledTime: String? = null,
    @SerialName("contribution_amount") val rawContributionAmount: Double? = null,
    @SerialName("vehicle_model") val rawVehicleModel: String? = null,
    @SerialName("seats_available") val rawSeatsAvailable: Int? = null,
    @SerialName("country_code") val countryCode: String? = "OM",
    @SerialName("currency_code") val currencyCode: String? = "OMR",
    
    // Details (Composition)
    @Serializable(with = TravelDetailsSerializer::class)
    @SerialName("travel_details")
    val travelDetails: TravelDetails? = null,

    @Serializable(with = ParcelDetailsSerializer::class)
    @SerialName("parcel_details")
    val parcelDetails: ParcelDetails? = null,

    @Serializable(with = ShoppingOfferDetailsSerializer::class)
    @SerialName("shopping_offer_details")
    val shoppingDetails: ShoppingOfferDetails? = null,

    @Serializable(with = AnnouncementDetailsSerializer::class)
    @SerialName("announcement_details")
    val announcementDetails: AnnouncementDetails? = null
) {
    val contributionAmount: Double?
        get() = when (type) {
            PostType.TRAVEL -> travelDetails?.contributionAmount ?: rawContributionAmount
            PostType.PARCEL -> parcelDetails?.deliveryFee ?: rawContributionAmount
            PostType.SHOPPING -> shoppingDetails?.helperContribution ?: rawContributionAmount
            else -> rawContributionAmount
        }

    val contributionFormatted: String
        get() = com.example.travelloop.ui.util.CountryManager.formatAmount(contributionAmount, currencyCode ?: "OMR")

    val departureDate: String?
        get() = scheduledTime?.split(" · ")?.firstOrNull()?.trim()

    val subType: TravelSubtype?
        get() = travelDetails?.subType

    val vehicleModel: String?
        get() = travelDetails?.vehicleModel ?: rawVehicleModel

    val seatsAvailable: Int?
        get() = rawSeatsAvailable ?: travelDetails?.seatsCount

    val totalCapacity: Int
        get() = travelDetails?.seatsCount ?: rawSeatsAvailable ?: 5

    val languages: List<String>
        get() = travelDetails?.preferences ?: emptyList()

    val description: String?
        get() = when (type) {
            PostType.PARCEL -> parcelDetails?.handlingInstructions
            PostType.TRAVEL -> travelDetails?.preferences?.joinToString(", ")
            else -> null
        }

    // Shopping Helpers
    val acceptedShoppingCategories: List<String>
        get() = shoppingDetails?.acceptedCategories ?: emptyList()

    val restrictions: List<String>
        get() = shoppingDetails?.restrictions ?: emptyList()

    val shoppingLocationName: String?
        get() = shoppingDetails?.locationName

    val deliveryArea: String?
        get() = shoppingDetails?.deliveryArea

    val maxDetourKm: Double?
        get() = shoppingDetails?.maxDetourKm

    val maxRequests: Int?
        get() = shoppingDetails?.maxRequests

    val capacityType: String?
        get() = shoppingDetails?.capacityType

    val isLiveEnabled: Boolean
        get() = false

    val acceptedRequestsCount: Int
        get() = 0

    val routeInfo: RouteInfo?
        get() = travelDetails?.routeInfo ?: parcelDetails?.routeInfo ?: shoppingDetails?.routeInfo

    val distanceKm: String?
        get() = routeInfo?.let {
            val km = it.distanceMeters / 1000.0
            if (km < 10) String.format("%.1f km", km) else "${km.toInt()} km"
        }

    val durationText: String?
        get() = routeInfo?.let {
            val mins = it.durationSeconds / 60
            if (mins < 60) "≈ $mins min"
            else {
                val hrs = mins / 60
                val remainingMins = mins % 60
                if (remainingMins == 0) "$hrs hr" else "$hrs hr $remainingMins min"
            }
        }
}

@Serializable
data class TravelDetails(
    @SerialName("sub_type") val subType: TravelSubtype = TravelSubtype.GENERAL,
    @SerialName("origin_lat") val originLat: Double? = null,
    @SerialName("origin_lng") val originLng: Double? = null,
    @SerialName("dest_lat") val destLat: Double? = null,
    @SerialName("dest_lng") val destLng: Double? = null,
    @SerialName("route_info") val routeInfo: RouteInfo? = null,
    @SerialName("seats_count") val seatsCount: Int = 1,
    @SerialName("passenger_count") val passengerCount: Int = 1,
    @SerialName("contribution_amount") val contributionAmount: Double? = null,
    @SerialName("vehicle_model") val vehicleModel: String? = null,
    @SerialName("has_ac") val hasAc: Boolean = true,
    @SerialName("luggage_type") val luggageType: String? = null,
    @SerialName("preferences") val preferences: List<String> = emptyList(),
    @SerialName("is_recurring") val isRecurring: Boolean = false,
    @SerialName("recurring_days") val recurringDays: List<Weekday> = emptyList(),
    @SerialName("start_date") val startDate: String? = null,
    @SerialName("end_date") val endDate: String? = null,
    
    // Subtype specific
    @SerialName("airport_name") val airportName: String? = null,
    @SerialName("flight_number") val flightNumber: String? = null,
    @SerialName("office_name") val officeName: String? = null,
    @SerialName("event_name") val eventName: String? = null,
    @SerialName("is_airport_pickup") val isAirportPickup: Boolean = false
)

@Serializable
data class ParcelDetails(
    @SerialName("parcel_category") val category: String,
    @SerialName("size") val size: String,
    @SerialName("origin_lat") val originLat: Double? = null,
    @SerialName("origin_lng") val originLng: Double? = null,
    @SerialName("dest_lat") val destLat: Double? = null,
    @SerialName("dest_lng") val destLng: Double? = null,
    @SerialName("route_info") val routeInfo: RouteInfo? = null,
    @SerialName("weight_kg") val weightKg: Double? = null,
    @SerialName("dimensions") val dimensions: String? = null,
    @SerialName("is_fragile") val isFragile: Boolean = false,
    @SerialName("is_perishable") val isPerishable: Boolean = false,
    @SerialName("declared_value") val declaredValue: Double? = null,
    @SerialName("delivery_fee") val deliveryFee: Double? = null,
    @SerialName("max_detour_km") val maxDetourKm: Double? = null,
    @SerialName("handling_instructions") val handlingInstructions: String? = null,
    @SerialName("prohibited_items") val prohibitedItems: List<String> = emptyList()
)

@Serializable
data class ShoppingOfferDetails(
    @SerialName("location_name") val locationName: String,
    @SerialName("delivery_area") val deliveryArea: String,
    @SerialName("starting_area") val startingArea: String? = null,
    @SerialName("delivery_areas_list") val deliveryAreasList: List<String> = emptyList(),
    @SerialName("availability_type") val availabilityType: String = "NOW", // "NOW" or "LATER"
    @SerialName("is_already_at_shop") val isAlreadyAtShop: Boolean = false,
    @SerialName("planned_arrival_time") val plannedArrivalTime: String? = null,
    @SerialName("expiry_timestamp") val expiryTimestamp: String? = null,
    @SerialName("helper_notes") val helperNotes: String? = null,
    @SerialName("origin_lat") val originLat: Double? = null,
    @SerialName("origin_lng") val originLng: Double? = null,
    @SerialName("dest_lat") val destLat: Double? = null,
    @SerialName("dest_lng") val destLng: Double? = null,
    @SerialName("route_info") val routeInfo: RouteInfo? = null,
    @SerialName("max_detour_km") val maxDetourKm: Double? = 5.0,
    @SerialName("availability_end_time") val availabilityEndTime: String? = null,
    @SerialName("accepted_categories") val acceptedCategories: List<String> = emptyList(),
    @SerialName("capacity_type") val capacityType: String = "Regular groceries",
    @SerialName("max_order_value") val maxOrderValue: Double? = null,
    @SerialName("helper_contribution") val helperContribution: Double? = null,
    @SerialName("restrictions") val restrictions: List<String> = emptyList(),
    @SerialName("max_requests") val maxRequests: Int = 1
)

@Serializable
data class AnnouncementDetails(
    @SerialName("title") val title: String,
    @SerialName("category") val category: String,
    @SerialName("description") val description: String,
    @SerialName("urgency") val urgency: String = "Normal",
    @SerialName("location_name") val locationName: String? = null,
    @SerialName("origin_lat") val originLat: Double? = null,
    @SerialName("origin_lng") val originLng: Double? = null,
    @SerialName("radius_km") val radiusKm: Double? = 5.0,
    @SerialName("image_url") val imageUrl: String? = null,
    @SerialName("starts_at") val startsAt: String? = null,
    @SerialName("expiry_time") val expiryTime: String? = null,
    @SerialName("external_link") val externalLink: String? = null
)
