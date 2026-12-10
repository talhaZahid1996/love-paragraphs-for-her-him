package com.bytecraft.love.paragraphs.config

import org.json.JSONException
import org.json.JSONObject

/**
 * The app's remote config (`GET {CONFIG_BASE_URL}apps/{slug}/config`). Every field has a fail-open
 * default: a missing field never blocks the user.
 */
data class AppConfig(
    val maintenanceEnabled: Boolean = false,
    val maintenanceMessage: String = "",
    val minVersionCode: Int = 0,
    val latestVersionCode: Int = 0,
    val updateMessage: String = "",
    val storeUrl: String = ""
)

object AppConfigParser {
    /** Null when the body is missing or is not a JSON object (the caller then uses the cache). */
    fun parse(json: String?): AppConfig? {
        if (json.isNullOrBlank()) return null
        return try {
            val root = JSONObject(json)
            val maintenance = root.optJSONObject("maintenance")
            val update = root.optJSONObject("update")
            AppConfig(
                maintenanceEnabled = maintenance?.optBoolean("enabled", false) ?: false,
                maintenanceMessage = maintenance?.optString("message", "").orEmpty(),
                minVersionCode = update?.optInt("min_version_code", 0) ?: 0,
                latestVersionCode = update?.optInt("latest_version_code", 0) ?: 0,
                updateMessage = update?.optString("message", "").orEmpty(),
                storeUrl = root.optString("store_url", "")
            )
        } catch (_: JSONException) {
            null
        }
    }
}
