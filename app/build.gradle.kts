import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
}

// Firebase (Analytics, FCM, Crashlytics) needs app/google-services.json (git-ignored, never committed).
// Without it the build still works and Firebase stays off (BuildConfig.FIREBASE_CONFIGURED = false).
val firebaseConfigured = file("google-services.json").exists()
if (firebaseConfigured) {
    apply(plugin = "com.google.gms.google-services")
    apply(plugin = "com.google.firebase.crashlytics")
}

// Release signing: the upload key lives outside the repo; its path and passwords are read from the
// git-ignored local.properties (RELEASE_KEYSTORE, RELEASE_KEY_ALIAS, RELEASE_STORE_PASSWORD,
// RELEASE_KEY_PASSWORD). Without all four (and the keystore file) the release build is unsigned.
val localProps = Properties().apply {
    val f = rootProject.file("local.properties")
    if (f.exists()) f.inputStream().use { load(it) }
}
val releaseSigning: Map<String, String>? = listOf(
    "RELEASE_KEYSTORE", "RELEASE_KEY_ALIAS", "RELEASE_STORE_PASSWORD", "RELEASE_KEY_PASSWORD"
).associateWith { localProps.getProperty(it).orEmpty().trim() }
    .takeIf { m -> m.values.all { it.isNotEmpty() } && file(m.getValue("RELEASE_KEYSTORE")).exists() }

fun prop(key: String): String? = providers.gradleProperty(key).orNull

// ------------------------------------------------------------------------------------------------
// AdMob IDs: the ONE place they are defined. Debug = Google's public sample IDs (test ads only).
// Release = this app's real AdMob IDs (public values); a gradle property ADMOB_*_RELEASE overrides one.
// ------------------------------------------------------------------------------------------------
object SampleAdIds {
    const val APP_ID = "ca-app-pub-3940256099942544~3347511713"
    const val NATIVE = "ca-app-pub-3940256099942544/2247696110"
    const val INTERSTITIAL = "ca-app-pub-3940256099942544/1033173712"
    const val APP_OPEN = "ca-app-pub-3940256099942544/9257395921"
}

object ReleaseAdIds {
    const val APP_ID = "ca-app-pub-8717624487420640~6788067216"
    const val APP_OPEN = "ca-app-pub-8717624487420640/5474985546"
    const val INTERSTITIAL = "ca-app-pub-8717624487420640/5339254179"
    /** One unit for every native slot. */
    const val NATIVE = "ca-app-pub-8717624487420640/5577772373"
}

// Privacy policy page (owner: make sure it is live before release). Override with gradle property PRIVACY_POLICY_URL.
val privacyPolicyUrl = prop("PRIVACY_POLICY_URL") ?: "https://loveparagraphs.bytecraft.pk/#privacy"

// Remote config (maintenance / updates): the ONE place the base URL is set. Override with CONFIG_BASE_URL.
val configBaseUrl = prop("CONFIG_BASE_URL") ?: "https://content.bytecraft.pk/api/v1/"

android {
    // Kotlin/Java namespace. It differs from the applicationId on purpose: `for` is a Java/Kotlin
    // keyword, so it cannot be a source package segment.
    namespace = "com.bytecraft.love.paragraphs"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.bytecraft.love.paragraphs.for.her.him.texts"
        minSdk = 26
        targetSdk = 37
        versionCode = 2
        versionName = "1.0.1"
        buildConfigField("String", "PRIVACY_POLICY_URL", "\"$privacyPolicyUrl\"")
        buildConfigField("String", "CONFIG_BASE_URL", "\"$configBaseUrl\"")
        buildConfigField("String", "CONFIG_APP_SLUG", "\"love-paragraphs\"")
        buildConfigField("boolean", "FIREBASE_CONFIGURED", firebaseConfigured.toString())
    }

    signingConfigs {
        if (releaseSigning != null) {
            create("release") {
                storeFile = file(releaseSigning.getValue("RELEASE_KEYSTORE"))
                keyAlias = releaseSigning.getValue("RELEASE_KEY_ALIAS")
                storePassword = releaseSigning.getValue("RELEASE_STORE_PASSWORD")
                keyPassword = releaseSigning.getValue("RELEASE_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        debug {
            // Debug builds never report to Firebase Analytics or Crashlytics.
            manifestPlaceholders["FIREBASE_COLLECTION"] = "false"
            manifestPlaceholders["ADMOB_APP_ID"] = SampleAdIds.APP_ID
            buildConfigField("String", "ADMOB_APP_ID", "\"${SampleAdIds.APP_ID}\"")
            buildConfigField("String", "AD_UNIT_TOPIC_LIST_NATIVE", "\"${SampleAdIds.NATIVE}\"")
            buildConfigField("String", "AD_UNIT_AUDIENCE_SWITCH_INTERSTITIAL", "\"${SampleAdIds.INTERSTITIAL}\"")
            buildConfigField("String", "AD_UNIT_SPLASH_APP_OPEN", "\"${SampleAdIds.APP_OPEN}\"")
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfigs.findByName("release")?.let { signingConfig = it }
            manifestPlaceholders["FIREBASE_COLLECTION"] = "true"
            val releaseAppId = prop("ADMOB_APP_ID_RELEASE") ?: ReleaseAdIds.APP_ID
            manifestPlaceholders["ADMOB_APP_ID"] = releaseAppId
            buildConfigField("String", "ADMOB_APP_ID", "\"$releaseAppId\"")
            buildConfigField(
                "String", "AD_UNIT_TOPIC_LIST_NATIVE",
                "\"${prop("ADMOB_TOPIC_LIST_NATIVE_RELEASE") ?: ReleaseAdIds.NATIVE}\""
            )
            buildConfigField(
                "String", "AD_UNIT_AUDIENCE_SWITCH_INTERSTITIAL",
                "\"${prop("ADMOB_AUDIENCE_SWITCH_INTERSTITIAL_RELEASE") ?: ReleaseAdIds.INTERSTITIAL}\""
            )
            buildConfigField(
                "String", "AD_UNIT_SPLASH_APP_OPEN",
                "\"${prop("ADMOB_SPLASH_APP_OPEN_RELEASE") ?: ReleaseAdIds.APP_OPEN}\""
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlin {
        compilerOptions {
            jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
        }
    }

    buildFeatures {
        buildConfig = true
        viewBinding = true
    }
}

dependencies {
    implementation(project(":monetization"))
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.activity)
    implementation(libs.material)
    implementation(libs.androidx.dynamicanimation)
    implementation(libs.androidx.graphics.shapes)
    implementation(libs.androidx.constraintlayout)
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.analytics)
    implementation(libs.firebase.messaging)
    implementation(libs.firebase.crashlytics)
    implementation(libs.play.review)

    testImplementation(libs.junit)
    testImplementation(libs.org.json)
}
