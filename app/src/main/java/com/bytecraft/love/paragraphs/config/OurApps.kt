package com.bytecraft.love.paragraphs.config

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/** One entry of "More apps from us": another Bytecraft app on Google Play. */
data class OurApp(
    val packageName: String,
    val name: String,
    val description: String,
    /** `https` icon URL, or null (the screen then shows a placeholder). */
    val iconUrl: String?
) {
    /** For the small Home tiles: the name up to its first ":" or "," ("Romantic Love Messages, Quotes" -> "Romantic Love Messages"). */
    val shortName: String
        get() = name.split(':', ',').first().trim().ifEmpty { name }
}

/**
 * Parses the "our apps" list: `[{"package": "...", "name": "...", "description": "...", "iconUrl": "..."}]`, the
 * same shape for every app (the server sends one shared list; each app hides itself with [withoutSelf]).
 *
 * An entry with `"active": false` is hidden (missing = active).
 *
 * Never throws. Blank, malformed or not-an-array input gives an empty list. A bad entry is skipped and the rest
 * survive: not an object; `package` or `name` missing/blank; a `package` that is not a valid application id (it is
 * put into a URL); a duplicate `package` (first wins). `description` is optional; `iconUrl` is kept only when it is
 * `https`. At most [MAX_APPS] entries.
 */
object OurAppsParser {

    const val MAX_APPS = 30

    private val PACKAGE_REGEX = Regex("^[A-Za-z][A-Za-z0-9_]*(\\.[A-Za-z][A-Za-z0-9_]*)+$")

    fun parse(json: String?): List<OurApp> {
        if (json.isNullOrBlank()) return emptyList()
        val array = runCatching { JSONArray(json.trim()) }.getOrNull() ?: return emptyList()
        return parse(array)
    }

    fun parse(array: JSONArray): List<OurApp> {
        val seen = HashSet<String>()
        val apps = ArrayList<OurApp>()
        for (i in 0 until array.length()) {
            if (apps.size >= MAX_APPS) break
            val app = runCatching { entry(array.opt(i)) }.getOrNull() ?: continue
            if (seen.add(app.packageName)) apps += app
        }
        return apps
    }

    /** Every app except [ownPackage] (so one shared list works in all of our apps). */
    fun withoutSelf(apps: List<OurApp>, ownPackage: String): List<OurApp> =
        apps.filter { it.packageName != ownPackage }

    private fun entry(value: Any?): OurApp? {
        val obj = value as? JSONObject ?: return null
        // "active": false hides an entry (e.g. an app whose Play page is not live yet); missing = shown.
        if (obj.opt("active") == false) return null
        val packageName = obj.text("package") ?: return null
        val name = obj.text("name") ?: return null
        if (!PACKAGE_REGEX.matches(packageName)) return null
        val iconUrl = obj.text("iconUrl")?.takeIf { it.startsWith("https://", ignoreCase = true) && it.length > 8 }
        return OurApp(packageName, name, obj.text("description").orEmpty(), iconUrl)
    }

    /** A trimmed non-blank string member; anything else (missing, null, number, object) is null. */
    private fun JSONObject.text(key: String): String? {
        val member = opt(key) as? String ?: return null
        return member.trim().takeIf { it.isNotEmpty() }
    }
}

/** Play links for a tapped app. The package is a validated application id, so it needs no URL encoding. */
object OurAppsLinks {
    const val REFERRER = "utm_source%3Dlove_paragraphs%26utm_medium%3Dour_apps"

    fun marketUrl(packageName: String) = "market://details?id=$packageName&referrer=$REFERRER"

    fun webUrl(packageName: String) = "https://play.google.com/store/apps/details?id=$packageName&referrer=$REFERRER"
}

/**
 * Where the list comes from: the `our_apps` field of the last good remote config (content.bytecraft.pk), else the
 * bundled assets/our_apps.json. An empty or unusable remote list also falls back to the bundled one, so the screen
 * is never empty. The app itself is always removed.
 */
object OurAppsSource {

    const val ASSET = "our_apps.json"

    fun choose(remote: List<OurApp>?, bundled: List<OurApp>, ownPackage: String): List<OurApp> {
        val list = remote?.takeIf { it.isNotEmpty() } ?: bundled
        return OurAppsParser.withoutSelf(list, ownPackage)
    }

    /** Reads prefs and an asset: call off the main thread. */
    fun load(context: Context): List<OurApp> {
        val remote = ConfigFetch.cached(context)?.ourApps
        val bundled = runCatching {
            context.assets.open(ASSET).bufferedReader().use { OurAppsParser.parse(it.readText()) }
        }.getOrDefault(emptyList())
        return choose(remote, bundled, context.packageName)
    }
}
