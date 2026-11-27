package com.example.travelloop.ui.screens.shoploop

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.travelloop.domain.model.*
import com.example.travelloop.domain.repository.AuthRepository
import com.example.travelloop.domain.repository.PostRepository
import com.example.travelloop.domain.repository.ShoppingRequestRepository
import com.example.travelloop.ui.screens.post.PostDraft
import com.example.travelloop.ui.util.CountryManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ShopLoopUiState(
    val currentUserId: String = "",
    val activeCountryCode: String = "OM",
    val draftRequest: ShoppingRequest = ShoppingRequest(requesterId = ""),
    val exploreRequests: List<ShoppingRequest> = emptyList(),
    val sentRequests: List<ShoppingRequest> = emptyList(),
    val helpingRequests: List<ShoppingRequest> = emptyList(),
    val savedLists: List<SavedShoppingList> = emptyList(),
    val selectedRequest: ShoppingRequest? = null,
    val selectedRequestOffers: List<ShoppingHelperOffer> = emptyList(),
    val selectedFilter: String = "ALL",
    val isLoading: Boolean = false,
    val isPublishing: Boolean = false,
    val errorMessage: String? = null,
    val successMessage: String? = null
)

@HiltViewModel
class ShopLoopViewModel @Inject constructor(
    private val shoppingRequestRepository: ShoppingRequestRepository,
    private val authRepository: AuthRepository,
    private val postRepository: PostRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(ShopLoopUiState())
    val uiState = _uiState.asStateFlow()

    init {
        initializeUser()
    }

    private fun initializeUser() {
        viewModelScope.launch {
            val user = authRepository.getCurrentUser() ?: authRepository.currentUser.firstOrNull()
            val userId = user?.id ?: ""
            val country = CountryManager.activeCountry.code
            _uiState.value = _uiState.value.copy(
                currentUserId = userId,
                activeCountryCode = country,
                draftRequest = ShoppingRequest(
                    requesterId = userId,
                    currency = CountryManager.activeCountry.currencyCode,
                    countryCode = country
                )
            )
            loadData(userId, country)
        }
    }

    fun refreshData() {
        val userId = _uiState.value.currentUserId
        val country = CountryManager.activeCountry.code
        loadData(userId, country)
    }

    private fun loadData(userId: String, country: String) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true)

            // Open requests for discovery
            shoppingRequestRepository.getOpenRequests(country, _uiState.value.selectedFilter)
                .catch { e -> e.printStackTrace() }
                .collect { list ->
                    _uiState.value = _uiState.value.copy(exploreRequests = list, isLoading = false)
                }
        }

        viewModelScope.launch {
            if (userId.isNotBlank()) {
                shoppingRequestRepository.getSentRequests(userId)
                    .catch { e -> e.printStackTrace() }
                    .collect { list ->
                        _uiState.value = _uiState.value.copy(sentRequests = list)
                    }
            }
        }

        viewModelScope.launch {
            if (userId.isNotBlank()) {
                shoppingRequestRepository.getHelpingRequests(userId)
                    .catch { e -> e.printStackTrace() }
                    .collect { list ->
                        _uiState.value = _uiState.value.copy(helpingRequests = list)
                    }
            }
        }

        viewModelScope.launch {
            if (userId.isNotBlank()) {
                shoppingRequestRepository.getSavedShoppingLists(userId)
                    .catch { e -> e.printStackTrace() }
                    .collect { list ->
                        _uiState.value = _uiState.value.copy(savedLists = list)
                    }
            }
        }
    }

    fun setFilter(filter: String) {
        _uiState.value = _uiState.value.copy(selectedFilter = filter)
        loadData(_uiState.value.currentUserId, _uiState.value.activeCountryCode)
    }

    fun updateDraftRequest(update: (ShoppingRequest) -> ShoppingRequest) {
        _uiState.value = _uiState.value.copy(draftRequest = update(_uiState.value.draftRequest))
    }

    fun publishShoppingRequest(onSuccess: (String) -> Unit) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isPublishing = true, errorMessage = null)
            try {
                val userId = _uiState.value.currentUserId.ifBlank {
                    authRepository.getCurrentUser()?.id ?: ""
                }
                val req = _uiState.value.draftRequest.copy(requesterId = userId)
                val requestId = shoppingRequestRepository.createRequest(req)

                _uiState.value = _uiState.value.copy(
                    isPublishing = false,
                    successMessage = "Request published successfully!",
                    draftRequest = ShoppingRequest(requesterId = userId)
                )
                refreshData()
                onSuccess(requestId)
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isPublishing = false,
                    errorMessage = e.localizedMessage ?: "Failed to publish request"
                )
            }
        }
    }

    fun publishHelperOffer(
        availabilityType: String = "NOW",
        startingArea: String? = null,
        shopName: String,
        deliveryAreasList: List<String>,
        isAlreadyAtShop: Boolean = false,
        plannedArrivalTime: String? = null,
        timing: String,
        expiryTimestamp: String? = null,
        maxRequests: Int = 1,
        capacityType: String = "Regular groceries",
        restrictions: List<String> = emptyList(),
        helperNotes: String? = null,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isPublishing = true)
            try {
                val userId = _uiState.value.currentUserId
                val mainDeliveryArea = deliveryAreasList.firstOrNull() ?: "Nearby areas"
                val post = Post(
                    userId = userId,
                    type = PostType.SHOPPING,
                    category = PostCategory.OFFER,
                    origin = shopName,
                    destination = mainDeliveryArea,
                    scheduledTime = timing,
                    shoppingDetails = ShoppingOfferDetails(
                        locationName = shopName,
                        deliveryArea = mainDeliveryArea,
                        startingArea = startingArea,
                        deliveryAreasList = deliveryAreasList,
                        availabilityType = availabilityType,
                        isAlreadyAtShop = isAlreadyAtShop,
                        plannedArrivalTime = plannedArrivalTime,
                        expiryTimestamp = expiryTimestamp,
                        helperNotes = helperNotes,
                        capacityType = capacityType,
                        restrictions = restrictions,
                        maxRequests = maxRequests
                    )
                )
                postRepository.createPost(post)
                _uiState.value = _uiState.value.copy(isPublishing = false, successMessage = "Shopping offer published!")
                refreshData()
                onSuccess()
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(isPublishing = false, errorMessage = e.localizedMessage ?: "Failed to publish offer")
            }
        }
    }

    fun selectRequest(requestId: String) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true)
            val req = shoppingRequestRepository.getRequestById(requestId)
            _uiState.value = _uiState.value.copy(selectedRequest = req, isLoading = false)

            if (req != null) {
                shoppingRequestRepository.getOffersForRequest(requestId).collect { offers ->
                    _uiState.value = _uiState.value.copy(selectedRequestOffers = offers)
                }
            }
        }
    }

    fun submitHelperOffer(requestId: String, expectedShoppingTime: String, notes: String, contribution: Double, onSuccess: () -> Unit) {
        viewModelScope.launch {
            try {
                val offer = ShoppingHelperOffer(
                    requestId = requestId,
                    helperId = _uiState.value.currentUserId,
                    expectedShoppingTime = expectedShoppingTime,
                    notes = notes,
                    requestedContribution = contribution
                )
                shoppingRequestRepository.createHelperOffer(offer)
                selectRequest(requestId)
                onSuccess()
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun acceptHelperOffer(offer: ShoppingHelperOffer) {
        viewModelScope.launch {
            try {
                shoppingRequestRepository.acceptHelperOffer(offer.requestId, offer.id!!, offer.helperId)
                selectRequest(offer.requestId)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun proposeCounterFee(requestId: String, counterFee: Double, note: String?) {
        viewModelScope.launch {
            try {
                shoppingRequestRepository.proposeCounterFee(requestId, counterFee, note)
                selectRequest(requestId)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun updateRequestStatus(requestId: String, status: ShoppingRequestStatus) {
        viewModelScope.launch {
            try {
                shoppingRequestRepository.updateRequestStatus(requestId, status)
                selectRequest(requestId)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun updateItemStatus(itemId: String, status: ItemStatus, subName: String?, subPrice: Double?, subStatus: String?) {
        viewModelScope.launch {
            try {
                shoppingRequestRepository.updateItemStatus(itemId, status, subName, subPrice, subStatus)
                _uiState.value.selectedRequest?.let { selectRequest(it.id!!) }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun addReceiptAmount(requestId: String, amount: Double) {
        viewModelScope.launch {
            try {
                shoppingRequestRepository.updateActualAmount(requestId, amount, null)
                selectRequest(requestId)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun confirmHandover(requestId: String, code: String) {
        viewModelScope.launch {
            try {
                val success = shoppingRequestRepository.confirmHandover(requestId, code)
                if (success) {
                    selectRequest(requestId)
                } else {
                    _uiState.value = _uiState.value.copy(errorMessage = "Invalid confirmation code. Please check with requester.")
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun submitReview(requestId: String, rating: Int, comment: String) {
        viewModelScope.launch {
            try {
                val req = _uiState.value.selectedRequest ?: return@launch
                val isRequester = _uiState.value.currentUserId == req.requesterId
                val revieweeId = if (isRequester) req.acceptedHelperId ?: "" else req.requesterId

                val review = ShoppingReview(
                    requestId = requestId,
                    reviewerId = _uiState.value.currentUserId,
                    revieweeId = revieweeId,
                    role = if (isRequester) "HELPER" else "REQUESTER",
                    rating = rating,
                    comment = comment
                )
                shoppingRequestRepository.submitReview(review)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun saveShoppingListTemplate(title: String, items: List<ShoppingRequestItem>) {
        viewModelScope.launch {
            try {
                val savedItems = items.map {
                    SavedShoppingListItem(
                        name = it.name,
                        quantity = it.quantity,
                        unit = it.unit,
                        category = it.category,
                        brand = it.brand,
                        estimatedPrice = it.estimatedPrice,
                        instructions = it.instructions,
                        substitutionPreference = it.substitutionPreference
                    )
                }
                val list = SavedShoppingList(
                    userId = _uiState.value.currentUserId,
                    title = title,
                    items = savedItems
                )
                shoppingRequestRepository.saveShoppingList(list)
                refreshData()
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun deleteSavedList(listId: String) {
        viewModelScope.launch {
            try {
                shoppingRequestRepository.deleteSavedShoppingList(listId)
                refreshData()
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun clearMessages() {
        _uiState.value = _uiState.value.copy(errorMessage = null, successMessage = null)
    }
}
