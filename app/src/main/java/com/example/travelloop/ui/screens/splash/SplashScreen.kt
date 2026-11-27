package com.example.travelloop.ui.screens.splash

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.travelloop.R
import com.example.travelloop.ui.components.base.TLPrimaryButton
import com.example.travelloop.ui.components.base.TLSecondaryButton
import com.example.travelloop.ui.theme.*

@Composable
fun SplashScreen(
    onNavigateToLogin: () -> Unit,
    onNavigateToHome: () -> Unit,
    viewModel: SplashViewModel = hiltViewModel()
) {
    var showButtons by remember { mutableStateOf(false) }

    LaunchedEffect(key1 = true) {
        if (viewModel.isLoggedIn) {
            onNavigateToHome()
        } else {
            showButtons = true
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(TLBackground)
    ) {
        // Full Page Splash Image from your provided file
        // We use an image with contentScale.FillBounds to ensure it takes exactly the full screen
        // as designed in your screenshot.
        Image(
            painter = painterResource(id = R.drawable.img_splash_bg),
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.FillBounds
        )

        // Overlay buttons at the bottom if not logged in
        if (showButtons) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 24.dp)
                    .padding(bottom = 48.dp),
                verticalArrangement = Arrangement.Bottom,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                TLPrimaryButton(onClick = onNavigateToLogin) {
                    Text(
                        text = "Get Started →",
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        fontSize = 18.sp
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
                TLSecondaryButton(onClick = onNavigateToLogin) {
                    Text("I have an account", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
