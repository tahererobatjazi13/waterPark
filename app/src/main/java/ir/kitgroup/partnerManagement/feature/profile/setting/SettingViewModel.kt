package ir.kitgroup.partnerManagement.feature.profile.setting

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import ir.kitgroup.partnerManagement.core.database.AppDatabase
import ir.kitgroup.partnerManagement.core.ui.util.datastore.MainPreferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val database: AppDatabase,
    private val mainPreferences: MainPreferences
) : ViewModel() {
    fun clearAllData(onSuccess: () -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            database.clearAllTables()
            mainPreferences.resetFirstSyncFlag()
            mainPreferences.markDeleteSyncCompleted()

            withContext(Dispatchers.Main) {
                onSuccess()
            }
        }
    }
}
