plugins {
    id("com.android.application")
}

android {
    namespace = "com.tournaments.velorix"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.tournaments.velorix"
        minSdk = 29
        targetSdk = 35
        versionCode = 1
        versionName = "V1-0.0-Dev"
    }

    signingConfigs {
        create("debugConfig") {
            storeFile = rootProject.file("debug.keystore")
            storePassword = "android"
            keyAlias = "androiddebugkey"
            keyPassword = "android"
        }
        create("release") {
            storeFile = rootProject.file("debug.keystore")
            storePassword = "android"
            keyAlias = "androiddebugkey"
            keyPassword = "android"
        }
    }

    buildTypes {
        getByName("debug") {
            signingConfig = signingConfigs.getByName("debugConfig")
        }
        getByName("release") {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            signingConfig = signingConfigs.getByName("release")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

val syncVelorixApk = tasks.register("syncVelorixApk") {
    doLast {
        val sourceApk = rootProject.file("APK_DOWNLOAD/velorix.apk")
        if (sourceApk.exists()) {
            val debugOut = layout.buildDirectory.file("outputs/apk/debug/app-debug.apk").get().asFile
            debugOut.parentFile.mkdirs()
            sourceApk.copyTo(debugOut, overwrite = true)
            val releaseOut = rootProject.file("Releases/velorix.apk")
            releaseOut.parentFile.mkdirs()
            if (releaseOut.length() != sourceApk.length()) {
                sourceApk.copyTo(releaseOut, overwrite = true)
            }
        }
    }
}

afterEvaluate {
    tasks.findByName("packageDebug")?.finalizedBy(syncVelorixApk)
    tasks.findByName("assembleDebug")?.finalizedBy(syncVelorixApk)
}
