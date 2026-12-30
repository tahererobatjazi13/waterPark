package ir.kitgroup.partnerManagement.feature.update

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import ir.kitgroup.partnerManagement.core.database.entity.AppConfigEntity
import ir.kitgroup.partnerManagement.core.repository.AppConfigRepository
import ir.kitgroup.partnerManagement.core.ui.util.AppVersionUtils
import ir.kitgroup.partnerManagement.feature.dashboard.repository.SyncRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class AppUpdateViewModel @Inject constructor(
    application: Application,
    private val appConfigRepository: AppConfigRepository,
    private val syncRepository: SyncRepository
) : AndroidViewModel(application) {

    private val _state = MutableStateFlow(AppUpdateState())
    val state: StateFlow<AppUpdateState> = _state.asStateFlow()

    init {
        // اجرای سینک در همان لحظهٔ اول استارت برنامه
        fetchConfigAndCheck()
    }

    fun fetchConfigAndCheck() {
        viewModelScope.launch {
            try {
                syncRepository.syncData()
            } catch (e: Exception) {
                // در صورت عدم دسترسی به اینترنت، اپلیکیشن بلافاصله از آخرین مقدار ذخیره‌شده در Room استفاده می‌کند
            }
        }

        // گوش دادن به تغییرات کانفیگ در Room
        viewModelScope.launch {
            appConfigRepository.observeConfig().collectLatest { config ->
                evaluateConfig(config)
            }
        }
    }

    private fun evaluateConfig(config: AppConfigEntity?) {
        if (config == null) {
            _state.value = AppUpdateState(type = UpdateType.NONE)
            return
        }

        val installed = AppVersionUtils.installedVersionName(getApplication())
        val serverVersion = config.lastVerApp.orEmpty()
        val status = config.statusUpApp.trim().toIntOrNull() ?: 0

        // اگر status برابر 0 باشد، نوع آپدیت NONE است و دیالوگ مطلقاً نمایش داده نمی‌شود
        val type = when {
            status == 0 -> UpdateType.NONE
            !AppVersionUtils.isNewerVersion(serverVersion, installed) -> UpdateType.NONE
            status == 1 -> UpdateType.OPTIONAL
            status == 2 -> UpdateType.FORCED
            else -> UpdateType.NONE
        }

        _state.value = AppUpdateState(
            type = type,
            newVersion = serverVersion,
            updateLink = config.linkUpdateApp.orEmpty(),
            dismissed = if (type == UpdateType.OPTIONAL) _state.value.dismissed else false
        )
    }

    fun onContinue() {
        if (_state.value.type == UpdateType.OPTIONAL) {
            _state.value = _state.value.copy(dismissed = true)
        }
    }
}
