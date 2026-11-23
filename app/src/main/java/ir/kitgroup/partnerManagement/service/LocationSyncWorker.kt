package ir.kitgroup.partnerManagement.service

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import ir.kitgroup.partnerManagement.core.repository.TrackingRepository

@HiltWorker
class LocationSyncWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val trackingRepository: TrackingRepository
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        // تا خالی شدن صف، دسته‌دسته ارسال می‌شود
        while (true) {
            val result = trackingRepository.uploadPendingBatch()
            val sent = result.getOrElse { return Result.retry() }
            if (sent == 0) break
        }
        trackingRepository.cleanup()
        return Result.success()
    }
}
