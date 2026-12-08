// Round 55: start-up and frame timings of the app as it is handed out, and the recorded start-up profile, measured on the emulator or a phone
// by Android's own Macrobenchmark. Run it with tools/speed/benchmark.sh, never by hand against clean.app: these tests target the
// benchmark builds (app id clean.app.benchmark), which the test run installs and removes without touching the real app or its data.
plugins {
    alias(libs.plugins.android.test)
}

android {
    namespace = "clean.benchmark"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        // Macrobenchmark reads the frame timings Android keeps from 9 on; the app itself still starts on 8.
        minSdk = 28
        targetSdk = 37
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    // The same two build types as the app's: "benchmark" measures, "profiling" records the start-up profile.
    buildTypes {
        create("benchmark") {
            isDebuggable = true
            signingConfig = signingConfigs.getByName("debug")
            matchingFallbacks += listOf("release")
        }
        create("profiling") {
            isDebuggable = true
            signingConfig = signingConfigs.getByName("debug")
            matchingFallbacks += listOf("release")
        }
    }

    targetProjectPath = ":app"
    // The tests run in their own process and drive the app from outside, as a person would.
    experimentalProperties["android.experimental.self-instrumenting"] = true

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

androidComponents {
    beforeVariants(selector().all()) { it.enable = it.buildType == "benchmark" || it.buildType == "profiling" }
}

dependencies {
    implementation(libs.androidx.junit)
    implementation(libs.androidx.test.runner)
    implementation(libs.androidx.uiautomator)
    implementation(libs.androidx.benchmark.macro.junit4)
}
