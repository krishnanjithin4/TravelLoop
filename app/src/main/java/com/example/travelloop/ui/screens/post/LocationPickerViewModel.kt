package com.example.travelloop.ui.screens.post

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.travelloop.data.location.LocationService
import com.example.travelloop.data.location.PlacesService
import com.google.android.gms.maps.model.LatLng
import com.google.android.libraries.places.api.model.AutocompletePrediction
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class LocationPickerState(
    val searchQuery: String = "",
    val suggestions: List<AutocompletePrediction> = emptyList(),
    val selectedLatLng: LatLng? = null,
    val selectedAddress: String = "",
    val isLoadingAddress: Boolean = false,
    val isLocating: Boolean = false,
    val error: String? = null
)

@HiltViewModel
class LocationPickerViewModel @Inject constructor(
    private val locationService: LocationService,
    private val placesService: PlacesService
) : ViewModel() {

    private val _state = MutableStateFlow(LocationPickerState())
    val state = _state.asStateFlow()

    private var searchJob: Job? = null

    fun onSearchQueryChange(query: String) {
        _state.value = _state.value.copy(searchQuery = query)
        if (query.length >= 2) {
            searchJob?.cancel()
            searchJob = viewModelScope.launch {
                delay(300)
                try {
                    val suggestions = placesService.getAutocompletePredictions(query)
                    println("TravelLoop: Autocomplete query='$query' -> returned ${suggestions.size} suggestions")
                    _state.value = _state.value.copy(suggestions = suggestions)
                } catch (e: Exception) {
                    println("TravelLoop: Autocomplete Exception: ${e.message}")
                    _state.value = _state.value.copy(suggestions = emptyList(), error = e.localizedMessage)
                }
            }
        } else {
            _state.value = _state.value.copy(suggestions = emptyList())
        }
    }

    fun onSuggestionSelected(suggestion: AutocompletePrediction) {
        viewModelScope.launch {
            val place = placesService.getPlaceDetails(suggestion.placeId)
            place?.let {
                it.latLng?.let { latLng ->
                    _state.value = _state.value.copy(
                        selectedLatLng = LatLng(latLng.latitude, latLng.longitude),
                        selectedAddress = it.formattedAddress ?: it.displayName ?: "",
                        searchQuery = it.displayName ?: "",
                        suggestions = emptyList()
                    )
                }
            }
        }
    }

    fun onMapMoved(latLng: LatLng) {
        _state.value = _state.value.copy(selectedLatLng = latLng, isLoadingAddress = true)
        viewModelScope.launch {
            val address = locationService.getAddressFromLatLng(latLng)
            _state.value = _state.value.copy(selectedAddress = address, isLoadingAddress = false)
        }
    }

    fun useCurrentLocation() {
        _state.value = _state.value.copy(isLocating = true)
        viewModelScope.launch {
            val location = locationService.getCurrentLocation()
            if (location != null) {
                val latLng = LatLng(location.latitude, location.longitude)
                val address = locationService.getAddressFromLatLng(latLng)
                _state.value = _state.value.copy(
                    selectedLatLng = latLng,
                    selectedAddress = address,
                    isLocating = false
                )
            } else {
                _state.value = _state.value.copy(isLocating = false, error = "Could not get current location")
            }
        }
    }
}
