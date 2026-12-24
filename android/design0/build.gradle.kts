plugins {
  alias(libs.plugins.android.library)
  alias(libs.plugins.kotlin.compose)
}

android {
  namespace = "design0.platform"
  compileSdk { version = release(37) { minorApiLevel = 1 } }
  defaultConfig { minSdk = 24 }
  buildFeatures { compose = true }
  sourceSets["main"].apply {
    kotlin.srcDir("vendor/android/kotlin")
    res.srcDir("vendor/android/res")
  }
}

dependencies {
  implementation(platform(libs.androidx.compose.bom))
  implementation(libs.androidx.compose.material3)
  implementation(libs.androidx.datastore.preferences)
  implementation(libs.androidx.activity.compose)
}
