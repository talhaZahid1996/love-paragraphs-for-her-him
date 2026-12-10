package com.bytecraft.love.paragraphs.config

/** What Splash does with the config, in priority order. */
enum class StartupGate { NONE, SOFT_UPDATE, HARD_UPDATE, MAINTENANCE }

/** Pure decision rules for the remote config (unit-tested). */
object ConfigDecision {

    /** How long Splash waits for a fresh response before it uses the cached one. */
    const val FETCH_WAIT_MS = 3_000L
    /** Safety net: past this, Splash goes on without any config (fail open). */
    const val FETCH_GIVE_UP_MS = 4_000L
    const val SOFT_UPDATE_QUIET_MS = 24L * 60 * 60 * 1000

    /** Maintenance → hard update → soft update → nothing. No config = nothing (fail open). */
    fun decide(config: AppConfig?, versionCode: Int): StartupGate = when {
        config == null -> StartupGate.NONE
        config.maintenanceEnabled -> StartupGate.MAINTENANCE
        versionCode < config.minVersionCode -> StartupGate.HARD_UPDATE
        versionCode < config.latestVersionCode -> StartupGate.SOFT_UPDATE
        else -> StartupGate.NONE
    }

    /** Splash may decide once the fresh fetch finished, or after [FETCH_WAIT_MS] with the cache read. */
    fun splashConfigReady(elapsedMs: Long, fetchDone: Boolean, cacheRead: Boolean): Boolean =
        fetchDone || (cacheRead && elapsedMs >= FETCH_WAIT_MS) || elapsedMs >= FETCH_GIVE_UP_MS

    /** The soft-update sheet's "Later" keeps it quiet for 24 h. A clock set back also makes it due. */
    fun softUpdateDue(nowMs: Long, laterAtMs: Long, quietMs: Long = SOFT_UPDATE_QUIET_MS): Boolean =
        laterAtMs <= 0L || nowMs < laterAtMs || nowMs - laterAtMs >= quietMs

    /**
     * Debug-only override (`adb shell setprop debug.lp.config maintenance|hard|soft`): forces that state
     * on top of whatever config there is (or none). Any other value leaves the config as it is.
     */
    fun applyDebugOverride(config: AppConfig?, override: String?, versionCode: Int): AppConfig? {
        val base = config ?: AppConfig()
        return when (override?.trim()?.lowercase()) {
            "maintenance" -> base.copy(
                maintenanceEnabled = true,
                maintenanceMessage = base.maintenanceMessage.ifBlank { "Debug override: maintenance." }
            )
            "hard" -> base.copy(maintenanceEnabled = false, minVersionCode = versionCode + 1,
                latestVersionCode = maxOf(base.latestVersionCode, versionCode + 1))
            "soft" -> base.copy(maintenanceEnabled = false, minVersionCode = 0, latestVersionCode = versionCode + 1)
            else -> config
        }
    }
}
