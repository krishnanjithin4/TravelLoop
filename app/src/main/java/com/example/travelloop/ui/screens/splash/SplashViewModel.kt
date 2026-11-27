package com.example.travelloop.ui.screens.splash

import androidx.lifecycle.ViewModel
import com.example.travelloop.domain.repository.AuthRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

@HiltViewModel
class SplashViewModel @Inject constructor(
    private val authRepository: AuthRepository
) : ViewModel() {
    val isLoggedIn: Boolean
        get() = authRepository.isUserLoggedIn()
}
