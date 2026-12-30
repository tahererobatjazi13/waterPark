package ir.kitgroup.partnerManagement.feature.meeting.trip

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import ir.kitgroup.partnerManagement.core.repository.MeetingRepository
import ir.kitgroup.partnerManagement.feature.tracking.model.RouteWaypoint
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch
import javax.inject.Inject

data class StopDetailItem(
    val sequenceNumber: Int,
    val name: String,
    val address: String,
    val waypoint: RouteWaypoint
)

@HiltViewModel
class VisitRouteMapViewModel @Inject constructor(
    private val meetingRepository: MeetingRepository
) : ViewModel() {

    private val _waypoints = MutableStateFlow<List<RouteWaypoint>>(emptyList())
    val waypoints: StateFlow<List<RouteWaypoint>> = _waypoints.asStateFlow()

    private val _routePoints = MutableStateFlow<List<Pair<Double, Double>>>(emptyList())
    val routePoints: StateFlow<List<Pair<Double, Double>>> = _routePoints.asStateFlow()

    private val _stopsDetailList = MutableStateFlow<List<StopDetailItem>>(emptyList())
    val stopsDetailList: StateFlow<List<StopDetailItem>> = _stopsDetailList.asStateFlow()

    fun loadRouteForIds(sortedIds: List<String>) {
        viewModelScope.launch {
            val allMeetings = meetingRepository.observeAll().firstOrNull() ?: emptyList()

            val stopItems = sortedIds.mapNotNull { orgId ->
                val match = allMeetings.find {
                    it.organization?.organizationId == orgId
                } ?: return@mapNotNull null

                val org = match.organization ?: return@mapNotNull null
                val lat = org.latitude ?: return@mapNotNull null
                val lng = org.longitude ?: return@mapNotNull null

                if (lat == 0.0 || lng == 0.0) {
                    return@mapNotNull null
                }

                match to org
            }.mapIndexed { index, (match, org) ->
                val waypoint = RouteWaypoint(
                    lat = requireNotNull(org.latitude),
                    lng = requireNotNull(org.longitude),
                    time = match.meeting.visitDate ?: ""
                )

                StopDetailItem(
                    sequenceNumber = index + 1,
                    name = org.name ?: "ایستگاه ${index + 1}",
                    address = org.address ?: "",
                    waypoint = waypoint
                )
            }

            _stopsDetailList.value = stopItems
            _waypoints.value = stopItems.map { it.waypoint }
            _routePoints.value = stopItems.map {
                Pair(it.waypoint.lat, it.waypoint.lng)
            }
        }
    }


    /*
        fun loadRouteForIds(sortedIds: List<String>) {
            viewModelScope.launch {
                val allMeetings = meetingRepository.observeAll().firstOrNull() ?: emptyList()

                val stopItems = sortedIds.mapIndexedNotNull { index, orgId ->
                    val match = allMeetings.find { it.organization?.organizationId == orgId }
                    val org = match?.organization
                    if (org != null && org.latitude != null && org.longitude != null && org.latitude != 0.0) {
                        val waypoint = RouteWaypoint(
                            lat = org.latitude,
                            lng = org.longitude,
                            time = match.meeting.visitDate ?: ""
                        )
                        StopDetailItem(
                            sequenceNumber = index + 1, // شماره ۱ برای اولین مقصد بهینه، ۲ برای دومی و ...
                            name = org.name ?: "ایستگاه ${index + 1}",
                            address = org.address ?: "",
                            waypoint = waypoint
                        )
                    } else null
                }

                _stopsDetailList.value = stopItems
                _waypoints.value = stopItems.map { it.waypoint }
                _routePoints.value = stopItems.map { Pair(it.waypoint.lat, it.waypoint.lng) }
            }
        }
    */
}
