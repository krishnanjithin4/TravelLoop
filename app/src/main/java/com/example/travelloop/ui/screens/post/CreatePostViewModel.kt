package com.example.travelloop.ui.screens.post

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.travelloop.domain.model.*
import com.example.travelloop.domain.repository.AuthRepository
import com.example.travelloop.domain.repository.PostRepository
import com.example.travelloop.domain.repository.SavedPlaceRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed class CreatePostState {
    object Idle : CreatePostState()
    object Loading : CreatePostState()
    object Success : CreatePostState()
    data class Error(val message: String) : CreatePostState()
}

data class CreatePostUiState(
    val currentStep: Int = 1,
    val selectedServiceType: PostType? = null,
    val draft: PostDraft? = null,
    val status: CreatePostState = CreatePostState.Idle
)

@HiltViewModel
class CreatePostViewModel @Inject constructor(
    private val postRepository: PostRepository,
    private val authRepository: AuthRepository,
    private val savedPlaceRepository: SavedPlaceRepository,
    private val directionsService: com.example.travelloop.data.location.DirectionsService
) : ViewModel() {

    private val _uiState = MutableStateFlow(CreatePostUiState())
    val uiState = _uiState.asStateFlow()

    private val _savedPlaces = MutableStateFlow<List<SavedPlace>>(emptyList())
    val savedPlaces = _savedPlaces.asStateFlow()

    init {
        loadSavedPlaces()
    }

    fun selectServiceType(type: PostType) {
        _uiState.value = _uiState.value.copy(selectedServiceType = type)
    }

    fun startServiceFlow() {
        val type = _uiState.value.selectedServiceType ?: return
        val draft = when (type) {
            PostType.TRAVEL -> PostDraft.Travel()
            PostType.PARCEL -> PostDraft.Parcel()
            PostType.SHOPPING -> PostDraft.Shopping()
            PostType.OTHER -> PostDraft.Announcement()
        }
        _uiState.value = _uiState.value.copy(draft = draft)
    }

    fun setDraft(draft: PostDraft) {
        _uiState.value = _uiState.value.copy(draft = draft)
    }

    fun updateDraft(update: (PostDraft) -> PostDraft) {
        val currentDraft = _uiState.value.draft ?: return
        val newDraft = update(currentDraft)
        _uiState.value = _uiState.value.copy(draft = newDraft)
        
        // Fetch route if endpoints changed and are valid
        fetchRouteIfPossible(currentDraft, newDraft)
    }

    private fun fetchRouteIfPossible(old: PostDraft, new: PostDraft) {
        val oldEndpoints = getEndpoints(old)
        val newEndpoints = getEndpoints(new)
        
        if (newEndpoints != null && oldEndpoints != newEndpoints) {
            viewModelScope.launch {
                val routeInfo = directionsService.getRoute(
                    com.google.android.gms.maps.model.LatLng(newEndpoints.first.latitude, newEndpoints.first.longitude),
                    com.google.android.gms.maps.model.LatLng(newEndpoints.second.latitude, newEndpoints.second.longitude)
                )
                routeInfo?.let { info ->
                    _uiState.value = _uiState.value.copy(
                        draft = when (val d = _uiState.value.draft) {
                            is PostDraft.Travel -> d.copy(routeInfo = info)
                            is PostDraft.Parcel -> d.copy(routeInfo = info)
                            is PostDraft.Shopping -> d.copy(routeInfo = info)
                            else -> d
                        }
                    )
                }
            }
        }
    }

    private data class Endpoints(val first: com.google.android.gms.maps.model.LatLng, val second: com.google.android.gms.maps.model.LatLng)

    private fun getEndpoints(draft: PostDraft): Endpoints? {
        return when (draft) {
            is PostDraft.Travel -> {
                if (draft.originLat != null && draft.originLng != null && draft.destLat != null && draft.destLng != null) {
                    Endpoints(
                        com.google.android.gms.maps.model.LatLng(draft.originLat, draft.originLng),
                        com.google.android.gms.maps.model.LatLng(draft.destLat, draft.destLng)
                    )
                } else null
            }
            is PostDraft.Parcel -> {
                if (draft.originLat != null && draft.originLng != null && draft.destLat != null && draft.destLng != null) {
                    Endpoints(
                        com.google.android.gms.maps.model.LatLng(draft.originLat, draft.originLng),
                        com.google.android.gms.maps.model.LatLng(draft.destLat, draft.destLng)
                    )
                } else null
            }
            is PostDraft.Shopping -> {
                if (draft.originLat != null && draft.originLng != null && draft.destLat != null && draft.destLng != null) {
                    Endpoints(
                        com.google.android.gms.maps.model.LatLng(draft.originLat, draft.originLng),
                        com.google.android.gms.maps.model.LatLng(draft.destLat, draft.destLng)
                    )
                } else null
            }
            else -> null
        }
    }

    fun nextStep() {
        if (_uiState.value.currentStep < 4) {
            _uiState.value = _uiState.value.copy(currentStep = _uiState.value.currentStep + 1)
        }
    }

    fun prevStep() {
        if (_uiState.value.currentStep > 1) {
            _uiState.value = _uiState.value.copy(currentStep = _uiState.value.currentStep - 1)
        }
    }

    fun backToServiceSelection() {
        _uiState.value = _uiState.value.copy(draft = null, currentStep = 1, status = CreatePostState.Idle)
    }

    fun clearError() {
        if (_uiState.value.status is CreatePostState.Error) {
            _uiState.value = _uiState.value.copy(status = CreatePostState.Idle)
        }
    }

    fun reset() {
        _uiState.value = CreatePostUiState()
    }

    private fun loadSavedPlaces() {
        viewModelScope.launch {
            val user = authRepository.currentUser.firstOrNull()
            if (user != null) {
                _savedPlaces.value = savedPlaceRepository.getSavedPlaces(user.id)
            }
        }
    }

    fun publishPost() {
        val draft = _uiState.value.draft ?: return
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(status = CreatePostState.Loading)
            try {
                println("TravelLoop: Starting publish process...")
                val user = authRepository.getCurrentUser() ?: authRepository.currentUser.firstOrNull()
                
                if (user == null) {
                    println("TravelLoop: User not found in session")
                    _uiState.value = _uiState.value.copy(status = CreatePostState.Error("Your session has expired. Please sign in again."))
                    return@launch
                }
                
                // Past departure validation
                if (!isDepartureInFuture(draft)) {
                    _uiState.value = _uiState.value.copy(status = CreatePostState.Error("Departure date and time must be in the future."))
                    return@launch
                }

                println("TravelLoop: User ID: ${user.id}")
                val post = mapDraftToPost(draft, user.id)
                println("TravelLoop: Mapped post type: ${post.type}")
                
                postRepository.createPost(post)
                println("TravelLoop: Repository call success")
                _uiState.value = _uiState.value.copy(status = CreatePostState.Success)
            } catch (e: Exception) {
                println("TravelLoop: Publish process caught exception: ${e.message}")
                e.printStackTrace()
                _uiState.value = _uiState.value.copy(status = CreatePostState.Error(e.localizedMessage ?: "Failed to create post"))
            }
        }
    }

    private fun isDepartureInFuture(draft: PostDraft): Boolean {
        val (dateStr, timeStr) = when (draft) {
            is PostDraft.Travel -> draft.date to draft.time
            is PostDraft.Parcel -> draft.date to draft.time
            is PostDraft.Shopping -> draft.date to draft.startTime
            is PostDraft.Announcement -> return true
        }
        
        return try {
            val sdf = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", java.util.Locale.getDefault())
            val departureDate = sdf.parse("$dateStr $timeStr")
            val now = java.util.Date()
            departureDate == null || departureDate.after(now)
        } catch (e: Exception) {
            true
        }
    }

    private fun mapDraftToPost(draft: PostDraft, userId: String): Post {
        return when (draft) {
            is PostDraft.Travel -> Post(
                userId = userId,
                type = PostType.TRAVEL,
                category = draft.category,
                origin = draft.origin.ifBlank { "Origin" },
                destination = draft.destination.ifBlank { "Destination" },
                scheduledTime = "${draft.date} · ${draft.time}".ifBlank { "Scheduled Time" },
                travelDetails = TravelDetails(
                    subType = draft.subType,
                    originLat = draft.originLat,
                    originLng = draft.originLng,
                    destLat = draft.destLat,
                    destLng = draft.destLng,
                    routeInfo = draft.routeInfo,
                    seatsCount = draft.seatsCount,
                    passengerCount = draft.passengerCount,
                    contributionAmount = draft.contribution.toDoubleOrNull(),
                    vehicleModel = draft.vehicleModel,
                    hasAc = draft.hasAc,
                    luggageType = draft.luggageType,
                    preferences = draft.preferences,
                    isRecurring = draft.isRecurring,
                    recurringDays = draft.recurringDays.toList(),
                    startDate = draft.startDate,
                    endDate = if (draft.isOngoing) null else draft.endDate,
                    airportName = draft.airportName,
                    flightNumber = draft.flightNumber,
                    officeName = draft.officeName,
                    eventName = draft.eventName,
                    isAirportPickup = draft.isAirportPickup
                )
            )
            is PostDraft.Parcel -> Post(
                userId = userId,
                type = PostType.PARCEL,
                category = draft.category,
                origin = draft.origin.ifBlank { "Pickup Location" },
                destination = draft.destination.ifBlank { "Drop Location" },
                scheduledTime = "${draft.date} · ${draft.time}".ifBlank { "Scheduled Time" },
                parcelDetails = ParcelDetails(
                    category = draft.parcelCategory,
                    size = draft.size,
                    originLat = draft.originLat,
                    originLng = draft.originLng,
                    destLat = draft.destLat,
                    destLng = draft.destLng,
                    routeInfo = draft.routeInfo,
                    weightKg = draft.weightKg.toDoubleOrNull(),
                    dimensions = draft.dimensions,
                    isFragile = draft.isFragile,
                    isPerishable = draft.isPerishable,
                    declaredValue = draft.declaredValue.toDoubleOrNull(),
                    deliveryFee = draft.deliveryFee.toDoubleOrNull(),
                    maxDetourKm = draft.maxDetour.toDoubleOrNull(),
                    handlingInstructions = draft.instructions,
                    prohibitedItems = draft.prohibitedItems.toList()
                )
            )
            is PostDraft.Shopping -> Post(
                userId = userId,
                type = PostType.SHOPPING,
                category = draft.category,
                origin = draft.shopName.ifBlank { "Store Location" },
                destination = draft.deliveryArea.ifBlank { "Delivery Area" },
                scheduledTime = "${draft.date} · ${draft.startTime} – ${draft.endTime}".ifBlank { "Scheduled Time" },
                shoppingDetails = ShoppingOfferDetails(
                    locationName = draft.shopName,
                    deliveryArea = draft.deliveryArea,
                    originLat = draft.originLat,
                    originLng = draft.originLng,
                    destLat = draft.destLat,
                    destLng = draft.destLng,
                    routeInfo = draft.routeInfo,
                    maxDetourKm = draft.maxDetour.toDoubleOrNull(),
                    availabilityEndTime = draft.endTime,
                    acceptedCategories = draft.categories.toList().map { if (it == "Other") draft.customCategory else it },
                    capacityType = draft.capacityType,
                    maxOrderValue = draft.maxOrderValue.toDoubleOrNull(),
                    helperContribution = draft.contribution.toDoubleOrNull(),
                    restrictions = draft.restrictions.toList(),
                    maxRequests = draft.maxRequests
                )
            )
            is PostDraft.Announcement -> Post(
                userId = userId,
                type = PostType.OTHER,
                category = PostCategory.OFFER,
                title = draft.title,
                origin = draft.location.ifBlank { "Community Location" },
                destination = "Community Location",
                scheduledTime = draft.expiryDate.ifBlank { "Active" },
                announcementDetails = AnnouncementDetails(
                    title = draft.title,
                    category = draft.announcementCategory,
                    description = draft.description,
                    urgency = draft.urgency,
                    locationName = draft.location,
                    originLat = draft.originLat,
                    originLng = draft.originLng,
                    radiusKm = draft.radius,
                    imageUrl = draft.imageUrl,
                    startsAt = draft.startsAt,
                    expiryTime = draft.expiryDate,
                    externalLink = draft.externalLink
                )
            )
        }
    }
}
