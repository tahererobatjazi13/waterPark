/*
package ir.kitgroup.partnerManagement.feature.tracking

import androidx.compose.ui.layout.HorizontalRuler.Companion.maxOf
import androidx.core.util.Pair
import ir.kitgroup.partnerManagement.core.network.model.LocationPointDto
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import ir.kitgroup.partnerManagement.BuildConfig
import java.net.HttpURLConnection
import java.net.URL
import java.util.ArrayList
import java.util.Collections.emptyList

*/
/** مسیریابی نشان. خروجی: لیست (lat, lng). در خطا یا نبود کلید، لیست خالی. *//*

object NeshanDirection {
    private const val MAX_WAYPOINTS = 8

    suspend fun route(points: List<LocationPointDto>): List<Pair<Double, Double>> =
        withContext(Dispatchers.IO) {
            if (points.size < 2 || BuildConfig.NESHAN_API_KEY.isBlank()) return@withContext emptyList()
            try {
                val mid = points.subList(1, points.lastIndex)
                val step = maxOf(1, (mid.size + MAX_WAYPOINTS - 1) / MAX_WAYPOINTS)
                val wp = mid.filterIndexed { i, _ -> i % step == 0 }.take(MAX_WAYPOINTS)
                fun s(p: LocationPointDto) = "${p.lat},${p.lng}"
                var url = "https://api.neshan.org/v4/direction?type=car" +
                        "&origin=${s(points.first())}&destination=${s(points.last())}"
                if (wp.isNotEmpty()) url += "&waypoints=" + wp.joinToString("|") { s(it) }
                val c = URL(url).openConnection() as HttpURLConnection
                c.setRequestProperty("Api-Key", BuildConfig.NESHAN_API_KEY)
                c.connectTimeout = 10_000; c.readTimeout = 15_000
                if (c.responseCode != 200) return@withContext emptyList()
                val json = JSONObject(c.inputStream.bufferedReader().readText())
                val legs = json.getJSONArray("routes").getJSONObject(0).getJSONArray("legs")
                val out = ArrayList<Pair<Double, Double>>()
                for (i in 0 until legs.length()) {
                    val steps = legs.getJSONObject(i).getJSONArray("steps")
                    for (j in 0 until steps.length()) out += decode(
                        steps.getJSONObject(j).getString("polyline")
                    )
                }
                out
            } catch (e: Exception) {
                emptyList()
            }
        }

    private fun decode(enc: String): List<Pair<Double, Double>> {
        val r = ArrayList<Pair<Double, Double>>();
        var i = 0;
        var la = 0;
        var lo = 0
        while (i < enc.length) {
            var sh = 0;
            var res = 0;
            var b: Int
            do {
                b = enc[i++].code - 63; res = res or ((b and 31) shl sh); sh += 5
            } while (b >= 32)
            la += if (res and 1 != 0) (res shr 1).inv() else res shr 1
            sh = 0; res = 0
            do {
                b = enc[i++].code - 63; res = res or ((b and 31) shl sh); sh += 5
            } while (b >= 32)
            lo += if (res and 1 != 0) (res shr 1).inv() else res shr 1
            r += (la / 1e5) to (lo / 1e5)
        }
        return r
    }
}
*/
