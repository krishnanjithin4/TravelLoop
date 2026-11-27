package com.example.travelloop.domain.repository

import com.example.travelloop.domain.model.Notification
import kotlinx.coroutines.flow.Flow

interface NotificationRepository {
    fun getNotifications(): Flow<List<Notification>>
    suspend fun markAsRead(id: String)
    suspend fun createNotification(notification: Notification)
}
