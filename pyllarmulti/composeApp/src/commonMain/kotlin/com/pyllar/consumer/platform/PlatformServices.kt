package com.pyllar.consumer.platform

/**
 * Platform-specific device information provider.
 *
 * Implementations should be lightweight wrappers around platform APIs
 * (e.g. Android [Build], [Settings.Secure], iOS UIDevice, etc.).
 */
interface DeviceInfoProvider {
    fun getDeviceId(): String?
    fun getOsName(): String
    fun getOsVersion(): String
    fun getAppVersion(): String?
}

/**
 * Abstraction over platform push-token storage.
 *
 * Implementations are responsible for returning the most recent
 * push token if available, or null when unknown.
 */
interface PushTokenProvider {
    suspend fun getPushToken(): String?
}

/**
 * Minimal analytics abstraction that shared ViewModels/screens
 * can depend on without importing platform SDKs directly.
 */
interface AnalyticsTracker {
    fun logEvent(name: String, params: Map<String, Any?> = emptyMap())
    fun logScreenView(screenName: String)
}

/**
 * Abstraction for triggering app-update checks from shared code.
 *
 * Platform implementations decide how to schedule or perform
 * the actual update check and UI.
 */
interface UpdateManager {
    /**
     * Request that the platform schedules or performs an update check.
     * The call should be safe to make repeatedly.
     */
    fun scheduleUpdateCheck()
}

/**
 * Snapshot of the current OS-level permission and GPS state.
 * All fields are synchronously readable on both Android and iOS.
 */
data class PermissionStatus(
    val notificationsGranted: Boolean,
    val locationGranted: Boolean,
    val gpsEnabled: Boolean
)

/**
 * Platform abstraction for runtime permission requests.
 *
 * - [checkStatus] is safe to call from a Composable (synchronous, no side effects).
 * - [requestNotifications] and [requestLocation] suspend until the OS dialog is
 *   dismissed. The flow always continues regardless of the user's choice.
 */
interface PermissionManager {
    fun checkStatus(): PermissionStatus
    suspend fun requestNotifications(): Boolean
    suspend fun requestLocation(): Boolean
}

/**
 * Data class for UPI app information
 */
data class UpiAppInfo(
    val packageName: String,
    val displayName: String,
    val icon: androidx.compose.ui.graphics.ImageBitmap? = null
)

/**
 * Interface for triggering platform-specific actions like opening URLs or sharing content.
 */
interface PlatformActions {
    fun openUrl(url: String)
    /**
     * Opens [url] in Chrome (Android) or default browser (fallback / iOS).
     * Calls [onResult] on the main thread with whether launching succeeded.
     */
    fun openInBrowser(url: String, onResult: ((Boolean) -> Unit)? = null): Boolean
    fun openUpiUrl(url: String, packageName: String? = null)
    fun shareText(text: String, title: String = "Share")
    fun shareImage(imageBytes: ByteArray, text: String? = null, title: String = "Share")
    fun shareImageToWhatsApp(imageBytes: ByteArray, message: String)
    fun shareReferral(referralCode: String, text: String, toWhatsApp: Boolean)
    fun openWhatsApp(phoneNumber: String, message: String)
    fun getInstalledUpiApps(): List<UpiAppInfo>
    fun openAppSettings()
    fun generateReferralLink(referrerId: String, onComplete: (String?) -> Unit)
    fun requestInAppReview(
        screenName: String = "InvestmentDashboardV2",
        silentFallback: Boolean = false,
        trigger: String = "manual"
    )
    fun playRedemptionSuccessSound()
}

/**
 * Provider interface for platform-specific AppsFlyer/Google attribution parameters.
 */
interface AttributionProvider {
    fun getReferralCode(): String?
    fun getMediaSource(): String?
    fun getCampaign(): String?
    fun getCampaignId(): String?
    fun getAdSet(): String?
    fun getAfStatus(): String?
    fun getChannel(): String?
    fun getGclid(): String?
    fun getGbraid(): String?
    fun getWbraid(): String?

    /**
     * Attribution from whichever non-AppsFlyer provider is currently wired (e.g. Singular).
     * Generic by design: adding a future provider means changing what populates this,
     * not adding new fields/columns end-to-end.
     */
    fun getProviderAttribution(): ProviderAttribution?
}

/**
 * A single provider's attribution payload, tagged with which provider it came from.
 */
data class ProviderAttribution(
    val provider: String,
    val mediaSource: String? = null,
    val campaign: String? = null,
    val campaignId: String? = null,
    val adSet: String? = null
)

/**
 * Platform-independent representation of geographic coordinates.
 */
data class LocationCoordinates(
    val latitude: Double,
    val longitude: Double
)

/**
 * Platform-independent geocoded address representation.
 */
data class GeocodedAddress(
    val city: String,
    val pincode: String
)

/**
 * Abstraction for fetching the current device location and geocoding.
 *
 * Implementations should handle platform-specific location services
 * (e.g., FusedLocationProvider on Android, CLLocationManager on iOS).
 */
interface LocationProvider {
    /**
     * Attempts to fetch the current location.
     * Returns null if permissions are missing or location services are disabled.
     */
    suspend fun getCurrentLocation(): LocationCoordinates?

    /**
     * Reverse geocodes coordinates into a city and pincode.
     */
    suspend fun reverseGeocode(latitude: Double, longitude: Double): GeocodedAddress?
}
