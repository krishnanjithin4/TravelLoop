package com.example.travelloop.domain.repository

import com.example.travelloop.domain.model.JoinRequest
import com.example.travelloop.domain.model.RequestStatus
import kotlinx.coroutines.flow.Flow

interface JoinRequestRepository {
    suspend fun createRequest(request: JoinRequest)
    suspend fun updateRequestStatus(id: String, status: RequestStatus)
    fun getSentRequests(userId: String): Flow<List<JoinRequest>>
    fun getReceivedRequests(userId: String): Flow<List<JoinRequest>>
    suspend fun getRequestById(id: String): JoinRequest?
}
