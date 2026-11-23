package ir.kitgroup.partnerManagement.feature.attendance

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import ir.kitgroup.partnerManagement.core.database.dao.AttendanceDao
import ir.kitgroup.partnerManagement.core.database.entity.AttendanceEntity
import ir.kitgroup.partnerManagement.core.ui.util.datastore.MainPreferences
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn

/** لیست کامل تردد‌های ویزیتور جاری، جدیدترین اول */
@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class AttendanceHistoryViewModel @Inject constructor(
    private val attendanceDao: AttendanceDao,
    private val mainPreferences: MainPreferences
) : ViewModel() {

    val records: StateFlow<List<AttendanceEntity>> = flow { emit(mainPreferences.getVisitorId()) }
        .flatMapLatest { id -> attendanceDao.observeAll(id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
}
