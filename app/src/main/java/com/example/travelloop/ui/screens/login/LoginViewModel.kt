package com.example.travelloop.ui.screens.login

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.travelloop.domain.repository.AuthRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed class LoginState {
    object Idle : LoginState()
    object Loading : LoginState()
    object Success : LoginState()
    data class Error(val message: String) : LoginState()
}

@HiltViewModel
class LoginViewModel @Inject constructor(
    private val authRepository: AuthRepository
) : ViewModel() {

    private val _loginState = MutableStateFlow<LoginState>(LoginState.Idle)
    val loginState = _loginState.asStateFlow()

    fun login(identifier: String, mpin: String) {
        if (identifier.isBlank() || mpin.isBlank()) {
            _loginState.value = LoginState.Error("Please fill all fields")
            return
        }

        viewModelScope.launch {
            _loginState.value = LoginState.Loading
            try {
                authRepository.signIn(identifier, mpin)
                _loginState.value = LoginState.Success
            } catch (e: Exception) {
                _loginState.value = LoginState.Error(e.localizedMessage ?: "Login failed")
            }
        }
    }

    fun onBiometricSuccess() {
        // In a real app, you'd verify a stored token or perform a specific auth flow
        // For now, if biometric is successful, we assume the user is valid if they were previously logged in
        if (authRepository.isUserLoggedIn()) {
            _loginState.value = LoginState.Success
        } else {
            _loginState.value = LoginState.Error("Please login with MPIN first to enable Biometrics")
        }
    }
}
