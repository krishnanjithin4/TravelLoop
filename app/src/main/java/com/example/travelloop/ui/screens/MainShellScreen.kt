package com.example.travelloop.ui.screens

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.navigation.NavController
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.*
import androidx.navigation.navArgument
import com.example.travelloop.ui.components.base.BottomNavItem
import com.example.travelloop.ui.components.base.TLBottomNavigation
import com.example.travelloop.ui.navigation.Screen
import com.example.travelloop.ui.screens.activity.ActivityScreen
import com.example.travelloop.ui.screens.feed.FeedScreen
import com.example.travelloop.ui.screens.home.HomeScreen
import com.example.travelloop.ui.screens.notifications.NotificationScreen
import com.example.travelloop.ui.screens.post.*
import com.example.travelloop.ui.screens.profile.*
import com.example.travelloop.ui.screens.search.SearchScreen
import com.example.travelloop.ui.screens.shoploop.*
import androidx.hilt.navigation.compose.hiltViewModel

@Composable
fun MainShellScreen(
    rootNavController: NavController
) {
    val shellNavController = rememberNavController()
    val navBackStackEntry by shellNavController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    // Define top-level routes where bottom navigation should be visible
    val topLevelRoutes = listOf(
        Screen.Home.route,
        Screen.Explore.route,
        Screen.Activity.route,
        Screen.Profile.route
    )

    val showBottomBar = currentDestination?.route in topLevelRoutes

    Scaffold(
        bottomBar = {
            if (showBottomBar) {
                val selectedItem = when (currentDestination?.route) {
                    Screen.Home.route -> BottomNavItem.Home
                    Screen.Explore.route -> BottomNavItem.Explore
                    Screen.Activity.route -> BottomNavItem.Activity
                    Screen.Profile.route -> BottomNavItem.Profile
                    else -> BottomNavItem.Home
                }

                TLBottomNavigation(
                    selectedItem = selectedItem,
                    onItemClick = { item ->
                        if (item == BottomNavItem.Create) {
                            shellNavController.navigate(Screen.CreatePost.route)
                        } else {
                            val route = when (item) {
                                BottomNavItem.Home -> Screen.Home.route
                                BottomNavItem.Explore -> Screen.Explore.route
                                BottomNavItem.Activity -> Screen.Activity.route
                                BottomNavItem.Profile -> Screen.Profile.route
                                else -> Screen.Home.route
                            }

                            shellNavController.navigate(route) {
                                popUpTo(shellNavController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    }
                )
            }
        }
    ) { padding ->
        NavHost(
            navController = shellNavController,
            startDestination = Screen.Home.route,
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            composable(Screen.Home.route) { backStackEntry ->
                val fromResult = backStackEntry.savedStateHandle.get<Triple<String, Double, Double>>("FROM_location")
                val toResult = backStackEntry.savedStateHandle.get<Triple<String, Double, Double>>("TO_location")

                HomeScreen(
                    onCreatePost = { shellNavController.navigate(Screen.CreatePost.route) },
                    onExploreClick = { shellNavController.navigate(Screen.Explore.createRoute()) },
                    onSearchClick = { origin, destination, date, timePref ->
                        shellNavController.navigate(Screen.Search.createRoute(origin, destination, date, timePref))
                    },
                    onPickLocation = { type ->
                        shellNavController.currentBackStackEntry?.savedStateHandle?.set("pick_type", type)
                        shellNavController.navigate(Screen.LocationPicker.createRoute(if (type == "FROM") "Select Pickup Location" else "Select Destination"))
                    },
                    onNotificationsClick = { shellNavController.navigate(Screen.Notifications.route) },
                    onActivityClick = { shellNavController.navigate(Screen.Activity.route) },
                    onProfileClick = { shellNavController.navigate(Screen.Profile.route) },
                    onCategoryClick = { categoryName ->
                        val postType = when (categoryName) {
                            "Shared Travel" -> "TRAVEL"
                            "Parcel Delivery" -> "PARCEL"
                            "Shopping" -> "SHOPPING"
                            else -> null
                        }
                        shellNavController.navigate(Screen.Explore.createRoute(postType)) {
                            popUpTo(shellNavController.graph.findStartDestination().id) {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                    onPostClick = { postId ->
                        shellNavController.navigate(Screen.PostDetails.createRoute(postId))
                    },
                    fromResult = fromResult,
                    toResult = toResult
                )
            }
            composable(
                route = Screen.Explore.route,
                arguments = listOf(navArgument("postType") { 
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                })
            ) { backStackEntry ->
                val postType = backStackEntry.arguments?.getString("postType")
                FeedScreen(
                    onCreatePost = { shellNavController.navigate(Screen.CreatePost.route) },
                    onHomeClick = { shellNavController.navigate(Screen.Home.route) },
                    onSearchClick = { shellNavController.navigate(Screen.Search.route) },
                    onNotificationsClick = { shellNavController.navigate(Screen.Notifications.route) },
                    onActivityClick = { shellNavController.navigate(Screen.Activity.route) },
                    onProfileClick = { shellNavController.navigate(Screen.Profile.route) },
                    onPostClick = { postId ->
                        shellNavController.navigate(Screen.PostDetails.createRoute(postId))
                    },
                    onDashboardClick = { postId ->
                        shellNavController.navigate(Screen.JourneyDashboard.createRoute(postId))
                    }
                )
                
                // We need a way to tell FeedViewModel about the postType
                // hiltViewModel() usually gets the same instance if it's the same destination,
                // but since it's a new navigate call with different args, it might be tricky.
                // However, we can use the argument in the FeedScreen's internal logic if we pass it down.
            }
            composable(Screen.Activity.route) {
                ActivityScreen(
                    onHomeClick = { shellNavController.navigate(Screen.Home.route) },
                    onExploreClick = { shellNavController.navigate(Screen.Explore.route) },
                    onCreatePost = { shellNavController.navigate(Screen.CreatePost.route) },
                    onProfileClick = { shellNavController.navigate(Screen.Profile.route) },
                    onNavigateBack = { shellNavController.popBackStack() },
                    onPostClick = { postId ->
                        shellNavController.navigate(Screen.PostDetails.createRoute(postId))
                    },
                    onShoppingRequestClick = { id ->
                        shellNavController.navigate(Screen.ManageShoppingRequest.createRoute(id))
                    }
                )
            }
            composable(Screen.Profile.route) {
                ProfileScreen(
                    onHomeClick = { shellNavController.navigate(Screen.Home.route) },
                    onExploreClick = { shellNavController.navigate(Screen.Explore.route) },
                    onCreatePost = { shellNavController.navigate(Screen.CreatePost.route) },
                    onActivityClick = { shellNavController.navigate(Screen.Activity.route) },
                    onNavigateBack = { shellNavController.popBackStack() },
                    onLogout = {
                        rootNavController.navigate(Screen.Login.route) {
                            popUpTo(0) { inclusive = true }
                        }
                    },
                    onEditProfile = { shellNavController.navigate(Screen.EditProfile.route) },
                    onFavoritePlaces = { shellNavController.navigate(Screen.FavoritePlaces.route) },
                    onMyPosts = { shellNavController.navigate(Screen.MyPosts.route) },
                    onMyJourneys = { shellNavController.navigate(Screen.MyJourneys.route) },
                    onLanguageRegion = { shellNavController.navigate(Screen.LanguageRegion.route) }
                )
            }

            // Nested Destinations
            composable(Screen.CreatePost.route) { backStackEntry ->
                val originResult = backStackEntry.savedStateHandle.get<Triple<String, Double, Double>>("origin_location")
                val destinationResult = backStackEntry.savedStateHandle.get<Triple<String, Double, Double>>("destination_location")
                CreatePostScreen(
                    onNavigateBack = { shellNavController.popBackStack() },
                    onHomeClick = { 
                        shellNavController.navigate(Screen.Home.route) {
                            popUpTo(Screen.Home.route) { inclusive = true }
                        }
                    },
                    onPickLocation = { type ->
                        shellNavController.currentBackStackEntry?.savedStateHandle?.set("pick_type", type)
                        shellNavController.navigate(Screen.LocationPicker.createRoute("Select Location"))
                    },
                    onOpenShopLoop = {
                        shellNavController.navigate(Screen.ShopLoopHome.route)
                    },
                    originResult = originResult,
                    destinationResult = destinationResult
                )
            }
            composable(
                route = Screen.Search.route,
                arguments = listOf(
                    navArgument("origin") { type = NavType.StringType; defaultValue = "" },
                    navArgument("destination") { type = NavType.StringType; defaultValue = "" },
                    navArgument("date") { type = NavType.StringType; defaultValue = "" },
                    navArgument("timePref") { type = NavType.StringType; defaultValue = "" }
                )
            ) { backStackEntry ->
                val origin = backStackEntry.arguments?.getString("origin") ?: ""
                val destination = backStackEntry.arguments?.getString("destination") ?: ""
                val date = backStackEntry.arguments?.getString("date") ?: ""
                val timePref = backStackEntry.arguments?.getString("timePref") ?: ""

                SearchScreen(
                    initialOrigin = origin,
                    initialDestination = destination,
                    initialDate = date,
                    initialTimePref = timePref,
                    onNavigateBack = { shellNavController.popBackStack() },
                    onPostClick = { postId ->
                        shellNavController.navigate(Screen.PostDetails.createRoute(postId))
                    }
                )
            }
            composable(Screen.Notifications.route) {
                NotificationScreen(onNavigateBack = { shellNavController.popBackStack() })
            }
            composable(
                route = Screen.PostDetails.route,
                arguments = listOf(navArgument("postId") { type = NavType.StringType })
            ) { backStackEntry ->
                val postId = backStackEntry.arguments?.getString("postId") ?: ""
                PostDetailsScreen(
                    postId = postId,
                    onNavigateBack = { shellNavController.popBackStack() },
                    onNavigateToShoppingDashboard = { id ->
                        shellNavController.navigate(Screen.ShoppingDashboard.createRoute(id))
                    },
                    onNavigateToJourneyDashboard = { id ->
                        shellNavController.navigate(Screen.JourneyDashboard.createRoute(id))
                    },
                    onNavigateToManageShoppingRequest = { reqId ->
                        shellNavController.navigate(Screen.ManageShoppingRequest.createRoute(reqId))
                    }
                )
            }
            composable(
                route = Screen.JourneyDashboard.route,
                arguments = listOf(navArgument("postId") { type = NavType.StringType })
            ) { backStackEntry ->
                val journeyId = backStackEntry.arguments?.getString("postId") ?: ""
                JourneyDashboardScreen(
                    journeyId = journeyId,
                    onNavigateBack = { shellNavController.popBackStack() }
                )
            }
            composable(
                route = Screen.ShoppingDashboard.route,
                arguments = listOf(navArgument("postId") { type = NavType.StringType })
            ) { backStackEntry ->
                val postId = backStackEntry.arguments?.getString("postId") ?: ""
                ShoppingDashboardScreen(
                    postId = postId,
                    onNavigateBack = { shellNavController.popBackStack() }
                )
            }

            // ShopLoop Destinations
            composable(Screen.ShopLoopHome.route) {
                ShopLoopEntryScreen(
                    onNavigateBack = { shellNavController.popBackStack() },
                    onCreateRequestClick = { shellNavController.navigate(Screen.CreateShoppingRequest.createRoute("SHOPPING")) },
                    onOfferHelpClick = { shellNavController.navigate(Screen.OfferShoppingHelp.createRoute(false)) },
                    onExploreRouteRequestsClick = { shellNavController.navigate(Screen.ShopLoopExplore.createRoute("ALONG MY ROUTE")) },
                    onQuickShoppingNowClick = { shellNavController.navigate(Screen.OfferShoppingHelp.createRoute(true)) },
                    onSavedListsClick = { shellNavController.navigate(Screen.SavedShoppingLists.route) }
                )
            }

            composable(
                route = Screen.CreateShoppingRequest.route,
                arguments = listOf(navArgument("requestType") { type = NavType.StringType; defaultValue = "SHOPPING" })
            ) { backStackEntry ->
                val type = backStackEntry.arguments?.getString("requestType") ?: "SHOPPING"
                val viewModel: ShopLoopViewModel = hiltViewModel()
                val uiState by viewModel.uiState.collectAsState()
                var currentStep by remember { mutableIntStateOf(0) } // 0 = Builder/Pickup, 1 = Details, 2 = Review

                val shopLocResult = backStackEntry.savedStateHandle.get<Triple<String, Double, Double>>("shop_location")
                val delLocResult = backStackEntry.savedStateHandle.get<Triple<String, Double, Double>>("delivery_location")

                LaunchedEffect(shopLocResult, delLocResult) {
                    shopLocResult?.let { (addr, lat, lng) ->
                        viewModel.updateDraftRequest { it.copy(shopName = addr, shopLat = lat, shopLng = lng) }
                    }
                    delLocResult?.let { (addr, lat, lng) ->
                        viewModel.updateDraftRequest { it.copy(deliveryArea = addr, deliveryLat = lat, deliveryLng = lng) }
                    }
                }

                if (type == "PICKUP") {
                    when (currentStep) {
                        0 -> PickupRequestScreen(
                            initialRequest = uiState.draftRequest,
                            onPickLocation = { locType ->
                                shellNavController.currentBackStackEntry?.savedStateHandle?.set("pick_type", if (locType == "PICKUP_LOCATION") "shop" else "delivery")
                                shellNavController.navigate(Screen.LocationPicker.createRoute("Select Location"))
                            },
                            onNextStepClick = { req ->
                                viewModel.updateDraftRequest { req }
                                currentStep = 1
                            },
                            onNavigateBack = { shellNavController.popBackStack() }
                        )
                        1 -> ShoppingRequestDetailsScreen(
                            initialRequest = uiState.draftRequest,
                            onPickLocation = { locType ->
                                shellNavController.currentBackStackEntry?.savedStateHandle?.set("pick_type", if (locType == "SHOP_LOCATION") "shop" else "delivery")
                                shellNavController.navigate(Screen.LocationPicker.createRoute("Select Location"))
                            },
                            onReviewClick = { req, _ ->
                                viewModel.updateDraftRequest { req }
                                currentStep = 2
                            },
                            onNavigateBack = { currentStep = 0 }
                        )
                        2 -> PublishShoppingRequestScreen(
                            request = uiState.draftRequest,
                            isPublishing = uiState.isPublishing,
                            onPublishClick = {
                                viewModel.publishShoppingRequest { reqId ->
                                    shellNavController.navigate(Screen.ManageShoppingRequest.createRoute(reqId)) {
                                        popUpTo(Screen.ShopLoopHome.route) { inclusive = false }
                                    }
                                }
                            },
                            onNavigateBack = { currentStep = 1 }
                        )
                    }
                } else {
                    when (currentStep) {
                        0 -> ShoppingListBuilderScreen(
                            items = uiState.draftRequest.items,
                            savedLists = uiState.savedLists,
                            onItemsChange = { newItems ->
                                viewModel.updateDraftRequest { it.copy(items = newItems) }
                            },
                            onSaveListAsTemplate = { title, items ->
                                viewModel.saveShoppingListTemplate(title, items)
                            },
                            onNextStepClick = { currentStep = 1 },
                            onNavigateBack = { shellNavController.popBackStack() }
                        )
                        1 -> ShoppingRequestDetailsScreen(
                            initialRequest = uiState.draftRequest,
                            onPickLocation = { locType ->
                                shellNavController.currentBackStackEntry?.savedStateHandle?.set("pick_type", if (locType == "SHOP_LOCATION") "shop" else "delivery")
                                shellNavController.navigate(Screen.LocationPicker.createRoute("Select Location"))
                            },
                            onReviewClick = { req, _ ->
                                viewModel.updateDraftRequest { req }
                                currentStep = 2
                            },
                            onNavigateBack = { currentStep = 0 }
                        )
                        2 -> PublishShoppingRequestScreen(
                            request = uiState.draftRequest,
                            isPublishing = uiState.isPublishing,
                            onPublishClick = {
                                viewModel.publishShoppingRequest { reqId ->
                                    shellNavController.navigate(Screen.ManageShoppingRequest.createRoute(reqId)) {
                                        popUpTo(Screen.ShopLoopHome.route) { inclusive = false }
                                    }
                                }
                            },
                            onNavigateBack = { currentStep = 1 }
                        )
                    }
                }
            }

            composable(
                route = Screen.OfferShoppingHelp.route,
                arguments = listOf(navArgument("quickNow") { type = NavType.BoolType; defaultValue = false })
            ) { backStackEntry ->
                val quickNow = backStackEntry.arguments?.getBoolean("quickNow") ?: false
                val viewModel: ShopLoopViewModel = hiltViewModel()

                val shopLocResult = backStackEntry.savedStateHandle.get<Triple<String, Double, Double>>("shop_location")
                val delLocResult = backStackEntry.savedStateHandle.get<Triple<String, Double, Double>>("delivery_location")

                OfferShoppingHelpScreen(
                    quickNowMode = quickNow,
                    initialShopName = shopLocResult?.first ?: "",
                    initialDeliveryArea = delLocResult?.first ?: "",
                    onPickLocation = { locType ->
                        shellNavController.currentBackStackEntry?.savedStateHandle?.set("pick_type", if (locType == "SHOP_LOCATION") "shop" else "delivery")
                        shellNavController.navigate(Screen.LocationPicker.createRoute("Select Location"))
                    },
                    onPublishOfferClick = { availabilityType, startingArea, shopName, deliveryAreasList, isAlreadyAtShop, plannedArrivalTime, timing, expiryTimestamp, maxReq, capType, restrs, notes ->
                        viewModel.publishHelperOffer(
                            availabilityType = availabilityType,
                            startingArea = startingArea,
                            shopName = shopName,
                            deliveryAreasList = deliveryAreasList,
                            isAlreadyAtShop = isAlreadyAtShop,
                            plannedArrivalTime = plannedArrivalTime,
                            timing = timing,
                            expiryTimestamp = expiryTimestamp,
                            maxRequests = maxReq,
                            capacityType = capType,
                            restrictions = restrs,
                            helperNotes = notes
                        ) {
                            shellNavController.navigate(Screen.Activity.route) {
                                popUpTo(Screen.Home.route) { inclusive = false }
                            }
                        }
                    },
                    onNavigateBack = { shellNavController.popBackStack() }
                )
            }

            composable(
                route = Screen.ShopLoopExplore.route,
                arguments = listOf(navArgument("filter") { type = NavType.StringType; defaultValue = "ALL" })
            ) { backStackEntry ->
                val initialFilter = backStackEntry.arguments?.getString("filter") ?: "ALL"
                val viewModel: ShopLoopViewModel = hiltViewModel()
                val uiState by viewModel.uiState.collectAsState()

                LaunchedEffect(initialFilter) {
                    viewModel.setFilter(initialFilter)
                }

                ShopLoopExploreScreen(
                    requests = uiState.exploreRequests,
                    isLoading = uiState.isLoading,
                    selectedFilter = uiState.selectedFilter,
                    onFilterSelect = { filter -> viewModel.setFilter(filter) },
                    onOfferHelpClick = { req ->
                        shellNavController.navigate(Screen.ManageShoppingRequest.createRoute(req.id!!))
                    },
                    onRequestClick = { req ->
                        shellNavController.navigate(Screen.ManageShoppingRequest.createRoute(req.id!!))
                    },
                    onNavigateBack = { shellNavController.popBackStack() }
                )
            }

            composable(
                route = Screen.ManageShoppingRequest.route,
                arguments = listOf(navArgument("requestId") { type = NavType.StringType })
            ) { backStackEntry ->
                val requestId = backStackEntry.arguments?.getString("requestId") ?: ""
                val viewModel: ShopLoopViewModel = hiltViewModel()
                val uiState by viewModel.uiState.collectAsState()

                LaunchedEffect(requestId) {
                    viewModel.selectRequest(requestId)
                }

                val req = uiState.selectedRequest
                if (req != null) {
                    ManageShoppingRequestScreen(
                        request = req,
                        offers = uiState.selectedRequestOffers,
                        currentUserId = uiState.currentUserId,
                        isLoading = uiState.isLoading,
                        onAcceptOffer = { offer -> viewModel.acceptHelperOffer(offer) },
                        onProposeCounterFee = { counterFee, note ->
                            viewModel.proposeCounterFee(requestId, counterFee, note)
                        },
                        onUpdateStatus = { status -> viewModel.updateRequestStatus(requestId, status) },
                        onUpdateItemStatus = { itemId, status, subName, subPrice, subStatus ->
                            viewModel.updateItemStatus(itemId, status, subName, subPrice, subStatus)
                        },
                        onAddReceipt = { amount -> viewModel.addReceiptAmount(requestId, amount) },
                        onConfirmHandover = { code -> viewModel.confirmHandover(requestId, code) },
                        onSubmitReview = { rating, comment -> viewModel.submitReview(requestId, rating, comment) },
                        onNavigateBack = { shellNavController.popBackStack() }
                    )
                }
            }

            // Profile related
            composable(Screen.EditProfile.route) { backStackEntry ->
                val homeLoc = backStackEntry.savedStateHandle.get<Triple<String, Double, Double>>("home_location")
                val officeLoc = backStackEntry.savedStateHandle.get<Triple<String, Double, Double>>("office_location")
                EditProfileScreen(
                    onNavigateBack = { shellNavController.popBackStack() },
                    onPickLocation = { type ->
                        shellNavController.currentBackStackEntry?.savedStateHandle?.set("pick_type", type)
                        shellNavController.navigate(Screen.LocationPicker.createRoute("Select Location"))
                    },
                    homeLocationResult = homeLoc,
                    officeLocationResult = officeLoc
                )
            }
            composable(Screen.FavoritePlaces.route) { backStackEntry ->
                val locationResult = backStackEntry.savedStateHandle.get<Triple<String, Double, Double>>("location_result")
                FavoritePlacesScreen(
                    onNavigateBack = { shellNavController.popBackStack() },
                    onAddLocation = {
                        shellNavController.currentBackStackEntry?.savedStateHandle?.set("pick_type", "location_result")
                        shellNavController.navigate(Screen.LocationPicker.createRoute("Add Favourite Place"))
                    },
                    locationResult = locationResult
                )
            }
            composable(Screen.MyPosts.route) {
                MyPostsScreen(
                    onNavigateBack = { shellNavController.popBackStack() },
                    onCreatePost = { shellNavController.navigate(Screen.CreatePost.route) },
                    onPostClick = { postId ->
                        shellNavController.navigate(Screen.PostDetails.createRoute(postId))
                    }
                )
            }
            composable(Screen.MyJourneys.route) {
                MyJourneysScreen(
                    onNavigateBack = { shellNavController.popBackStack() },
                    onJourneyClick = { /* Navigate to Journey Details */ }
                )
            }
            composable(Screen.LanguageRegion.route) {
                LanguageRegionScreen(
                    onNavigateBack = { shellNavController.popBackStack() }
                )
            }
            composable(
                route = Screen.LocationPicker.route,
                arguments = listOf(navArgument("title") { type = NavType.StringType })
            ) { backStackEntry ->
                val title = backStackEntry.arguments?.getString("title") ?: "Select Location"
                LocationPickerScreen(
                    title = title,
                    onLocationSelected = { address, lat, lng ->
                        val type = shellNavController.previousBackStackEntry?.savedStateHandle?.get<String>("pick_type") ?: "location"
                        shellNavController.previousBackStackEntry?.savedStateHandle?.set("${type}_location", Triple(address, lat, lng))
                        shellNavController.popBackStack()
                    },
                    onBack = { shellNavController.popBackStack() }
                )
            }
        }
    }
}
