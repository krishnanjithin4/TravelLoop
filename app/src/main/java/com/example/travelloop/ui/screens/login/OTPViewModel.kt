package com.example.travelloop.ui.screens.login

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.travelloop.domain.repository.AuthRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed class OTPState {
    object Idle : OTPState()
    object Loading : OTPState()
    object Success : OTPState()
    data class Error(val message: String) : OTPState()
}

@HiltViewModel
class OTPViewModel @Inject constructor(
    private val authRepository: AuthRepository
) : ViewModel() {

    private val _state = MutableStateFlow<OTPState>(OTPState.Idle)
    val state = _state.asStateFlow()

    fun verifyOtp(phone: String, code: String) {
        viewModelScope.launch {
            _state.value = OTPState.Loading
            try {
                authRepository.verifyOtp(phone, code)
                _state.value = OTPState.Success
            } catch (e: Exception) {
                _state.value = OTPState.Error(e.localizedMessage ?: "Verification failed")
            }
        }
    }

    fun resendOtp(phone: String) {
        viewModelScope.launch {
            try {
                authRepository.signInWithPhone(phone)
            } catch (e: Exception) {
                // Handle resend error
            }
        }
    }
}
