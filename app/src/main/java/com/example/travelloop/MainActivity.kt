package com.example.travelloop

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.fragment.app.FragmentActivity
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.travelloop.ui.navigation.Screen
import com.example.travelloop.ui.screens.feed.FeedScreen
import com.example.travelloop.ui.screens.home.HomeScreen
import com.example.travelloop.ui.screens.login.LoginScreen
import com.example.travelloop.ui.screens.notifications.NotificationScreen
import com.example.travelloop.ui.screens.onboarding.OnboardingScreen
import com.example.travelloop.ui.screens.post.CreatePostScreen
import com.example.travelloop.ui.screens.post.JourneyDashboardScreen
import com.example.travelloop.ui.screens.post.ShoppingDashboardScreen
import com.example.travelloop.ui.screens.post.LocationPickerScreen
import com.example.travelloop.ui.screens.post.PostDetailsScreen
import com.example.travelloop.ui.screens.profile.*
import com.example.travelloop.ui.screens.search.SearchScreen
import com.example.travelloop.ui.screens.signup.SignupScreen
import com.example.travelloop.ui.screens.splash.SplashScreen
import com.example.travelloop.ui.theme.TravelLoopTheme
import dagger.hilt.android.AndroidEntryPoint

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import com.example.travelloop.ui.util.LanguageManager

@AndroidEntryPoint
class MainActivity : FragmentActivity() { // Changed to FragmentActivity for Biometrics
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        LanguageManager.init(this)
        com.example.travelloop.ui.util.CountryManager.init(this)
        enableEdgeToEdge()
        setContent {
            val layoutDir = if (LanguageManager.currentLanguage.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
            CompositionLocalProvider(LocalLayoutDirection provides layoutDir) {
                TravelLoopTheme {
                    // Root Surface to ensure NavHost fills screen and background is correct
                    Surface(modifier = Modifier.fillMaxSize()) {
                    val navController = rememberNavController()
                    NavHost(
                        navController = navController,
                        startDestination = Screen.Splash.route,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        composable(Screen.Splash.route) {
                            SplashScreen(
                                onNavigateToLogin = {
                                    navController.navigate(Screen.Onboarding.route) {
                                        popUpTo(Screen.Splash.route) { inclusive = true }
                                    }
                                },
                                onNavigateToHome = {
                                    navController.navigate(Screen.MainShell.route) {
                                        popUpTo(Screen.Splash.route) { inclusive = true }
                                    }
                                }
                            )
                        }
                        composable(Screen.Onboarding.route) {
                            OnboardingScreen(
                                onFinish = {
                                    navController.navigate(Screen.Login.route) {
                                        popUpTo(Screen.Onboarding.route) { inclusive = true }
                                    }
                                }
                            )
                        }
                        composable(Screen.Login.route) {
                            LoginScreen(
                                onNavigateToSignup = {
                                    navController.navigate(Screen.Signup.route)
                                },
                                onNavigateToHome = {
                                    navController.navigate(Screen.MainShell.route) {
                                        popUpTo(Screen.Login.route) { inclusive = true }
                                    }
                                }
                            )
                        }
                        composable(Screen.Signup.route) {
                            SignupScreen(
                                onNavigateToLogin = {
                                    navController.popBackStack()
                                },
                                onNavigateToProfileSetup = {
                                    navController.navigate(Screen.ProfileSetup.route) {
                                        popUpTo(Screen.Signup.route) { inclusive = true }
                                    }
                                }
                            )
                        }
                        composable(Screen.ProfileSetup.route) {
                            ProfileSetupScreen(
                                onNavigateToHome = {
                                    navController.navigate(Screen.MainShell.route) {
                                        popUpTo(Screen.ProfileSetup.route) { inclusive = true }
                                    }
                                }
                            )
                        }
                        
                        composable(Screen.MainShell.route) {
                            com.example.travelloop.ui.screens.MainShellScreen(rootNavController = navController)
                        }
                    }
                }
            }
        }
    }
}
}
