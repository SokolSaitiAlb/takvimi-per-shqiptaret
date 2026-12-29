plugins {
  alias(libs.plugins.android.application)
  alias(libs.plugins.kotlin.compose)
  alias(libs.plugins.kotlin.serialization)
  alias(libs.plugins.google.devtools.ksp)
  alias(libs.plugins.roborazzi)
  alias(libs.plugins.secrets)
}

android {
  namespace = "com.example"
  compileSdk { version = release(36) { minorApiLevel = 1 } }

  defaultConfig {
    applicationId = "com.aistudio.takvimi.kwtp"
    minSdk = 26
    targetSdk = 36
    versionCode = 1
    versionName = "1.0"

    testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
  }

  // Keep the development install identity stable while giving Google Play its
  // existing production package. The namespace remains com.example.
  flavorDimensions += "distribution"
  productFlavors {
    create("dev") {
      dimension = "distribution"
      applicationId = "com.aistudio.takvimi.kwtp"
    }
    create("play") {
      dimension = "distribution"
      applicationId = "com.albkestrel.takvimi_per_shqiptaret"
    }
  }

  signingConfigs {
    create("release") {
      // Signing credentials are optional for local/CI unsigned release builds.
      // When KEYSTORE_PATH is provided, signing is explicitly requested and the
      // build must fail closed if any credential is missing or invalid.
      val envKeystore = System.getenv("KEYSTORE_PATH")?.takeIf { it.isNotBlank() }
      val envStorePassword = System.getenv("STORE_PASSWORD")?.takeIf { it.isNotBlank() }
      val envKeyAlias = System.getenv("KEY_ALIAS")?.takeIf { it.isNotBlank() }
      val envKeyPassword = System.getenv("KEY_PASSWORD")?.takeIf { it.isNotBlank() }

      val signingRequested = envKeystore != null

      val uploadKeyFile = if (envKeystore != null) file(envKeystore) else file("${rootDir}/my-upload-key.jks")

      if (signingRequested) {
        require(uploadKeyFile.exists()) { "Release keystore not found: $uploadKeyFile" }
        require(envStorePassword != null) { "STORE_PASSWORD is required when KEYSTORE_PATH is set" }
        require(envKeyPassword != null) { "KEY_PASSWORD is required when KEYSTORE_PATH is set" }
        storeFile = uploadKeyFile
        storePassword = envStorePassword
        keyAlias = envKeyAlias ?: "upload"
        keyPassword = envKeyPassword
      } else if (uploadKeyFile.exists()) {
        // Local unsigned-friendly build: use a present keystore only if complete creds exist.
        if (envStorePassword != null && envKeyPassword != null) {
          storeFile = uploadKeyFile
          storePassword = envStorePassword
          keyAlias = envKeyAlias ?: "upload"
          keyPassword = envKeyPassword
        }
      }
      // Production release MUST fail closed: never fall back to debug.keystore or androiddebugkey.
    }
  }

  buildTypes {
    release {
      isCrunchPngs = false
      isMinifyEnabled = true
      isShrinkResources = true
      proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
      signingConfig = signingConfigs.getByName("release").takeIf { it.storeFile != null }
    }
    create("beta") {
      initWith(getByName("release"))
      matchingFallbacks += listOf("release")
      applicationIdSuffix = ".beta"
    }
    create("internal") {
      initWith(getByName("debug"))
      matchingFallbacks += listOf("debug")
      applicationIdSuffix = ".internal"
      versionNameSuffix = "-internal"
    }
    debug {
    }
  }

  lint {
    abortOnError = false
    checkReleaseBuilds = false
    disable += listOf("NonObservableLocale", "StateFlowValueCalledInComposition")
  }

  ndkVersion = "28.0.12433566"

  packaging {
    jniLibs {
      useLegacyPackaging = false
    }
  }

  compileOptions {
    sourceCompatibility = JavaVersion.VERSION_11
    targetCompatibility = JavaVersion.VERSION_11
  }
  buildFeatures {
    compose = true
    buildConfig = true
  }
  testOptions { unitTests { isIncludeAndroidResources = true } }
}

// Configure the Secrets Gradle Plugin to use .env and .env.example files
// to match the convention used in Web projects.
secrets {
  propertiesFileName = ".env"
  defaultPropertiesFileName = ".env.example"
}

// Some unused dependencies are commented out below instead of being removed.
// This makes it easy to add them back in the future if needed.
dependencies {
  implementation(libs.adhan.java)
  implementation(libs.media3.exoplayer)
  implementation(libs.media3.session)
  implementation(libs.media3.common)
  implementation(libs.maplibre.android.sdk)
  // implementation(libs.maptiler.sdk.kotlin)
  
  implementation(platform(libs.androidx.compose.bom))
  implementation(libs.accompanist.permissions)
  implementation(libs.androidx.activity.compose)
  // implementation(libs.androidx.camera.camera2)
  // implementation(libs.androidx.camera.core)
  // implementation(libs.androidx.camera.lifecycle)
  // implementation(libs.androidx.camera.view)
  implementation(libs.androidx.compose.material.icons.core)
  implementation(libs.androidx.compose.material.icons.extended)
  implementation(libs.androidx.compose.material3)
  implementation(libs.androidx.compose.ui)
  implementation(libs.androidx.compose.ui.graphics)
  implementation(libs.androidx.compose.ui.tooling.preview)
  implementation(libs.androidx.core.ktx)
  implementation(libs.androidx.datastore.preferences)
  implementation(libs.androidx.graphics.path)
  implementation(libs.androidx.lifecycle.runtime.compose)
  implementation(libs.androidx.lifecycle.runtime.ktx)
  implementation(libs.androidx.lifecycle.viewmodel.compose)
  implementation(libs.androidx.navigation.compose)
  implementation(libs.androidx.room.ktx)
  implementation(libs.androidx.room.runtime)
  implementation(libs.androidx.work.runtime.ktx)
  implementation(libs.coil.compose)
  implementation(libs.converter.moshi)
  implementation(libs.kotlinx.serialization.json)
  // Firebase dependencies removed for the permanently free, local-first build.
  implementation(libs.kotlinx.coroutines.android)
  implementation(libs.kotlinx.coroutines.core)
  implementation(libs.logging.interceptor)
  implementation(libs.moshi.kotlin)
  implementation(libs.okhttp)
  implementation(libs.play.services.location)
  implementation(libs.retrofit)
  testImplementation(libs.androidx.compose.ui.test.junit4)
  testImplementation(libs.androidx.core)
  testImplementation(libs.androidx.junit)
  testImplementation(libs.junit)
  testImplementation(libs.kotlinx.coroutines.test)
  testImplementation(libs.robolectric)
  testImplementation("androidx.room:room-testing:2.8.4")
  testImplementation(libs.roborazzi)
  testImplementation(libs.roborazzi.compose)
  testImplementation(libs.roborazzi.junit.rule)
  androidTestImplementation(platform(libs.androidx.compose.bom))
  androidTestImplementation(libs.androidx.compose.ui.test.junit4)
  androidTestImplementation(libs.androidx.espresso.core)
  androidTestImplementation(libs.androidx.junit)
  androidTestImplementation(libs.androidx.runner)
  debugImplementation(libs.androidx.compose.ui.test.manifest)
  debugImplementation(libs.androidx.compose.ui.tooling)
  "ksp"(libs.androidx.room.compiler)
  "ksp"(libs.moshi.kotlin.codegen)
}

ksp {
  arg("room.schemaLocation", "$projectDir/schemas")
}
