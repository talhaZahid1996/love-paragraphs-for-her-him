package com.bytecraft.love.paragraphs.analytics

import android.content.Context
import com.bytecraft.love.paragraphs.BuildConfig
import com.google.firebase.FirebaseApp
import com.google.firebase.analytics.FirebaseAnalytics
import java.util.EnumMap

/**
 * Google consent mode v2 for Firebase Analytics follows UMP's answer (same approach as
 * RomanticMessage v16.1 T8). Until UMP has answered once, the manifest defaults apply. After each UMP
 * answer this reads the IAB TCF values UMP stores and sets all four consent types. Does nothing
 * without google-services.json. Debug builds never collect (manifest switch), whatever is set here.
 */
object FirebaseConsentMode {

    private const val GDPR_APPLIES_KEY = "IABTCF_gdprApplies"
    private const val PURPOSE_CONSENTS_KEY = "IABTCF_PurposeConsents"

    private var lastApplied: ConsentSignals? = null

    /** Main thread, after a UMP info update, consent form or privacy options form. */
    fun apply(context: Context) {
        if (!BuildConfig.FIREBASE_CONFIGURED) return
        runCatching {
            val app = context.applicationContext
            if (FirebaseApp.getApps(app).isEmpty()) return
            // UMP writes the TCF values into the app's default SharedPreferences.
            val prefs = app.getSharedPreferences(app.packageName + "_preferences", Context.MODE_PRIVATE)
            val signals = ConsentModeMapping.fromTcf(
                ConsentModeMapping.readGdprApplies(prefs.all[GDPR_APPLIES_KEY]),
                prefs.getString(PURPOSE_CONSENTS_KEY, null)
            ) ?: return
            if (signals == lastApplied) return
            FirebaseAnalytics.getInstance(app).setConsent(signals.toFirebase())
            lastApplied = signals
        }
    }

    private fun ConsentSignals.toFirebase() =
        EnumMap<FirebaseAnalytics.ConsentType, FirebaseAnalytics.ConsentStatus>(FirebaseAnalytics.ConsentType::class.java).apply {
            put(FirebaseAnalytics.ConsentType.ANALYTICS_STORAGE, analyticsStorage.status())
            put(FirebaseAnalytics.ConsentType.AD_STORAGE, adStorage.status())
            put(FirebaseAnalytics.ConsentType.AD_USER_DATA, adUserData.status())
            put(FirebaseAnalytics.ConsentType.AD_PERSONALIZATION, adPersonalization.status())
        }

    private fun Boolean.status() =
        if (this) FirebaseAnalytics.ConsentStatus.GRANTED else FirebaseAnalytics.ConsentStatus.DENIED
}

/** The four consent mode v2 types; true = granted. */
data class ConsentSignals(
    val analyticsStorage: Boolean,
    val adStorage: Boolean,
    val adUserData: Boolean,
    val adPersonalization: Boolean
)

/**
 * UMP's stored TCF answer → consent mode (Google's published mapping: Purpose 1 → ad_storage and
 * ad_user_data, Purposes 3 + 4 → ad_personalization, Purpose 7 → ad_user_data; analytics_storage
 * follows Purpose 1).
 */
object ConsentModeMapping {
    private val ALL_GRANTED = ConsentSignals(true, true, true, true)

    /** Null = no UMP answer yet: the current consent mode stays. */
    fun fromTcf(gdprApplies: Int?, purposeConsents: String?): ConsentSignals? = when (gdprApplies) {
        0 -> ALL_GRANTED
        1 -> {
            fun purpose(n: Int) = purposeConsents?.getOrNull(n - 1) == '1'
            ConsentSignals(
                analyticsStorage = purpose(1),
                adStorage = purpose(1),
                adUserData = purpose(1) && purpose(7),
                adPersonalization = purpose(3) && purpose(4)
            )
        }
        else -> null
    }

    fun readGdprApplies(stored: Any?): Int? = when (stored) {
        is Int -> stored
        is String -> stored.toIntOrNull()
        else -> null
    }
}
