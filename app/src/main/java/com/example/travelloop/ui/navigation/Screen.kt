package com.example.travelloop.ui.navigation

sealed class Screen(val route: String) {
    // Root / Auth routes
    object Splash : Screen("splash")
    object Onboarding : Screen("onboarding")
    object Login : Screen("login")
    object Signup : Screen("signup")
    object ProfileSetup : Screen("profile_setup")
    
    // Main Authenticated Shell
    object MainShell : Screen("main_shell")
    
    // Shell Tab Destinations
    object Home : Screen("home")
    object Explore : Screen("explore?postType={postType}") {
        fun createRoute(postType: String? = null) = if (postType != null) "explore?postType=$postType" else "explore"
    }
    object Activity : Screen("activity")
    object Profile : Screen("profile")
    
    // Nested Destinations
    object Search : Screen("search?origin={origin}&destination={destination}&date={date}&timePref={timePref}") {
        fun createRoute(origin: String? = null, destination: String? = null, date: String? = null, timePref: String? = null): String {
            val o = origin?.let { android.net.Uri.encode(it) } ?: ""
            val d = destination?.let { android.net.Uri.encode(it) } ?: ""
            val dt = date?.let { android.net.Uri.encode(it) } ?: ""
            val t = timePref?.let { android.net.Uri.encode(it) } ?: ""
            return "search?origin=$o&destination=$d&date=$dt&timePref=$t"
        }
    }
    object Notifications : Screen("notifications")
    object CreatePost : Screen("create_post")
    object PostDetails : Screen("post_details/{postId}") {
        fun createRoute(postId: String) = "post_details/$postId"
    }
    object JourneyDashboard : Screen("journey_dashboard/{postId}") {
        fun createRoute(postId: String) = "journey_dashboard/$postId"
    }
    object ShoppingDashboard : Screen("shopping_dashboard/{postId}") {
        fun createRoute(postId: String) = "shopping_dashboard/$postId"
    }
    
    // ShopLoop Dedicated Destinations
    object ShopLoopHome : Screen("shoploop_home")
    object CreateShoppingRequest : Screen("create_shopping_request?requestType={requestType}") {
        fun createRoute(requestType: String = "SHOPPING") = "create_shopping_request?requestType=$requestType"
    }
    object OfferShoppingHelp : Screen("offer_shopping_help?quickNow={quickNow}") {
        fun createRoute(quickNow: Boolean = false) = "offer_shopping_help?quickNow=$quickNow"
    }
    object ShopLoopExplore : Screen("shoploop_explore?filter={filter}") {
        fun createRoute(filter: String = "ALL") = "shoploop_explore?filter=$filter"
    }
    object ManageShoppingRequest : Screen("manage_shopping_request/{requestId}") {
        fun createRoute(requestId: String) = "manage_shopping_request/$requestId"
    }
    object SavedShoppingLists : Screen("saved_shopping_lists")

    // Profile related
    object EditProfile : Screen("edit_profile")
    object FavoritePlaces : Screen("favorite_places")
    object MyPosts : Screen("my_posts")
    object MyJourneys : Screen("my_journeys")
    object LanguageRegion : Screen("language_region")
    
    object LocationPicker : Screen("location_picker/{title}") {
        fun createRoute(title: String) = "location_picker/$title"
    }
}
