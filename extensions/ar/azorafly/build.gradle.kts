plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

// Extension identity. Keep extension.json in sync with these values;
// scripts/generate_index.py reads extension.json to build index.min.json.
val extName = "AzoraFly"
val extVersionCode = 3
val libVersion = "1.4"

android {
    namespace = "eu.kanade.tachiyomi.extension.ar.azorafly"
    compileSdk = 34

    defaultConfig {
        applicationId = "eu.kanade.tachiyomi.extension.ar.azorafly"
        minSdk = 21
        targetSdk = 34
        versionCode = extVersionCode
        versionName = "$libVersion.$extVersionCode"
    }

    signingConfigs {
        create("release") {
            val keystorePath = System.getenv("KEYSTORE_PATH")
            if (!keystorePath.isNullOrBlank()) {
                storeFile = file(keystorePath)
                storePassword = System.getenv("KEY_STORE_PASSWORD")
                keyAlias = System.getenv("ALIAS")
                keyPassword = System.getenv("KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            if (!System.getenv("KEYSTORE_PATH").isNullOrBlank()) {
                signingConfig = signingConfigs.getByName("release")
            }
        }
        debug {
            // Debug builds are only for local testing; published APKs must
            // always use the same release signing key from GitHub Secrets.
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }

}

// Stable, predictable APK file name: tachiyomi-ar.azorafly-v1.4.1.apk
androidComponents {
    onVariants { variant ->
        variant.outputs.forEach { output ->
            (output as com.android.build.api.variant.impl.VariantOutputImpl).outputFileName.set("tachiyomi-ar.azorafly-v$libVersion.$extVersionCode.apk")
        }
    }
}

dependencies {
    // Legacy Tachiyomi extension API stubs (1.4) for Tachiyomi 0.15.x.
    // The app itself provides the real implementations at runtime.
    compileOnly("com.github.tachiyomiorg:extensions-lib:1.4.4")
    compileOnly("com.squareup.okhttp3:okhttp:4.12.0")
    compileOnly("org.jsoup:jsoup:1.17.2")
    compileOnly("io.reactivex:rxjava:1.3.8")
}

// Parser unit tests run on the JVM (AzoraFlyParser has no Android deps).
dependencies {
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.jsoup:jsoup:1.17.2")
}
