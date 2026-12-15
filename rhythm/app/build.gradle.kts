plugins { id("com.android.application"); id("org.jetbrains.kotlin.android"); id("org.jetbrains.kotlin.plugin.compose") }
val ks: String? = System.getenv("RELEASE_KEYSTORE")
android {
    namespace = "com.yourfriendy.rhythm"; compileSdk = 36
    defaultConfig {
        applicationId = "com.yourfriendy.rhythm"; minSdk = 26; targetSdk = 36
        versionCode = (project.findProperty("vCode") ?: "1").toString().toInt()
        versionName = (project.findProperty("vName") ?: "0.0.1").toString()
    }
    signingConfigs { if (ks != null) create("release") { storeFile = file(ks); storePassword = System.getenv("KS_PASS"); keyAlias = System.getenv("KEY_ALIAS"); keyPassword = System.getenv("KEY_PASS"); enableV1Signing = true; enableV2Signing = true; enableV3Signing = false } }
    buildTypes {
        release {
            if (ks != null) signingConfig = signingConfigs.getByName("release")
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
    kotlinOptions { jvmTarget = "17" }
    buildFeatures { compose = true }
    dependenciesInfo { includeInApk = false; includeInBundle = false }
}
dependencies {
    implementation(platform("androidx.compose:compose-bom:2025.06.01"))
    implementation("androidx.activity:activity-compose:1.10.1")
    implementation("androidx.core:core-ktx:1.16.0")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.animation:animation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
}
