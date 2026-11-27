package com.example.travelloop.ui.screens.signup

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.travelloop.ui.components.base.TLPrimaryButton
import com.example.travelloop.ui.components.base.TLTextButton
import com.example.travelloop.ui.theme.*

@Composable
fun SignupScreen(
    onNavigateToLogin: () -> Unit,
    onNavigateToProfileSetup: () -> Unit,
    viewModel: SignupViewModel = hiltViewModel()
) {
    var identifier by remember { mutableStateOf("") }
    var mpin by remember { mutableStateOf("") }
    var confirmMpin by remember { mutableStateOf("") }
    val signupState by viewModel.signupState.collectAsState()

    LaunchedEffect(signupState) {
        if (signupState is SignupState.Success) {
            onNavigateToProfileSetup()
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
            text = "Create Account",
            style = MaterialTheme.typography.headlineLarge,
            color = TLBlue
        )
        Text(
            text = "Join the Travel Loop community",
            style = MaterialTheme.typography.bodyLarge,
            color = TLTextSecondary
        )
        
        Spacer(modifier = Modifier.height(48.dp))

        OutlinedTextField(
            value = identifier,
            onValueChange = { if (it.length <= 30) identifier = it },
            label = { Text("Email or Username") },
            placeholder = { Text("e.g. ahmed_99") },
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
            onValueChange = { if (it.all { char -> char.isDigit() } && it.length <= 6) mpin = it },
            label = { Text("6-Digit MPIN") },
            placeholder = { Text("XXXXXX") },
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
        Spacer(modifier = Modifier.height(16.dp))

        OutlinedTextField(
            value = confirmMpin,
            onValueChange = { if (it.all { char -> char.isDigit() } && it.length <= 6) confirmMpin = it },
            label = { Text("Confirm MPIN") },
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

        if (signupState is SignupState.Error) {
            Text(
                text = (signupState as SignupState.Error).message,
                color = TLError,
                modifier = Modifier.padding(bottom = 16.dp)
            )
        }

        TLPrimaryButton(
            onClick = { viewModel.signup(identifier, mpin, confirmMpin) },
            enabled = signupState !is SignupState.Loading
        ) {
            if (signupState is SignupState.Loading) {
                CircularProgressIndicator(color = Color.White, modifier = Modifier.size(24.dp))
            } else {
                Text("Sign Up", fontWeight = FontWeight.Bold, color = Color.White, fontSize = 16.sp)
            }
        }

        Spacer(modifier = Modifier.weight(1f))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Already have an account?", color = TLTextSecondary)
            TLTextButton(onClick = onNavigateToLogin) {
                Text("Login", color = TLBlue, fontWeight = FontWeight.Bold)
            }
        }
    }
}
