import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.google.devtools.ksp)
}

// Muc 4: push Android. Chi bat Firebase khi co app/google-services.json (tai tu Firebase Console, khong commit).
// Khong co file thi app van build va chay, chi khong nhan push.
if (file("google-services.json").exists()) {
    apply(plugin = "com.google.gms.google-services")
}

// Ky APK release bang keystore cua ban: tao file keystore.properties o thu muc fpm_client (khong commit):
//   storeFile=D:/keys/hunha-release.jks
//   storePassword=...
//   keyAlias=hunha
//   keyPassword=...
val keystoreProps = Properties().apply {
    val f = rootProject.file("keystore.properties")
    if (f.exists()) f.inputStream().use { load(it) }
}

android {
    namespace = "com.ptd.fpm_client"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.ptd.fpm_client"
        minSdk = 24
        targetSdk = 35
        // Moi ban alpha gui di: tang versionCode (-PFPM_VERSION_CODE=2) de may cai de len ban cu
        versionCode = (project.findProperty("FPM_VERSION_CODE") as String?)?.toInt() ?: 1
        versionName = (project.findProperty("FPM_VERSION_NAME") as String?) ?: "0.1.0-alpha"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        if (keystoreProps.getProperty("storeFile") != null) {
            create("release") {
                storeFile = file(keystoreProps.getProperty("storeFile"))
                storePassword = keystoreProps.getProperty("storePassword")
                keyAlias = keystoreProps.getProperty("keyAlias")
                keyPassword = keystoreProps.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        debug {
            // Backend chay tren may dev trong mang LAN. IP doi thi build lai voi:
            //   .\gradlew.bat assembleDebug -PFPM_DEBUG_BASE_URL=http://<IP-may-chay-backend>:8080/api/v1/
            val debugBaseUrl = (project.findProperty("FPM_DEBUG_BASE_URL") as String?)
                ?: "http://192.168.1.4:8080/api/v1/"
            buildConfigField("String", "BASE_URL", "\"$debugBaseUrl\"")
        }
        release {
            // Domain HTTPS production: truyen khi build, vd. -PFPM_RELEASE_BASE_URL=https://api.ten-mien.vn/api/v1/
            val releaseBaseUrl = (project.findProperty("FPM_RELEASE_BASE_URL") as String?)
                ?: "https://api.fpm.invalid/api/v1/"
            buildConfigField("String", "BASE_URL", "\"$releaseBaseUrl\"")
            signingConfigs.findByName("release")?.let { signingConfig = it }
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
    compileOptions {
        // minSdk 24 nhung code dung java.time (API 26+) -> can desugaring, neu khong crash tren Android 7.x
        isCoreLibraryDesugaringEnabled = true
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
}

dependencies {
    coreLibraryDesugaring("com.android.tools:desugar_jdk_libs:2.1.5")
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    implementation(libs.androidx.work.runtime.ktx) // muc 3: gui lai giao dich ngan hang khi co mang
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.coil.compose)
    implementation(libs.retrofit)
    implementation(libs.converter.moshi)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.coroutines.core)
    implementation(libs.okhttp)
    implementation(libs.logging.interceptor)
    implementation(libs.moshi.kotlin)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.material)
    implementation(libs.firebase.messaging)
    
    // Vico Charts
    implementation(libs.vico.compose)
    implementation(libs.vico.compose.m3)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.androidx.core)
    testImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.runner)
    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    "ksp"(libs.androidx.room.compiler)
    "ksp"(libs.moshi.kotlin.codegen)
}
