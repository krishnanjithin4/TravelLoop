package com.example.travelloop.ui.screens.login

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.travelloop.ui.components.base.TLPrimaryButton
import com.example.travelloop.ui.components.base.TLTextButton
import com.example.travelloop.ui.theme.*

import androidx.hilt.navigation.compose.hiltViewModel

@Composable
fun OTPScreen(
    phoneNumber: String,
    onSuccess: () -> Unit,
    onNavigateBack: () -> Unit,
    viewModel: OTPViewModel = hiltViewModel()
) {
    var otp by remember { mutableStateOf("") }
    val state by viewModel.state.collectAsState()

    LaunchedEffect(state) {
        if (state is OTPState.Success) {
            onSuccess()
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
            text = "Verify Phone",
            style = MaterialTheme.typography.headlineLarge,
            color = TLNavy
        )
        Text(
            text = "Enter the code sent to $phoneNumber",
            style = MaterialTheme.typography.bodyLarge,
            color = TLTextSecondary,
            textAlign = TextAlign.Center
        )
        
        Spacer(modifier = Modifier.height(48.dp))

        OutlinedTextField(
            value = otp,
            onValueChange = { if (it.length <= 6 && it.all { c -> c.isDigit() }) otp = it },
            modifier = Modifier.fillMaxWidth(),
            shape = androidx.compose.foundation.shape.RoundedCornerShape(16.dp),
            placeholder = { Text("000000", modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = TLBlue,
                unfocusedBorderColor = Color.LightGray
            ),
            textStyle = LocalTextStyle.current.copy(textAlign = TextAlign.Center, fontSize = 24.sp, letterSpacing = 8.sp),
            enabled = state !is OTPState.Loading
        )

        if (state is OTPState.Error) {
            Text(
                text = (state as OTPState.Error).message,
                color = TLError,
                modifier = Modifier.padding(top = 8.dp)
            )
        }
        
        Spacer(modifier = Modifier.height(32.dp))

        TLPrimaryButton(
            onClick = { viewModel.verifyOtp(phoneNumber, otp) },
            enabled = otp.length == 6 && state !is OTPState.Loading
        ) {
            if (state is OTPState.Loading) {
                CircularProgressIndicator(color = Color.White, modifier = Modifier.size(24.dp))
            } else {
                Text("Verify & Continue", fontWeight = FontWeight.Bold)
            }
        }
        
        Spacer(modifier = Modifier.height(24.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Didn't receive code?", color = TLTextSecondary)
            TLTextButton(
                onClick = { viewModel.resendOtp(phoneNumber) },
                enabled = state !is OTPState.Loading
            ) {
                Text("Resend", color = TLBlue, fontWeight = FontWeight.Bold)
            }
        }
    }
}
