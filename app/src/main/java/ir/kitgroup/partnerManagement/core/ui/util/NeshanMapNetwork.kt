package ir.kitgroup.partnerManagement.core.ui.util

import android.content.Context
import android.util.Log
import okhttp3.OkHttpClient
import org.maplibre.android.MapLibre
import org.maplibre.android.module.http.HttpRequestUtil

object NeshanMapNetwork {

    private const val TAG = "NeshanMapHttp"

    @Volatile
    private var configuredKey: String? = null

    @Synchronized
    fun configure(
        context: Context,
        apiKey: String
    ) {
        val key = apiKey.trim()

        if (key.isBlank()) {
            Log.e(TAG, "Map key is empty")
            return
        }

        if (configuredKey == key) return

        // ابتدا MapLibre را مقداردهی اولیه می‌کنیم
        MapLibre.getInstance(context.applicationContext)

        val client = OkHttpClient.Builder()
            .addInterceptor { chain ->

                val originalRequest = chain.request()
                val originalUrl = originalRequest.url

                val host = originalUrl.host

                val isNeshanHost =
                    host == "neshan.org" ||
                    host.endsWith(".neshan.org")

                val finalRequest = if (isNeshanHost) {

                    val newUrl = originalUrl.newBuilder()
                        .removeAllQueryParameters("key")
                        .addQueryParameter("key", key)
                        .build()

                    originalRequest.newBuilder()
                        .url(newUrl)
                        .build()

                } else {
                    originalRequest
                }

                val response = chain.proceed(finalRequest)

                // بدون نمایش کلید، نتیجه درخواست را ثبت می‌کنیم
                Log.i(
                    TAG,
                    "HTTP ${response.code} | " +
                        "${finalRequest.url.host}" +
                        "${finalRequest.url.encodedPath}"
                )

                response
            }
            .build()

        // تنظیم HTTP Client اختصاصی MapLibre
        HttpRequestUtil.setOkHttpClient(client)

        configuredKey = key

        Log.i(TAG, "MapLibre HTTP client configured successfully")
    }
}