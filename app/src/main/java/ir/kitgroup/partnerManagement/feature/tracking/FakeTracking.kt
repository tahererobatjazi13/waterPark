package ir.kitgroup.partnerManagement.feature.tracking

import ir.kitgroup.partnerManagement.core.network.model.LocationPointDto


const val USE_FAKE_TRACKING = true
const val ONLINE_WINDOW_MS = 5 * 60_000L

fun fakeVisitorPoints(visitorId: String, startMillis: Long): List<LocationPointDto> {
    val c = listOf(
        35.6998 to 51.3380, 35.7010 to 51.3560, 35.7015 to 51.3700, 35.7019 to 51.3890,
        35.7005 to 51.4060, 35.7010 to 51.4200, 35.7000 to 51.4330, 35.7030 to 51.4480,
        35.7200 to 51.4300, 35.7400 to 51.4200, 35.7600 to 51.4100, 35.7570 to 51.4000
    )
    return c.mapIndexed { i, (la, lo) ->
        LocationPointDto(visitorId, la, lo, 10f, 8f, 90f, startMillis + i * 5 * 60_000L)
    }
}


fun fakeLastSeen(id: String, now: Long): Long =
    if (id.hashCode() % 2 == 0) now - 60_000L else now - 3 * 3_600_000L

