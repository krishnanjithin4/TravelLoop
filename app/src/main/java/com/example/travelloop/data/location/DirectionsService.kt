package com.example.travelloop.data.location

import android.content.Context
import com.example.travelloop.domain.model.RouteInfo
import com.google.android.gms.maps.model.LatLng
import dagger.hilt.android.qualifiers.ApplicationContext
import io.ktor.client.*
import io.ktor.client.call.*
import io.ktor.client.request.*
import io.ktor.http.*
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import javax.inject.Inject
import javax.inject.Singleton

@Serializable
data class RoutesRequest(
    val origin: Waypoint,
    val destination: RoutesRequest.Waypoint,
    val travelMode: String = "DRIVE",
    val units: String = "METRIC"
) {
    @Serializable
    data class Waypoint(val location: Location)

    @Serializable
    data class Location(val latLng: LatLngData)

    @Serializable
    data class LatLngData(val latitude: Double, val longitude: Double)
}

@Serializable
data class RoutesResponse(
    val routes: List<Route>? = null
) {
    @Serializable
    data class Route(
        val distanceMeters: Int? = null,
        val duration: String? = null,
        val polyline: Polyline? = null
    )

    @Serializable
    data class Polyline(
        val encodedPolyline: String? = null
    )
}

@Serializable
data class LegacyDirectionsResponse(
    val status: String? = null,
    val routes: List<LegacyRoute>? = null,
    @SerialName("error_message") val errorMessage: String? = null
) {
    @Serializable
    data class LegacyRoute(
        @SerialName("overview_polyline") val overviewPolyline: OverviewPolyline? = null,
        val legs: List<Leg>? = null
    )

    @Serializable
    data class OverviewPolyline(
        val points: String? = null
    )

    @Serializable
    data class Leg(
        val distance: Distance? = null,
        val duration: Duration? = null
    )

    @Serializable
    data class Distance(val value: Int? = null)
    @Serializable
    data class Duration(val value: Int? = null)
}

