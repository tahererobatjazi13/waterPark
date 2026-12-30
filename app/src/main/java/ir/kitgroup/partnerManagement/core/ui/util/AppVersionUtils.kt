package ir.kitgroup.partnerManagement.core.ui.util

import android.content.Context

object AppVersionUtils {
    fun installedVersionName(context: Context): String {
        return try {
            val pInfo = context.packageManager.getPackageInfo(context.packageName, 0)
            pInfo.versionName.orEmpty()
        } catch (e: Exception) {
            "1.0.0"
        }
    }

    fun isNewerVersion(serverVersion: String, installedVersion: String): Boolean {
        try {
            val serverParts = serverVersion.split(".").map { it.toIntOrNull() ?: 0 }
            val installedParts = installedVersion.split(".").map { it.toIntOrNull() ?: 0 }

            val maxLen = maxOf(serverParts.size, installedParts.size)
            for (i in 0 until maxLen) {
                val sPart = serverParts.getOrNull(i) ?: 0
                val iPart = installedParts.getOrNull(i) ?: 0
                if (sPart > iPart) return true
                if (sPart < iPart) return false
            }
        } catch (e: Exception) {
            return false
        }
        return false
    }
}
