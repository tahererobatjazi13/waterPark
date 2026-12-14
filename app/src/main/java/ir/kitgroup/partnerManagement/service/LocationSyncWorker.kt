
package ir.kitgroup.partnerManagement.service

import android.content.Context
import android.util.Log
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import ir.kitgroup.partnerManagement.feature.tracking.repository.TrackingRepository

@HiltWorker
class LocationSyncWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val trackingRepository: TrackingRepository
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        Log.d(TAG, "🔄 شروع سینک نقاط GPS...")

        var totalSent = 0

        // ارسال نقاط تا خالی شدن صف
        while (true) {

            val result = trackingRepository.uploadPendingBatch()

            val sent = result.getOrElse { error ->
                Log.e(TAG, "❌ خطا در آپلود: ${error.message}", error)
                return Result.retry()
            }

            if (sent == 0) {
                Log.d(TAG, "✅ همه نقاط ارسال شدند - جمع: $totalSent")
                break
            }

            totalSent += sent
            Log.d(TAG, "📤 $sent نقطه ارسال شد - جمع تا الان: $totalSent")
        }

        // پاک‌سازی نقاط قدیمی ارسال‌شده
        Log.d(TAG, "🗑️ پاک‌سازی نقاط قدیمی...")
        trackingRepository.cleanup()

        return Result.success()
    }

    companion object {
        private const val TAG = "LocationSyncWorker"
    }
}