@Singleton
class DirectionsService @Inject constructor(
    private val httpClient: HttpClient,
    @ApplicationContext private val context: Context
) {
    private val apiKey: String
        get() {
            return try {
                val bundle = context.packageManager
                    .getApplicationInfo(context.packageName, android.content.pm.PackageManager.GET_META_DATA)
                    .metaData
                bundle.getString("com.google.android.geo.API_KEY") 
                    ?: bundle.get("com.google.android.geo.API_KEY")?.toString()
                    ?: "AIzaSyC1tHKArPlnI2BCVSXflJ3WbVhn4YdRCXA"
            } catch (e: Exception) {
                "AIzaSyC1tHKArPlnI2BCVSXflJ3WbVhn4YdRCXA"
            }
        }

    suspend fun getRoute(origin: LatLng, destination: LatLng): RouteInfo? {
        val currentApiKey = apiKey
        println("TravelLoop: Using Google Maps API Key: ${currentApiKey.take(8)}...")

        // 1. Try Google Routes API V2
        val routesV2Result = tryRoutesV2(origin, destination, currentApiKey)
        if (routesV2Result != null) {
            println("TravelLoop: Success via Routes API V2!")
            return routesV2Result
        }

        // 2. Fallback to Google Directions API (Legacy) via Ktor
        println("TravelLoop: Routes API V2 failed/unavailable. Trying Google Directions API Legacy via Ktor...")
        val legacyResult = tryDirectionsLegacy(origin, destination, currentApiKey)
        if (legacyResult != null) {
            println("TravelLoop: Success via Directions API Legacy!")
            return legacyResult
        }

        // 3. Fallback to Direct HttpURLConnection with raw JSON logging
        println("TravelLoop: Ktor failed. Trying Direct HttpURLConnection for Google Directions API...")
        val connectionResult = tryDirectionsUrlConnection(origin, destination, currentApiKey)
        if (connectionResult != null) {
            println("TravelLoop: Success via Direct HttpURLConnection!")
            return connectionResult
        }

        println("TravelLoop: All Directions API methods failed to return a route.")
        return null
    }

    private suspend fun tryRoutesV2(origin: LatLng, destination: LatLng, key: String): RouteInfo? {
        val url = "https://routes.googleapis.com/directions/v2:computeRoutes"
        val requestBody = RoutesRequest(
            origin = RoutesRequest.Waypoint(RoutesRequest.Location(RoutesRequest.LatLngData(origin.latitude, origin.longitude))),
            destination = RoutesRequest.Waypoint(RoutesRequest.Location(RoutesRequest.LatLngData(destination.latitude, destination.longitude)))
        )

        return try {
            val response: RoutesResponse = httpClient.post(url) {
                header("X-Goog-Api-Key", key)
                header("X-Goog-FieldMask", "routes.duration,routes.distanceMeters,routes.polyline.encodedPolyline")
                contentType(ContentType.Application.Json)
                setBody(requestBody)
            }.body()

            val route = response.routes?.firstOrNull() ?: return null
            val durationSeconds = route.duration?.removeSuffix("s")?.toIntOrNull() ?: 0

            if (!route.polyline?.encodedPolyline.isNullOrBlank()) {
                RouteInfo(
                    distanceMeters = route.distanceMeters ?: 0,
                    durationSeconds = durationSeconds,
                    encodedPolyline = route.polyline?.encodedPolyline
                )
            } else null
        } catch (e: Exception) {
            println("TravelLoop: Routes V2 Exception: ${e.message}")
            null
        }
    }

    private suspend fun tryDirectionsLegacy(origin: LatLng, destination: LatLng, key: String): RouteInfo? {
        val url = "https://maps.googleapis.com/maps/api/directions/json?origin=${origin.latitude},${origin.longitude}&destination=${destination.latitude},${destination.longitude}&mode=driving&key=$key"

        return try {
            val response: LegacyDirectionsResponse = httpClient.get(url).body()
            if (response.status == "OK" && !response.routes.isNullOrEmpty()) {
                val route = response.routes.first()
                val polyline = route.overviewPolyline?.points
                val leg = route.legs?.firstOrNull()
                val dist = leg?.distance?.value ?: 0
                val dur = leg?.duration?.value ?: 0

                if (!polyline.isNullOrBlank()) {
                    RouteInfo(
                        distanceMeters = dist,
                        durationSeconds = dur,
                        encodedPolyline = polyline
                    )
                } else null
            } else {
                println("TravelLoop: Directions Legacy Status=${response.status}, Error=${response.errorMessage}")
                null
            }
        } catch (e: Exception) {
            println("TravelLoop: Directions Legacy Exception: ${e.message}")
            null
        }
    }

    private suspend fun tryDirectionsUrlConnection(origin: LatLng, destination: LatLng, key: String): RouteInfo? {
        return kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            try {
                val urlString = "https://maps.googleapis.com/maps/api/directions/json?origin=${origin.latitude},${origin.longitude}&destination=${destination.latitude},${destination.longitude}&mode=driving&key=$key"
                val url = java.net.URL(urlString)
                val connection = url.openConnection() as java.net.HttpURLConnection
                connection.requestMethod = "GET"
                connection.connectTimeout = 8000
                connection.readTimeout = 8000

                val responseCode = connection.responseCode
                val inputStream = if (responseCode in 200..299) connection.inputStream else connection.errorStream
                val rawJson = inputStream.bufferedReader().use { it.readText() }
                println("TravelLoop: Direct URLConnection Raw JSON Response: $rawJson")

                val json = kotlinx.serialization.json.Json { ignoreUnknownKeys = true; isLenient = true }
                val parsed = json.decodeFromString<LegacyDirectionsResponse>(rawJson)

                if (parsed.status == "OK" && !parsed.routes.isNullOrEmpty()) {
                    val route = parsed.routes.first()
                    val polyline = route.overviewPolyline?.points
                    val leg = route.legs?.firstOrNull()
                    val dist = leg?.distance?.value ?: 0
                    val dur = leg?.duration?.value ?: 0

                    if (!polyline.isNullOrBlank()) {
                        RouteInfo(
                            distanceMeters = dist,
                            durationSeconds = dur,
                            encodedPolyline = polyline
                        )
                    } else null
                } else {
                    println("TravelLoop: Direct URLConnection Legacy Status=${parsed.status}, Error=${parsed.errorMessage}")
                    null
                }
            } catch (e: Exception) {
                println("TravelLoop: Direct URLConnection Exception: ${e.message}")
                e.printStackTrace()
                null
            }
        }
    }
}
