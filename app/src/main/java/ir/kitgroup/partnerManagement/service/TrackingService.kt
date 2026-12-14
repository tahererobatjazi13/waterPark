package ir.kitgroup.partnerManagement.service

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
import ir.kitgroup.partnerManagement.core.database.dao.AppConfigDao
import ir.kitgroup.partnerManagement.core.database.dao.LocationPointDao
import ir.kitgroup.partnerManagement.core.database.entity.LocationPointEntity
import ir.kitgroup.partnerManagement.core.tracking.TrackingWindow
import ir.kitgroup.partnerManagement.core.ui.util.datastore.MainPreferences
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

@AndroidEntryPoint
class TrackingService : Service() {

    @Inject
    lateinit var locationPointDao: LocationPointDao

    @Inject
    lateinit var appConfigDao: AppConfigDao

    @Inject
    lateinit var mainPreferences: MainPreferences

    @Inject
    lateinit var trackingWindow: TrackingWindow

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private lateinit var locationManager: LocationManager

    private val locationListener = object : LocationListener {
        override fun onLocationChanged(location: Location) {
            onNewLocation(location)
        }

        @Deprecated("Deprecated in Java")
        override fun onStatusChanged(provider: String?, status: Int, extras: android.os.Bundle?) {}

        override fun onProviderEnabled(provider: String) {
            Log.d(TAG, "✅ Provider فعال شد: $provider")
        }

        override fun onProviderDisabled(provider: String) {
            Log.w(TAG, "⚠️ Provider غیرفعال شد: $provider")
        }
    }

    override fun onCreate() {
        super.onCreate()
        locationManager = getSystemService(Context.LOCATION_SERVICE) as LocationManager
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startAsForeground()

        serviceScope.launch {
            if (intent?.action != ACTION_STOP && !trackingWindow.isInWindow()) {
                stopTracking()
                return@launch
            }

            when (intent?.action) {
                ACTION_STOP -> stopTracking()
                else -> {
                    // ۲. خواندن مقادیر کانفیگ از دیتابیس Room
                    val config = appConfigDao.getConfig()

                    // تبدیل زمان از دقیقه به میلی‌ثانیه (پیش‌فرض ۵ دقیقه)
                    val timeTrackingMinutes = config?.timeTracking?.toLongOrNull() ?: DEFAULT_TIME_MINUTES
                    val minTimeMs = timeTrackingMinutes * 60 * 1000L

                    // تبدیل مسافت به متر (پیش‌فرض ۳۰ متر)
                    val minDistanceM = config?.distanceTracking?.toFloatOrNull() ?: DEFAULT_DISTANCE_M

                    // ۳. راه‌اندازی ردیابی در Main Thread با مقادیر دیتابیس
                    withContext(Dispatchers.Main) {
                        startTracking(minTimeMs, minDistanceM)
                    }
                }
            }
        }

        return START_STICKY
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

    // متد اصلاح شده با دریافت مقادیر داینامیک
    private fun startTracking(minTimeMs: Long, minDistanceM: Float) {
        if (!hasLocationPermission()) {
            Log.w(TAG, "❌ مجوز مکان داده نشده است")
            stopSelf()
            return
        }

        Log.d(TAG, "✅ شروع ردیابی با مقادیر دیتابیس - فاصله زمانی: ${minTimeMs / 1000} ثانیه (${minTimeMs / 60000} دقیقه), فاصله مکانی: $minDistanceM متر")

        val providers = listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER)
        val enabledProviders = providers.filter { locationManager.isProviderEnabled(it) }

        Log.d(TAG, "📡 Providers فعال: ${enabledProviders.joinToString()}")

        if (enabledProviders.isEmpty()) {
            Log.e(TAG, "❌ هیچ Location Provider فعالی وجود ندارد!")
            stopSelf()
            return
        }

        // حذف لیسنرهای قبلی جهت جلوگیری از رجیستر تکراری در شروع مجدد
        locationManager.removeUpdates(locationListener)

        enabledProviders.forEach { provider ->
            locationManager.requestLocationUpdates(
                provider,
                minTimeMs,
                minDistanceM,
                locationListener,
                Looper.getMainLooper()
            )
            Log.d(TAG, "✅ Location updates برای $provider فعال شد")
        }

        LocationSyncScheduler.schedulePeriodic(this)
        Log.d(TAG, "✅ Sync scheduler راه‌اندازی شد")
    }

    private fun stopTracking() {
        locationManager.removeUpdates(locationListener)
        LocationSyncScheduler.cancelPeriodic(this)
        LocationSyncScheduler.syncNow(this)
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun onNewLocation(location: Location) {
        Log.d(TAG, "📍 موقعیت جدید دریافت شد: lat=${location.latitude}, lng=${location.longitude}, accuracy=${location.accuracy}m")

        if (location.accuracy > MAX_ACCURACY_M) {
            Log.w(TAG, "❌ موقعیت رد شد؛ دقت ${location.accuracy} متر است")
            return
        }

        Log.d(TAG, "✅ موقعیت برای ذخیره‌سازی پذیرفته شد")

        serviceScope.launch {
            val inWindow = trackingWindow.isInWindow()
            Log.d(TAG, "🕐 بررسی بازه کاری: $inWindow")

            if (!inWindow) {
                Log.w(TAG, "⚠️ خارج از بازه کاری - نقطه ذخیره نشد")
                return@launch
            }

            val visitorId = mainPreferences.getVisitorId()
            Log.d(TAG, "👤 VisitorId: '$visitorId'")

            if (visitorId.isBlank()) {
                Log.e(TAG, "❌ VisitorId خالی است - نقطه ذخیره نشد!")
                return@launch
            }

            try {
                val entity = LocationPointEntity(
                    visitorId = visitorId,
                    lat = location.latitude,
                    lng = location.longitude,
                    accuracy = location.accuracy,
                    speed = location.speed,
                    bearing = location.bearing,
                    timestamp = location.time
                )

                val id = locationPointDao.insert(entity)
                Log.i(TAG, "✅ نقطه با موفقیت ذخیره شد - ID: $id")

                val unsyncedCount = locationPointDao.getUnsynced(1000).size
                Log.d(TAG, "📊 تعداد نقاط ارسال‌نشده: $unsyncedCount")

            } catch (e: Exception) {
                Log.e(TAG, "❌ خطا در ذخیره نقطه: ${e.message}", e)
            }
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

        // مقادیر Fallback در صورت خالی بودن دیتابیس
        private const val DEFAULT_TIME_MINUTES = 5L
        private const val DEFAULT_DISTANCE_M = 30f
        private const val MAX_ACCURACY_M = 150f
    }
}
