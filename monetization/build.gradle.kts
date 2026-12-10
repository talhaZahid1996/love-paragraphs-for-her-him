plugins {
    alias(libs.plugins.android.library)
}

// Trimmed copy of RomanticMessage's :monetization idea: one SDK init owner, one consent owner,
// one class per format. No Remote Config, no analytics, no mediation (MVP).
android {
    namespace = "com.bytecraft.monetization"
    compileSdk = 37

    defaultConfig {
        minSdk = 26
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
}

dependencies {
    api(libs.ads.mobile.sdk)
    implementation(libs.user.messaging.platform)
    testImplementation(libs.junit)
}
