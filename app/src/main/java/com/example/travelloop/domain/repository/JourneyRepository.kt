package com.example.travelloop.domain.repository

import com.example.travelloop.domain.model.Journey
import com.example.travelloop.domain.model.JourneyStatus
import kotlinx.coroutines.flow.Flow

interface JourneyRepository {
    suspend fun createJourney(journey: Journey)
    suspend fun updateJourneyStatus(id: String, status: JourneyStatus)
    suspend fun updateJourneyLocation(id: String, lat: Double, lng: Double)
    fun getJourneys(userId: String): Flow<List<Journey>>
    suspend fun getJourneyById(id: String): Journey?
    fun getJourneyFlow(id: String): Flow<Journey?>
}
