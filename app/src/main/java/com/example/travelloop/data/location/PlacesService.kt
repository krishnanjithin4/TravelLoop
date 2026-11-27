package com.example.travelloop.data.location

import com.google.android.gms.maps.model.LatLng
import com.google.android.libraries.places.api.model.AutocompletePrediction
import com.google.android.libraries.places.api.model.AutocompleteSessionToken
import com.google.android.libraries.places.api.model.Place
import com.google.android.libraries.places.api.model.RectangularBounds
import com.google.android.libraries.places.api.net.FetchPlaceRequest
import com.google.android.libraries.places.api.net.FindAutocompletePredictionsRequest
import com.google.android.libraries.places.api.net.PlacesClient
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PlacesService @Inject constructor(
    private val placesClient: PlacesClient
) {
    private var sessionToken: AutocompleteSessionToken? = null

    fun createNewSessionToken() {
        sessionToken = AutocompleteSessionToken.newInstance()
    }

    suspend fun getAutocompletePredictions(
        query: String,
        countryCode: String? = null,
        bias: LatLng? = null
    ): List<AutocompletePrediction> {
        if (sessionToken == null) createNewSessionToken()

        val activeCode = countryCode ?: com.example.travelloop.ui.util.CountryManager.activeCountry.code
        val requestBuilder = FindAutocompletePredictionsRequest.builder()
            .setQuery(query)
            .setCountries(listOf(activeCode))
            .setSessionToken(sessionToken)

        bias?.let {
            // Bias to Oman or current viewport
            requestBuilder.setLocationBias(RectangularBounds.newInstance(
                LatLng(it.latitude - 0.1, it.longitude - 0.1),
                LatLng(it.latitude + 0.1, it.longitude + 0.1)
            ))
        }

        return try {
            val response = placesClient.findAutocompletePredictions(requestBuilder.build()).await()
            response.autocompletePredictions
        } catch (e: Exception) {
            emptyList()
        }
    }

    suspend fun getPlaceDetails(placeId: String): Place? {
        val placeFields = listOf(
            Place.Field.ID,
            Place.Field.DISPLAY_NAME,
            Place.Field.FORMATTED_ADDRESS,
            Place.Field.LOCATION
        )
        val request = FetchPlaceRequest.builder(placeId, placeFields)
            .setSessionToken(sessionToken)
            .build()

        return try {
            val response = placesClient.fetchPlace(request).await()
            sessionToken = null // Selection complete, reset token
            response.place
        } catch (e: Exception) {
            null
        }
    }
}
