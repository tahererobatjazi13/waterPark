package ir.kitgroup.partnerManagement.service

import ir.kitgroup.partnerManagement.core.tracking.TrackingWindow
import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.IBinder
import android.os.Looper
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import dagger.hilt.android.AndroidEntryPoint
import ir.kitgroup.partnerManagement.core.database.dao.LocationPointDao
import ir.kitgroup.partnerManagement.core.database.entity.LocationPointEntity
import ir.kitgroup.partnerManagement.core.ui.util.datastore.MainPreferences
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.activity.compose.ManagedActivityResultLauncher
import androidx.activity.result.ActivityResult
import androidx.activity.result.ActivityResultLauncher
import androidx.compose.runtime.produceState
import kotlinx.coroutines.delay
import java.util.Calendar

@AndroidEntryPoint
class TrackingService : Service() {
    @Inject
    lateinit var locationPointDao: LocationPointDao
   @Inject
    lateinit var mainPreferences: MainPreferences

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private lateinit var locationManager: LocationManager

    // هر نقطه‌ی جدید از GPS یا شبکه به اینجا می‌رسد
    private val locationListener = LocationListener { location -> onNewLocation(location) }

    override fun onCreate() {
        super.onCreate()
        locationManager = getSystemService(Context.LOCATION_SERVICE) as LocationManager
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        // startForeground باید سریع صدا زده شود، وگرنه سیستم سرویس را می‌بندد
        startAsForeground()

        // خارج از بازه‌ی ۰۸ تا ۱۷ سرویس نباید کار کند (به‌جز دستور توقف)
        if (intent?.action != ACTION_STOP && !TrackingWindow.isInWindow()) {
            stopTracking()
            return START_NOT_STICKY
        }

        return when (intent?.action) {
            ACTION_STOP -> {
                stopTracking()
                START_NOT_STICKY
            }
            else -> {
                startTracking()
                START_STICKY
            }
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        locationManager.removeUpdates(locationListener)
        serviceScope.cancel()
        super.onDestroy()
    }


    private fun startAsForeground() {
        ServiceCompat.startForeground(
            this,
            NOTIFICATION_ID,
            buildNotification(),
            ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION
        )
    }

    private fun startTracking() {
        if (!hasLocationPermission()) {
            Log.w(TAG, "مجوز مکان داده نشده است")
            stopSelf()
            return
        }

        // GPS و شبکه هر دو فعال می‌شوند، چون Google Play Services در ایران قابل اعتماد نیست
        // زمان حداقل ۳۰ ثانیه و مسافت حداقل ۱۰ متر بین دو به‌روزرسانی
        val providers = listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER)
        providers.filter { locationManager.isProviderEnabled(it) }.forEach { provider ->
            locationManager.requestLocationUpdates(
                provider,
                MIN_TIME_MS,
                MIN_DISTANCE_M,
                locationListener,
                Looper.getMainLooper()
            )
        }
        LocationSyncScheduler.schedulePeriodic(this)

    }

    private fun stopTracking() {
        locationManager.removeUpdates(locationListener)
        LocationSyncScheduler.cancelPeriodic(this)
        LocationSyncScheduler.syncNow(this)
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun onNewLocation(location: Location) {
        // نقطه‌های کم‌دقت (مثلاً از شبکه) ذخیره نمی‌شوند
        if (location.accuracy > MAX_ACCURACY_M) return
        // نقطه‌ی خارج از بازه‌ی مجاز ذخیره نمی‌شود
        if (!TrackingWindow.isInWindow()) return

        serviceScope.launch {
            val visitorId = mainPreferences.getVisitorId()
            if (visitorId.isBlank()) return@launch

            locationPointDao.insert(
                LocationPointEntity(
                    visitorId = visitorId,
                    lat = location.latitude,
                    lng = location.longitude,
                    accuracy = location.accuracy,
                    speed = location.speed,
                    bearing = location.bearing,
                    timestamp = location.time
                )
            )
        }
    }



    private fun hasLocationPermission(): Boolean {
        val fine = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
        val coarse = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION)
        return fine == PackageManager.PERMISSION_GRANTED || coarse == PackageManager.PERMISSION_GRANTED
    }

    private fun createNotificationChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            "ردیابی ویزیتور",
            NotificationManager.IMPORTANCE_LOW
        )
        getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    private fun buildNotification() =
        NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("ردیابی فعال است")
            .setContentText("موقعیت شما در حال ثبت است")
            .setSmallIcon(android.R.drawable.ic_menu_mylocation)
            .setOngoing(true)
            .build()

    companion object {
        const val ACTION_START = "ir.kitgroup.partnerManagement.action.START_TRACKING"
        const val ACTION_STOP = "ir.kitgroup.partnerManagement.action.STOP_TRACKING"

        private const val TAG = "TrackingService"
        private const val CHANNEL_ID = "tracking_channel"
        private const val NOTIFICATION_ID = 1001
        private const val MIN_TIME_MS = 30_000L
        private const val MIN_DISTANCE_M = 10f
        private const val MAX_ACCURACY_M = 50f
    }
}
