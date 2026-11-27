package com.example.travelloop.data.repository

import com.example.travelloop.domain.model.SavedPlace
import com.example.travelloop.domain.repository.SavedPlaceRepository
import io.github.jan.supabase.postgrest.Postgrest
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import javax.inject.Inject

class SavedPlaceRepositoryImpl @Inject constructor(
    private val postgrest: Postgrest
) : SavedPlaceRepository {

    override suspend fun savePlace(place: SavedPlace) {
        postgrest.from("saved_places").insert(place)
    }

    override suspend fun getSavedPlaces(userId: String): List<SavedPlace> {
        return postgrest.from("saved_places").select {
            filter {
                eq("user_id", userId)
            }
        }.decodeList<SavedPlace>()
    }

    override fun getSavedPlacesFlow(userId: String): Flow<List<SavedPlace>> = flow {
        emit(getSavedPlaces(userId))
    }

    override suspend fun deleteSavedPlace(id: String) {
        postgrest.from("saved_places").delete {
            filter {
                eq("id", id)
            }
        }
    }

    override suspend fun updateSavedPlace(place: SavedPlace) {
        val id = place.id ?: return
        postgrest.from("saved_places").update(place) {
            filter {
                eq("id", id)
            }
        }
    }
}
