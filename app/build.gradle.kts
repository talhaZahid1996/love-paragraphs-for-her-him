plugins {
    alias(libs.plugins.android.application)
}

// Firebase is optional until the owner adds app/google-services.json (never committed).
if (file("google-services.json").exists()) {
    apply(plugin = "com.google.gms.google-services")
}

fun prop(key: String): String? = providers.gradleProperty(key).orNull

// ------------------------------------------------------------------------------------------------
// AdMob IDs: the ONE place they are defined. Debug = Google's public sample IDs (test ads).
// Release = gradle properties ADMOB_*_RELEASE (see gradle.properties); until the owner sets them,
// release falls back to the samples too. OWNER PLACEHOLDER: real IDs come later.
// ------------------------------------------------------------------------------------------------
object SampleAdIds {
    const val APP_ID = "ca-app-pub-3940256099942544~3347511713"
    const val NATIVE = "ca-app-pub-3940256099942544/2247696110"
    const val BANNER_ADAPTIVE = "ca-app-pub-3940256099942544/9214589741"
    const val INTERSTITIAL = "ca-app-pub-3940256099942544/1033173712"
}

// Privacy policy page (owner: make sure it is live before release). Override with gradle property PRIVACY_POLICY_URL.
val privacyPolicyUrl = prop("PRIVACY_POLICY_URL") ?: "https://loveparagraphs.bytecraft.pk/#privacy"

android {
    // Kotlin/Java namespace. It differs from the applicationId on purpose: `for` is a Java/Kotlin
    // keyword, so it cannot be a source package segment.
    namespace = "com.bytecraft.love.paragraphs"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.bytecraft.love.paragraphs.for.her.him.texts"
        minSdk = 26
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"
        buildConfigField("String", "PRIVACY_POLICY_URL", "\"$privacyPolicyUrl\"")
    }

    // OWNER PLACEHOLDER: release signing. Add a keystore outside the repo and a signingConfig here
    // (or sign the bundle in Android Studio). Keystores are git-ignored.

    buildTypes {
        debug {
            manifestPlaceholders["ADMOB_APP_ID"] = SampleAdIds.APP_ID
            buildConfigField("String", "ADMOB_APP_ID", "\"${SampleAdIds.APP_ID}\"")
            buildConfigField("String", "AD_UNIT_TOPIC_LIST_NATIVE", "\"${SampleAdIds.NATIVE}\"")
            buildConfigField("String", "AD_UNIT_READER_BANNER", "\"${SampleAdIds.BANNER_ADAPTIVE}\"")
            buildConfigField("String", "AD_UNIT_READER_EXIT_INTERSTITIAL", "\"${SampleAdIds.INTERSTITIAL}\"")
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            val releaseAppId = prop("ADMOB_APP_ID_RELEASE") ?: SampleAdIds.APP_ID
            manifestPlaceholders["ADMOB_APP_ID"] = releaseAppId
            buildConfigField("String", "ADMOB_APP_ID", "\"$releaseAppId\"")
            buildConfigField(
                "String", "AD_UNIT_TOPIC_LIST_NATIVE",
                "\"${prop("ADMOB_TOPIC_LIST_NATIVE_RELEASE") ?: SampleAdIds.NATIVE}\""
            )
            buildConfigField(
                "String", "AD_UNIT_READER_BANNER",
                "\"${prop("ADMOB_READER_BANNER_RELEASE") ?: SampleAdIds.BANNER_ADAPTIVE}\""
            )
            buildConfigField(
                "String", "AD_UNIT_READER_EXIT_INTERSTITIAL",
                "\"${prop("ADMOB_READER_EXIT_INTERSTITIAL_RELEASE") ?: SampleAdIds.INTERSTITIAL}\""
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

    testImplementation(libs.junit)
    testImplementation(libs.org.json)
}
