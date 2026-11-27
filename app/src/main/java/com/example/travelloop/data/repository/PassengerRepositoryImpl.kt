package com.example.travelloop.data.repository

import com.example.travelloop.domain.model.Passenger
import com.example.travelloop.domain.model.PassengerStatus
import com.example.travelloop.domain.repository.PassengerRepository
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.postgrest.Postgrest
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import javax.inject.Inject

class PassengerRepositoryImpl @Inject constructor(
    private val postgrest: Postgrest,
    private val auth: Auth
) : PassengerRepository {

    override suspend fun requestToJoin(postId: String, pickup: String, drop: String) {
        val userId = auth.currentSessionOrNull()?.user?.id ?: throw Exception("User not authenticated")
        val passenger = Passenger(
            postId = postId,
            userId = userId,
            pickupPoint = pickup,
            dropPoint = drop,
            status = PassengerStatus.REQUESTED
        )
        postgrest.from("journey_participants").insert(passenger)
    }

    override suspend fun updatePassengerStatus(passengerId: String, status: PassengerStatus) {
        postgrest.from("journey_participants").update(
            mapOf("status" to status.name)
        ) {
            filter {
                eq("id", passengerId)
            }
        }
    }

    override fun getPassengersForPost(postId: String): Flow<List<Passenger>> = flow {
        val passengers = postgrest.from("journey_participants").select {
            filter {
                eq("post_id", postId)
            }
        }.decodeList<Passenger>()
        emit(passengers)
    }
}
