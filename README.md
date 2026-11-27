# 🌍 TravelLoop

**TravelLoop** is a modern Android application designed for community travel coordination, ride-sharing, and peer-to-peer shopping assistance (**ShopLoop**). Travelers can publish their upcoming journeys, share available seats or luggage capacity, track live route progress, and help community members pick up and deliver shopping items along their route.

---

## ✨ Key Features

### 🚗 Ride & Journey Sharing
- **Publish & Discover Trips**: Create travel posts with origin, destination, intermediate stops, departure schedules, and contribution estimates.
- **Interactive Maps & Routing**: Powered by Google Maps, Places API, and Directions API with route polylines and location pickers.
- **Join Requests & Passenger Management**: Request to join trips, manage passenger approvals, and post trip announcements.
- **Live Journey Dashboard**: Track real-time journey progress, stops, and schedule statuses.

### 🛍️ ShopLoop (Peer-to-Peer Shopping Companion)
- **3-Step Shopping Request Builder**: Create detailed shopping lists, specify pickup/delivery locations, and publish shopping requests.
- **Helper Offers & Negotiations**: Travelers can offer to fulfill shopping requests and negotiate delivery fees or terms directly in-app.
- **Saved Shopping Lists**: Save and reuse frequent shopping lists for quick publishing.
- **Ratings & Reviews**: Mutual review system for both travel hosts/passengers and ShopLoop helpers.

### 🔐 Authentication, Profiles & Localization
- **Supabase Auth & Biometric Login**: Secure email/OTP authentication with fingerprint/biometric quick sign-in.
- **Rich User Profiles**: Manage favorite places, active posts, journey history, and public profiles.
- **Multi-Language & Regional Support**: Localized UI supporting English (`en`), Arabic (`ar`), Bengali (`bn`), Hindi (`hi`), Malayalam (`ml`), and Urdu (`ur`).

---

## 🛠️ Tech Stack & Architecture

- **Language**: [Kotlin](https://kotlinlang.org/)
- **UI Framework**: [Jetpack Compose](https://developer.android.com/compose) (Material 3)
- **Architecture**: Clean Architecture (`data`, `domain`, `ui`) + MVVM
- **Dependency Injection**: [Hilt (Dagger)](https://dagger.dev/hilt/)
- **Backend & Database**: [Supabase](https://supabase.com/) (PostgREST, Auth, Realtime, Storage)
- **Networking & Serialization**: Ktor Client & Kotlinx Serialization
- **Maps & Location**: Google Maps Compose, Play Services Location, Google Places & Directions APIs
- **Image Loading**: [Coil](https://coil-kt.github.io/coil/)
- **Security**: AndroidX Biometric API

---

## 📂 Project Structure

```text
com.example.travelloop
├── data/
│   ├── location/       # DirectionsService, LocationService, PlacesService
│   └── repository/     # Supabase repository implementations
├── di/                 # Hilt modules (Supabase, GoogleMaps, Network, Repository)
├── domain/
│   ├── model/          # Data models (Post, Journey, ShoppingRequest, UserProfile, etc.)
│   ├── repository/     # Repository interfaces
│   └── util/           # ScheduleEvaluator & domain utilities
└── ui/
    ├── components/     # Reusable Compose UI components (TLButtons, TLHeader, WheelPicker, etc.)
    ├── navigation/     # App navigation routes
    ├── screens/        # Feature screens & ViewModels (Home, Feed, Post, ShopLoop, Profile, Auth)
    ├── theme/          # Material 3 Color, Typography, and Theme configuration
    └── util/           # LanguageManager, CountryManager, PolylineUtil, ContributionCalculator
```

---

## 🚀 Getting Started

### Prerequisites
- **Android Studio** Ladybug or newer
- **JDK 11** or higher
- **Android SDK 35** (Min SDK 24)

### Setup & Installation

1. **Clone the repository**
   ```bash
   git clone https://github.com/krishnanjithin4/TravelLoop.git
   cd TravelLoop
   ```

2. **Configure API Keys (Optional Override)**
   You can configure your keys in `local.properties` at the project root:
   ```properties
   SUPABASE_URL=your_supabase_project_url
   SUPABASE_KEY=your_supabase_anon_key
   GOOGLE_MAPS_KEY=your_google_maps_api_key
   ```

3. **Database Setup**
   Run the SQL migration scripts in your Supabase SQL Editor:
   - `supabase_migration.sql`
   - `supabase_shoploop_migration.sql`

4. **Build and Run**
   Open the project in Android Studio, let Gradle sync, and run the `app` configuration on an emulator or physical Android device.

---

## 👤 Author

**Jithin Krishnan P B**
- GitHub: [@krishnanjithin4](https://github.com/krishnanjithin4)
