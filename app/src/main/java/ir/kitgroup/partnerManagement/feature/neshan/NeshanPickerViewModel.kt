package ir.kitgroup.partnerManagement.feature.neshan

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import ir.kitgroup.partnerManagement.core.repository.AppConfigRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import org.maplibre.android.geometry.LatLng
import javax.inject.Inject

@HiltViewModel
class NeshanPickerViewModel @Inject constructor(
    appConfigRepository: AppConfigRepository
) : ViewModel() {

    // مرکز پیش‌فرض دیتابیس؛ اگر دیتابیس خالی یا نامعتبر بود، به عنوان آخرین سنگر تهران استفاده می‌شود
    val defaultCenterLocation: StateFlow<LatLng> = appConfigRepository.observeConfig()
        .map { info ->
            if (info?.latitude != null && info.longitude != null &&
                info.latitude != 0.0 && info.longitude != 0.0
            ) {
                LatLng(info.latitude, info.longitude)
            } else {
                LatLng(35.7000, 51.4000) // Fallback تهران
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = LatLng(35.7000, 51.4000)
        )

    val neshanMapKey: StateFlow<String> = appConfigRepository.observeConfig()
        .map { config -> config?.neshanMobileMapKey.orEmpty() }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = ""
        )
}
