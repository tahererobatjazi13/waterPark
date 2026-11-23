/*
package ir.kitgroup.partnerManagement.feature.tracking

import android.util.Pair
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import ir.kitgroup.partnerManagement.core.database.entity.VisitorEntity
import ir.kitgroup.partnerManagement.core.network.apiService.ApiService
import ir.kitgroup.partnerManagement.core.network.model.LocationPointDto
import ir.kitgroup.partnerManagement.core.repository.VisitorRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.Collections.emptyList
import javax.inject.Inject

data class VisitorRouteState(
    val loading: Boolean = false,
    val error: String? = null,
    val points: List<LocationPointDto> = emptyList(),
    val route: List<Pair<Double, Double>> = emptyList()
)

@HiltViewModel
class VisitorRouteViewModel @Inject constructor(
    visitorRepository: VisitorRepository,
    private val api: ApiService
) : ViewModel() {

    val visitors: StateFlow<List<VisitorEntity>> = visitorRepository.getAllVisitors()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _state = MutableStateFlow(VisitorRouteState())
    val state: StateFlow<VisitorRouteState> = _state

*/
/*
    fun load(visitorId: String, from: Long, to: Long) {
        viewModelScope.launch {
            _state.value = VisitorRouteState(loading = true)

            val pts: List<LocationPointDto> = if (USE_FAKE_TRACKING) {
                fakeVisitorPoints(visitorId, from)
            } else {
                try {
                    val response = api.getVisitorLocations(visitorId, from, to)

                    if (!response.isSuccessful) {
                        _state.value = VisitorRouteState(
                            error = "خطا در دریافت اطلاعات (${response.code()})"
                        )
                        return@launch
                    }

                    response.body() ?: emptyList()

                } catch (e: Exception) {
                    _state.value = VisitorRouteState(
                        error = "عدم اتصال به سرور"
                    )
                    return@launch
                }
            }

            // نمایش نقاط دریافتی
            _state.value = VisitorRouteState(
                points = pts
            )

            // محاسبه مسیر
            _state.value = VisitorRouteState(
                points = pts,
                route = NeshanDirection.route(pts)
            )
        }
    }
*//*

}
*/
