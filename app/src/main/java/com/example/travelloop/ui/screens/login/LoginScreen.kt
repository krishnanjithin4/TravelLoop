package com.example.travelloop.ui.screens.login

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.fragment.app.FragmentActivity
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.travelloop.ui.components.base.TLPrimaryButton
import com.example.travelloop.ui.components.base.TLSecondaryButton
import com.example.travelloop.ui.components.base.TLTextButton
import com.example.travelloop.ui.theme.*

@Composable
fun LoginScreen(
    onNavigateToSignup: () -> Unit,
    onNavigateToHome: () -> Unit,
    viewModel: LoginViewModel = hiltViewModel()
) {
    var identifier by remember { mutableStateOf("") }
    var mpin by remember { mutableStateOf("") }
    val loginState by viewModel.loginState.collectAsState()
    val context = LocalContext.current

    LaunchedEffect(loginState) {
        if (loginState is LoginState.Success) {
            onNavigateToHome()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(TLBackground)
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(48.dp))
        
        Text(
            text = "Welcome Back",
            style = MaterialTheme.typography.headlineLarge,
            color = TLBlue
        )
        Text(
            text = "Log in to your account",
            style = MaterialTheme.typography.bodyLarge,
            color = TLTextSecondary
        )
        
        Spacer(modifier = Modifier.height(48.dp))

        OutlinedTextField(
            value = identifier,
            onValueChange = { identifier = it },
            label = { Text("Email or Username") },
            modifier = Modifier.fillMaxWidth(),
            shape = androidx.compose.foundation.shape.RoundedCornerShape(16.dp),
            textStyle = TextStyle(color = TLNavy, fontSize = 16.sp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = TLBlue,
                unfocusedBorderColor = Color.LightGray,
                focusedTextColor = TLNavy,
                unfocusedTextColor = TLNavy
            )
        )
        Spacer(modifier = Modifier.height(16.dp))

        OutlinedTextField(
            value = mpin,
            onValueChange = { if (it.length <= 6) mpin = it },
            label = { Text("6-Digit MPIN") },
            visualTransformation = PasswordVisualTransformation(),
            modifier = Modifier.fillMaxWidth(),
            shape = androidx.compose.foundation.shape.RoundedCornerShape(16.dp),
            textStyle = TextStyle(color = TLNavy, fontSize = 16.sp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = TLBlue,
                unfocusedBorderColor = Color.LightGray,
                focusedTextColor = TLNavy,
                unfocusedTextColor = TLNavy
            )
        )
        
        Spacer(modifier = Modifier.height(32.dp))

        if (loginState is LoginState.Error) {
            Text(
                text = (loginState as LoginState.Error).message,
                color = TLError,
                modifier = Modifier.padding(bottom = 16.dp)
            )
        }

        TLPrimaryButton(
            onClick = { viewModel.login(identifier, mpin) },
            enabled = loginState !is LoginState.Loading
        ) {
            if (loginState is LoginState.Loading) {
                CircularProgressIndicator(color = TLWhite, modifier = Modifier.size(24.dp))
            } else {
                Text(
                    text = "Login with MPIN",
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
        }
        
        Spacer(modifier = Modifier.height(16.dp))

        TLSecondaryButton(
            onClick = {
                val activity = context as? FragmentActivity
                if (activity != null) {
                    BiometricPromptUtils.showBiometricPrompt(
                        activity,
                        onSuccess = { viewModel.onBiometricSuccess() },
                        onError = { _, _ -> }
                    )
                }
            }
        ) {
            Text("Login with Biometrics", fontWeight = FontWeight.Bold)
        }

        Spacer(modifier = Modifier.weight(1f))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Don't have an account?", color = TLTextSecondary)
            TLTextButton(onClick = onNavigateToSignup) {
                Text("Sign Up", color = TLBlue, fontWeight = FontWeight.Bold)
            }
        }
    }
}
