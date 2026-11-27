package com.example.travelloop.di

import com.example.travelloop.data.repository.AuthRepositoryImpl
import com.example.travelloop.data.repository.JoinRequestRepositoryImpl
import com.example.travelloop.data.repository.JourneyRepositoryImpl
import com.example.travelloop.data.repository.NotificationRepositoryImpl
import com.example.travelloop.data.repository.PassengerRepositoryImpl
import com.example.travelloop.data.repository.PostRepositoryImpl
import com.example.travelloop.data.repository.ProfileRepositoryImpl
import com.example.travelloop.data.repository.SavedPlaceRepositoryImpl
import com.example.travelloop.data.repository.ShoppingRequestRepositoryImpl
import com.example.travelloop.domain.repository.AuthRepository
import com.example.travelloop.domain.repository.JoinRequestRepository
import com.example.travelloop.domain.repository.JourneyRepository
import com.example.travelloop.domain.repository.NotificationRepository
import com.example.travelloop.domain.repository.PassengerRepository
import com.example.travelloop.domain.repository.PostRepository
import com.example.travelloop.domain.repository.ProfileRepository
import com.example.travelloop.domain.repository.SavedPlaceRepository
import com.example.travelloop.domain.repository.ShoppingRequestRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindAuthRepository(
        authRepositoryImpl: AuthRepositoryImpl
    ): AuthRepository

    @Binds
    @Singleton
    abstract fun bindProfileRepository(
        profileRepositoryImpl: ProfileRepositoryImpl
    ): ProfileRepository

    @Binds
    @Singleton
    abstract fun bindPostRepository(
        postRepositoryImpl: PostRepositoryImpl
    ): PostRepository

    @Binds
    @Singleton
    abstract fun bindPassengerRepository(
        passengerRepositoryImpl: PassengerRepositoryImpl
    ): PassengerRepository

    @Binds
    @Singleton
    abstract fun bindNotificationRepository(
        notificationRepositoryImpl: NotificationRepositoryImpl
    ): NotificationRepository

    @Binds
    @Singleton
    abstract fun bindJoinRequestRepository(
        joinRequestRepositoryImpl: JoinRequestRepositoryImpl
    ): JoinRequestRepository

    @Binds
    @Singleton
    abstract fun bindJourneyRepository(
        journeyRepositoryImpl: JourneyRepositoryImpl
    ): JourneyRepository

    @Binds
    @Singleton
    abstract fun bindSavedPlaceRepository(
        savedPlaceRepositoryImpl: SavedPlaceRepositoryImpl
    ): SavedPlaceRepository

    @Binds
    @Singleton
    abstract fun bindShoppingRequestRepository(
        shoppingRequestRepositoryImpl: ShoppingRequestRepositoryImpl
    ): ShoppingRequestRepository
}
