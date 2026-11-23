package ir.kitgroup.partnerManagement

import android.app.Application
import androidx.hilt.work.HiltWorkerFactory
import androidx.preference.PreferenceManager
import dagger.hilt.android.HiltAndroidApp
import ir.kitgroup.partnerManagement.core.network.BaseUrlProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import org.osmdroid.config.Configuration
import javax.inject.Inject
import ir.kitgroup.partnerManagement.core.tracking.TrackingScheduler

@HiltAndroidApp
class MyBaseApplication : Application(), androidx.work.Configuration.Provider {

    @Inject
    lateinit var baseUrlProvider: BaseUrlProvider

    @Inject
    lateinit var workerFactory: HiltWorkerFactory

    override val workManagerConfiguration: androidx.work.Configuration
        get() = androidx.work.Configuration.Builder()
            .setWorkerFactory(workerFactory)
            .build()

    override fun onCreate() {
        super.onCreate()
        TrackingScheduler.rescheduleAll(this)

        Configuration.getInstance().userAgentValue = packageName
        Configuration.getInstance().load(this, PreferenceManager.getDefaultSharedPreferences(this))

        CoroutineScope(
            SupervisorJob() + Dispatchers.IO
        ).launch {
            baseUrlProvider.init()
        }
    }
}
