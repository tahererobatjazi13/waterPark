package ir.kitgroup.partnerManagement.feature.profile.setting.repository


import ir.kitgroup.partnerManagement.core.database.AppDatabase
import ir.kitgroup.partnerManagement.core.ui.util.datastore.MainPreferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SettingRepository @Inject constructor(
    private val database: AppDatabase,
    private val mainPreferences: MainPreferences
) { suspend fun clearAllData() = withContext(Dispatchers.IO) {
    database.clearAllTables()

    // mainPreferences.clearSyncStatus()
}
}
