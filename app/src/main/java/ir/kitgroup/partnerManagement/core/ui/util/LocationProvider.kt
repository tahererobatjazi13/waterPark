
package ir.kitgroup.partnerManagement.core.ui.util

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.os.Looper
import androidx.core.content.ContextCompat
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import java.util.concurrent.Executor
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

@Singleton
class LocationProvider @Inject constructor(
    @ApplicationContext private val context: Context
) {

    private val fusedLocationClient: FusedLocationProviderClient =
        LocationServices.getFusedLocationProviderClient(context)

    /**
     * دریافت موقعیت مکانی با استراتژی سریع و هوشمند:
     *
     * 1. بررسی آخرین موقعیت معتبر و تازه
     * 2. در صورت نبود موقعیت مناسب، درخواست موقعیت جدید
     * 3. محدود کردن زمان انتظار با Timeout
     */
    @SuppressLint("MissingPermission")
    suspend fun getCurrentLocation(
        config: LocationConfig = LocationConfig()
    ): LocationResult {

        // بررسی مجوز
        if (!hasLocationPermission()) {
            return LocationResult.PermissionDenied
        }

        // ابتدا آخرین موقعیت شناخته‌شده را بررسی می‌کنیم.
        try {
            val lastLocation = fusedLocationClient.lastLocation.awaitResult()

            if (
                lastLocation != null &&
                isValidLocation(lastLocation) &&
                isFreshLocation(
                    lastLocation,
                    config.maxStalenessMillis
                )
            ) {
                return LocationResult.Success(lastLocation)
            }

        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // در صورت خطا، دریافت موقعیت جدید را امتحان می‌کنیم.
        }

        // بررسی فعال بودن سرویس مکان‌یابی
        if (!isLocationEnabled()) {
            return LocationResult.LocationDisabled
        }

        // درخواست موقعیت جدید
        val currentLocation = fetchCurrentLocationWithTimeout(config)

        return if (
            currentLocation != null &&
            isValidLocation(currentLocation)
        ) {
            LocationResult.Success(currentLocation)
        } else {
            LocationResult.Timeout
        }
    }

    /**
     * دریافت آخرین موقعیت شناخته‌شده بدون انتظار برای GPS
     */
    @SuppressLint("MissingPermission")
    suspend fun getLastKnownLocation(): LocationResult {

        if (!hasLocationPermission()) {
            return LocationResult.PermissionDenied
        }

        return try {

            val location = fusedLocationClient.lastLocation.awaitResult()

            if (location != null && isValidLocation(location)) {
                LocationResult.Success(location)
            } else {
                LocationResult.Error(
                    IllegalStateException("آخرین موقعیت معتبر یافت نشد")
                )
            }

        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            LocationResult.Error(e)
        }
    }

    /**
     * بررسی مجوز دسترسی به موقعیت مکانی
     */
    fun hasLocationPermission(): Boolean {

        val fineGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        val coarseGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        return fineGranted || coarseGranted
    }

    /**
     * بررسی فعال بودن GPS یا Network Location
     */
    fun isLocationEnabled(): Boolean {

        val locationManager = context.getSystemService(
            Context.LOCATION_SERVICE
        ) as LocationManager

        return try {

            locationManager.isProviderEnabled(
                LocationManager.GPS_PROVIDER
            ) || locationManager.isProviderEnabled(
                LocationManager.NETWORK_PROVIDER
            )

        } catch (e: Exception) {
            false
        }
    }

    /**
     * دریافت موقعیت جدید با محدودیت زمانی
     */
    @SuppressLint("MissingPermission")
    private suspend fun fetchCurrentLocationWithTimeout(
        config: LocationConfig
    ): Location? {

        return withTimeoutOrNull(config.timeoutMillis) {

            val cancellationTokenSource = CancellationTokenSource()

            try {

                suspendCancellableCoroutine { continuation ->

                    continuation.invokeOnCancellation {
                        cancellationTokenSource.cancel()
                    }

                    fusedLocationClient.getCurrentLocation(
                        config.priority,
                        cancellationTokenSource.token
                    ).addOnSuccessListener { location ->

                        if (continuation.isActive) {
                            continuation.resume(location)
                        }

                    }.addOnFailureListener { exception ->

                        if (continuation.isActive) {
                            continuation.resumeWithException(exception)
                        }

                    }.addOnCanceledListener {

                        if (continuation.isActive) {
                            continuation.cancel()
                        }
                    }
                }

            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                null
            } finally {
                cancellationTokenSource.cancel()
            }
        }
    }

    /**
     * اعتبارسنجی مختصات
     */
    private fun isValidLocation(location: Location): Boolean {

        return location.latitude.isFinite() &&
                location.longitude.isFinite() &&
                location.latitude in -90.0..90.0 &&
                location.longitude in -180.0..180.0 &&
                !(location.latitude == 0.0 && location.longitude == 0.0)
    }

    /**
     * بررسی تازگی موقعیت
     */
    private fun isFreshLocation(
        location: Location,
        maxStalenessMillis: Long
    ): Boolean {

        val age = System.currentTimeMillis() - location.time

        return age in 0..maxStalenessMillis
    }
}

/**
 * تنظیمات دریافت موقعیت مکانی
 */
data class LocationConfig(

    // حداکثر زمان انتظار برای دریافت موقعیت جدید
    val timeoutMillis: Long = 3_000L,

    // اولویت دریافت موقعیت
    val priority: Int = Priority.PRIORITY_HIGH_ACCURACY,

    // حداکثر قدمت مجاز آخرین موقعیت
    val maxStalenessMillis: Long = 2 * 60_000L
)

/**
 * نتیجه دریافت موقعیت مکانی
 */
sealed class LocationResult {

    data class Success(
        val location: Location
    ) : LocationResult()

    data object PermissionDenied : LocationResult()

    data object LocationDisabled : LocationResult()

    data object Timeout : LocationResult()

    data class Error(
        val exception: Throwable
    ) : LocationResult()
}

/**
 * تبدیل Google Play Services Task به Coroutine
 */
private suspend fun <T> com.google.android.gms.tasks.Task<T>.awaitResult(): T? {

    return suspendCancellableCoroutine { continuation ->

        addOnSuccessListener { result ->

            if (continuation.isActive) {
                continuation.resume(result)
            }

        }.addOnFailureListener { exception ->

            if (continuation.isActive) {
                continuation.resumeWithException(exception)
            }

        }.addOnCanceledListener {

            if (continuation.isActive) {
                continuation.cancel()
            }
        }
    }
}
