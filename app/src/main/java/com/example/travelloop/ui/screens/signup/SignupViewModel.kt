package com.example.travelloop.ui.screens.signup

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.travelloop.domain.repository.AuthRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed class SignupState {
    object Idle : SignupState()
    object Loading : SignupState()
    object Success : SignupState()
    data class Error(val message: String) : SignupState()
}

@HiltViewModel
class SignupViewModel @Inject constructor(
    private val authRepository: AuthRepository
) : ViewModel() {

    private val _signupState = MutableStateFlow<SignupState>(SignupState.Idle)
    val signupState = _signupState.asStateFlow()

    fun signup(identifier: String, mpin: String, confirmMpin: String) {
        if (identifier.isBlank() || mpin.isBlank() || confirmMpin.isBlank()) {
            _signupState.value = SignupState.Error("Please fill all fields")
            return
        }

        if (mpin != confirmMpin) {
            _signupState.value = SignupState.Error("MPINs do not match")
            return
        }

        if (mpin.length != 6) {
            _signupState.value = SignupState.Error("MPIN must be 6 digits")
            return
        }

        viewModelScope.launch {
            _signupState.value = SignupState.Loading
            try {
                authRepository.signUp(identifier, mpin)
                _signupState.value = SignupState.Success
            } catch (e: Exception) {
                _signupState.value = SignupState.Error(e.localizedMessage ?: "Signup failed")
            }
        }
    }
}
