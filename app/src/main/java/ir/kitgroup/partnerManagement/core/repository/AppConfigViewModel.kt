
package ir.kitgroup.partnerManagement.core.repository

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import ir.kitgroup.partnerManagement.core.database.entity.AppConfigEntity
import ir.kitgroup.partnerManagement.core.repository.AppConfigRepository
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

@HiltViewModel
class AppConfigViewModel @Inject constructor(
    private val repository: AppConfigRepository
) : ViewModel() {

    private val _config = MutableStateFlow<AppConfigEntity?>(null)
    val config: StateFlow<AppConfigEntity?> = _config.asStateFlow()

    private val _isLoading = MutableStateFlow(true)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    fun loadConfig() {
        viewModelScope.launch {
            _isLoading.value = true

            try {
                _config.value = repository.getConfig()
            } catch (e: Exception) {
                _config.value = null
            } finally {
                _isLoading.value = false
            }
        }
    }

    init {
        loadConfig()
    }
}
