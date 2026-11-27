package com.example.travelloop.domain.repository

import com.example.travelloop.domain.model.Passenger
import com.example.travelloop.domain.model.PassengerStatus
import kotlinx.coroutines.flow.Flow

interface PassengerRepository {
    suspend fun requestToJoin(postId: String, pickup: String, drop: String)
    suspend fun updatePassengerStatus(passengerId: String, status: PassengerStatus)
    fun getPassengersForPost(postId: String): Flow<List<Passenger>>
}
