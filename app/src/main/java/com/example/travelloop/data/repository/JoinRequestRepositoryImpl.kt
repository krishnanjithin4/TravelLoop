package com.example.travelloop.data.repository

import com.example.travelloop.domain.model.JoinRequest
import com.example.travelloop.domain.model.RequestStatus
import com.example.travelloop.domain.repository.JoinRequestRepository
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

class JoinRequestRepositoryImpl @Inject constructor(
    private val postgrest: Postgrest,
    private val realtime: Realtime
) : JoinRequestRepository {

    override suspend fun createRequest(request: JoinRequest) {
        postgrest.from("join_requests").insert(request)
    }

    override suspend fun updateRequestStatus(id: String, status: RequestStatus) {
        postgrest.from("join_requests").update(
            mapOf("status" to status.name)
        ) {
            filter {
                eq("id", id)
            }
        }
    }

    override fun getSentRequests(userId: String): Flow<List<JoinRequest>> = flow {
        val initial = try {
            postgrest.from("join_requests").select {
                filter {
                    eq("sender_id", userId)
                }
            }.decodeList<JoinRequest>()
        } catch (e: Exception) {
            println("TravelLoop: getSentRequests error: ${e.message}")
            emptyList()
        }
        emit(initial)
    }

    override fun getReceivedRequests(userId: String): Flow<List<JoinRequest>> = flow {
        val initial = try {
            postgrest.from("join_requests").select {
                filter {
                    eq("owner_id", userId)
                }
            }.decodeList<JoinRequest>()
        } catch (e: Exception) {
            println("TravelLoop: getReceivedRequests error: ${e.message}")
            emptyList()
        }
        emit(initial)
    }

    override suspend fun getRequestById(id: String): JoinRequest? {
        return postgrest.from("join_requests").select {
            filter {
                eq("id", id)
            }
        }.decodeSingleOrNull<JoinRequest>()
    }
}
