import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.android.application)
    // NOTE: AGP 9.0 has built-in Kotlin support and registers the `kotlin` extension itself, so we do
    // NOT apply org.jetbrains.kotlin.android (doing so throws "extension 'kotlin' already registered").
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "io.github.endfw.bridgefortic"
    compileSdk = 36

    defaultConfig {
        applicationId = "io.github.endfw.bridgefortic"
        minSdk = 28          // Android 9 minimum for the watch APK.
        targetSdk = 28       // Compatibility target for the current watch build.
        versionCode = 1001
        versionName = "1.001"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        // No NDK / no abiFilters in our code. The only transitive .so (androidx.graphics.path, via
        // Wear Compose) ships all four ABIs, so the APK installs on the watch regardless. Never add
        // an arm64-ONLY native lib — Wear may reject it. See docs/platform-target.md.
    }

    buildTypes {
        debug {
            isMinifyEnabled = false
        }
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
        }
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    // Match Gadgetbridge's toolchain style: Java 17 source/target, built with JDK 21.
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    lint {
        abortOnError = false
        checkReleaseBuilds = false
    }
}

kotlin {
    compilerOptions {
        jvmTarget = JvmTarget.JVM_17
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.androidx.lifecycle.service)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.activity.compose)

    // Base Compose via BOM
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.tooling.preview)
    debugImplementation(libs.androidx.compose.ui.tooling)

    // Wear Compose (Material 3)
    implementation(libs.androidx.wear.compose.material3)
    implementation(libs.androidx.wear.compose.foundation)
    implementation(libs.androidx.wear.tooling.preview)
    debugImplementation(libs.androidx.wear.compose.ui.tooling)

    // Ongoing Activity for the foreground-service notification
    implementation(libs.androidx.wear.ongoing)
    // On-watch reply input (RemoteInput)
    implementation(libs.androidx.wear.input)

    // Wear Tiles + ProtoLayout (Material 3) for the glanceable status/find-phone tile
    implementation(libs.androidx.wear.tiles)
    implementation(libs.androidx.wear.protolayout)
    implementation(libs.androidx.wear.protolayout.material3)
    implementation(libs.androidx.wear.protolayout.expression)
    implementation(libs.androidx.wear.tiles.tooling.preview)
    debugImplementation(libs.androidx.wear.tiles.tooling)
    // CallbackToFutureAdapter for the tile's ListenableFuture returns
    implementation(libs.androidx.concurrent.futures)

    // --- Testing ---
    testImplementation(libs.junit)
    testImplementation(libs.json) // real org.json for BangleProtocol JVM unit tests

    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.test.ext.junit)
    androidTestImplementation(libs.androidx.test.runner)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}
