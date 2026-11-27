package com.example.travelloop.data.repository

import com.example.travelloop.domain.model.Journey
import com.example.travelloop.domain.model.JourneyStatus
import com.example.travelloop.domain.repository.JourneyRepository
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.realtime.PostgresAction
import io.github.jan.supabase.realtime.Realtime
import io.github.jan.supabase.realtime.channel
import io.github.jan.supabase.realtime.postgresChangeFlow
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class JourneyRepositoryImpl @Inject constructor(
    private val postgrest: Postgrest,
    private val realtime: Realtime
) : JourneyRepository {

    override suspend fun createJourney(journey: Journey) {
        postgrest.from("journeys").insert(journey)
    }

    override suspend fun updateJourneyStatus(id: String, status: JourneyStatus) {
        postgrest.from("journeys").update(
            mapOf("status" to status.name)
        ) {
            filter {
                eq("id", id)
            }
        }
    }

    override suspend fun updateJourneyLocation(id: String, lat: Double, lng: Double) {
        postgrest.from("journeys").update(
            mapOf(
                "current_lat" to lat,
                "current_lng" to lng,
                "last_location_update" to "now()"
            )
        ) {
            filter {
                eq("id", id)
            }
        }
    }

    override fun getJourneys(userId: String): Flow<List<Journey>> = flow {
        val initial = try {
            postgrest.from("journeys").select {
                filter {
                    eq("host_id", userId)
                }
            }.decodeList<Journey>()
        } catch (e: Exception) {
            println("TravelLoop: getJourneys error: ${e.message}")
            emptyList()
        }
        emit(initial)
    }

    override suspend fun getJourneyById(id: String): Journey? {
        return postgrest.from("journeys").select {
            filter {
                eq("id", id)
            }
        }.decodeSingleOrNull<Journey>()
    }

    override fun getJourneyFlow(id: String): Flow<Journey?> = flow {
        emit(getJourneyById(id))
        
        val channel = realtime.channel("journey_$id")
        val changes = channel.postgresChangeFlow<PostgresAction>(schema = "public") {
            table = "journeys"
        }
        
        emitAll(changes.map { getJourneyById(id) })
    }
}
