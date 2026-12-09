plugins {
    // No Kotlin plugin: AGP 9's built-in Kotlin compiles the benchmark
    // sources (applying org.jetbrains.kotlin.android conflicts with it).
    alias(libs.plugins.android.test)
    // Also applied here: the plugin publishes the baselineProfile usage
    // variant that :app resolves when merging/generating the profile.
    alias(libs.plugins.baselineprofile)
}

android {
    namespace = "id.andreasmbngaol.agallery.benchmark"
    compileSdk {
        version = release(37) {
            minorApiLevel = 2
        }
    }

    defaultConfig {
        minSdk = 29
        targetSdk = 37
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    targetProjectPath = ":app"

    buildTypes {
        create("benchmark") {
            isDebuggable = false
            // ponytail: minify stays off (the journey drives the app via
            // uiautomator/intents and references no app classes); R8 on this
            // module only surfaces missing-class noise from macrobenchmark
            // transitives. Re-enable with dontwarn rules if that changes.
            signingConfig = signingConfigs.getByName("debug")
            // Resolve the target app's release variant (and the plugin's
            // benchmarkRelease variant) instead of a nonexistent
            // "benchmark" build type in :app.
            matchingFallbacks += "release"
        }
        // The baselineprofile plugin resolves the benchmark project with
        // BuildTypeAttr=release when generating the app's release profile.
        create("release") {
            isDebuggable = false
            signingConfig = signingConfigs.getByName("debug")
            matchingFallbacks += "benchmark"
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

// The obfuscation check assumes the benchmark references app classes; this
// journey does not, and the app's release build is obfuscated.
tasks.matching { it.name.startsWith("checkTestedAppObfuscation") }.configureEach {
    enabled = false
}

dependencies {
    implementation(libs.androidx.benchmark.macro.junit4)
    implementation(libs.androidx.junit)
    implementation(libs.androidx.test.uiautomator)
    // Referenced by macrobenchmark internals (ProfileInstallBroadcast,
    // LifecycleRegistry); without them R8 reports missing classes.
    implementation(libs.androidx.profileinstaller)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation("com.google.errorprone:error_prone_annotations:2.36.0")
}
