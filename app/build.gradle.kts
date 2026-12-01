plugins { id("com.android.application"); id("org.jetbrains.kotlin.android"); id("org.jetbrains.kotlin.plugin.compose") }
android { namespace = "ir.raha.hotspot"; compileSdk = 36
 defaultConfig { applicationId = "ir.raha.hotspot"; minSdk = 29; targetSdk = 36; versionCode = 111; versionName = "1.0.0-rc.12" }
 signingConfigs {
  if (System.getenv("RAHA_KEYSTORE") != null) {
   create("persistent") {
    storeFile = file(System.getenv("RAHA_KEYSTORE"))
    storePassword = System.getenv("RAHA_STORE_PASSWORD")
    keyAlias = System.getenv("RAHA_KEY_ALIAS")
    keyPassword = System.getenv("RAHA_KEY_PASSWORD")
   }
  }
 }
 buildTypes { getByName("debug") { signingConfigs.findByName("persistent")?.let { signingConfig = it } } }
 buildFeatures { compose = true }
 compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
 kotlinOptions { jvmTarget = "17" }
}
dependencies { implementation("androidx.activity:activity-compose:1.10.1"); implementation(platform("androidx.compose:compose-bom:2025.05.01")); implementation("androidx.compose.material3:material3"); testImplementation("junit:junit:4.13.2") }