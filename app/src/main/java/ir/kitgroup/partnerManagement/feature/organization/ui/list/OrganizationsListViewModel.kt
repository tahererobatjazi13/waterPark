package ir.kitgroup.partnerManagement.feature.organization.ui.list

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import ir.kitgroup.partnerManagement.core.database.dao.VisitorDao
import ir.kitgroup.partnerManagement.core.database.entity.VisitorEntity
import ir.kitgroup.partnerManagement.core.database.model.OrganizationWithDetail
import ir.kitgroup.partnerManagement.core.repository.OrganizationRepository
import ir.kitgroup.partnerManagement.core.ui.util.AppErrorMapper
import ir.kitgroup.partnerManagement.core.ui.util.UiEvent
import ir.kitgroup.partnerManagement.core.ui.util.datastore.MainPreferences
import ir.kitgroup.partnerManagement.core.usecase.CheckCanAddOrganizationUseCase
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlin.coroutines.cancellation.CancellationException

@HiltViewModel
class OrganizationsListViewModel @Inject constructor(
    organizationRepository: OrganizationRepository,
    mainPreferences: MainPreferences,
    private val visitorDao: VisitorDao,
    private val checkCanAddOrganizationUseCase: CheckCanAddOrganizationUseCase
) : ViewModel() {

    var selectedVisitorId by mutableStateOf<String?>(null)
        private set

    fun onVisitorSelected(visitorId: String?) {
        // اگر همان ویزیتور دوباره انتخاب شد، فیلتر برداشته شود؛ در غیر اینصورت ویزیتور جدید ست شود
        selectedVisitorId = if (selectedVisitorId == visitorId) null else visitorId
    }

    // دریافت لیست بازاریابان همراه با مدیریت خطا
    val visitors: StateFlow<List<VisitorEntity>> = visitorDao.observeAll()
        .catch { emit(emptyList()) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    private val _uiEvent = MutableSharedFlow<UiEvent>(extraBufferCapacity = 1)
    val uiEvent = _uiEvent.asSharedFlow()

    val baseUrlFlow: StateFlow<String> = mainPreferences.baseUrlFlow
        .map { it?.trim()?.trimEnd('/').orEmpty() }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = ""
        )

    val organizations: StateFlow<List<OrganizationWithDetail>?> =
        organizationRepository.observeAll()
            .catch { throwable ->
                if (throwable is CancellationException) throw throwable
                _uiEvent.emit(UiEvent.ShowError(AppErrorMapper.map(throwable)))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000),
                initialValue = null
            )

    val availableRegions = organizations.map { list ->
        list?.map { it.regionName }?.filter { it.isNotBlank() }?.distinct() ?: emptyList()
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList()
    )

    var selectedRegionName by mutableStateOf<String?>(null)
        private set

    fun onSelectRegion(regionName: String?) {
        selectedRegionName = if (selectedRegionName == regionName) null else regionName
    }

    fun checkCanNavigateToAddOrganization(onSuccess: () -> Unit) {
        viewModelScope.launch {
            try {
                val error = checkCanAddOrganizationUseCase()

                if (error != null) {
                    _uiEvent.emit(UiEvent.ShowError(error))
                } else {
                    onSuccess()
                }
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                _uiEvent.emit(
                    UiEvent.ShowError(
                        ir.kitgroup.partnerManagement.core.ui.util.UiText
                            .DynamicString("بررسی امکان ثبت سازمان ناموفق بود")
                    )
                )
            }
        }
    }
}
