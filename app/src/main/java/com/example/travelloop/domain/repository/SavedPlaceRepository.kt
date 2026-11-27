package com.example.travelloop.domain.repository

import com.example.travelloop.domain.model.SavedPlace
import kotlinx.coroutines.flow.Flow

interface SavedPlaceRepository {
    suspend fun savePlace(place: SavedPlace)
    suspend fun getSavedPlaces(userId: String): List<SavedPlace>
    fun getSavedPlacesFlow(userId: String): Flow<List<SavedPlace>>
    suspend fun deleteSavedPlace(id: String)
    suspend fun updateSavedPlace(place: SavedPlace)
}
