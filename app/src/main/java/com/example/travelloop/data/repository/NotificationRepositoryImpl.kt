package com.example.travelloop.data.repository

import com.example.travelloop.domain.model.Notification
import com.example.travelloop.domain.repository.NotificationRepository
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.postgrest.Postgrest
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import javax.inject.Inject

class NotificationRepositoryImpl @Inject constructor(
    private val postgrest: Postgrest,
    private val auth: Auth
) : NotificationRepository {

    override fun getNotifications(): Flow<List<Notification>> = flow {
        val userId = auth.currentSessionOrNull()?.user?.id ?: return@flow
        val notifications = postgrest.from("notifications").select {
            filter {
                eq("user_id", userId)
            }
        }.decodeList<Notification>()
        emit(notifications)
    }

    override suspend fun markAsRead(id: String) {
        postgrest.from("notifications").update(
            mapOf("is_read" to true)
        ) {
            filter {
                eq("id", id)
            }
        }
    }

    override suspend fun createNotification(notification: Notification) {
        postgrest.from("notifications").insert(notification)
    }
}
