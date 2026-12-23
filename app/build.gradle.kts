// Модуль приложения. namespaced = package для ресурсов и BuildConfig.
// Встроенный Kotlin из AGP 9: плагин org.jetbrains.kotlin.android не нужен.
plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
}

android {
    namespace = "ru.zifra42.app"
    // 37.2 требуется актуальными AndroidX-зависимостями. targetSdk пока 37.
    compileSdk = 37
    compileSdkMinor = 2

    defaultConfig {
        applicationId = "ru.zifra42.app"
        minSdk = 26
        targetSdk = 37
        versionCode = (project.findProperty("overrideVersionCode") as? String)?.toIntOrNull() ?: 1
        versionName = (project.findProperty("overrideVersionName") as? String)?.takeIf { it.isNotBlank() } ?: "0.1.0-beta.1"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        vectorDrawables.useSupportLibrary = true
        // Один публичный домен Mini App и Rust backend (сервер shield).
        buildConfigField("String", "API_BASE_URL", "\"https://zifra42.dpdns.org/\"")
        buildConfigField("String", "TELEGRAM_BOT_USERNAME", "\"zifra42_bot\"")
    }

    buildTypes {
        release {
            // R8 оставлен включенным. Правила подписи и release workflow
            // появятся после регистрации upload-ключа, см. docs/RELEASE.md.
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        // Compose подключает compose compiler plugin; BuildConfig содержит URL.
        compose = true
        buildConfig = true
    }

    packaging {
        resources.excludes += "/META-INF/{AL2.0,LGPL2.1}"
    }

    // Opt-in release ABI splits (-PreleaseAbiSplits=true) produce compact ~14-18 MB
    // arm64-v8a APKs while keeping debug universal for x86_64 emulators.
    if (project.findProperty("releaseAbiSplits") == "true") {
        splits {
            abi {
                isEnable = true
                reset()
                include("arm64-v8a", "armeabi-v7a")
                isUniversalApk = true
            }
        }
    }
}

dependencies {
    // Каталог версий: новые версии менять в libs.versions.toml, не здесь.
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.viewmodel.navigation3)
    implementation(libs.androidx.navigation3.runtime)
    implementation(libs.androidx.navigation3.ui)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.foundation)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.core)
    implementation(libs.androidx.compose.material.icons.extended)
    debugImplementation(libs.androidx.compose.ui.tooling)

    implementation(libs.androidx.datastore.preferences)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.retrofit.core)
    implementation(libs.retrofit.kotlinx.serialization)
    implementation(libs.okhttp.core)
    implementation(libs.okhttp.logging)

    implementation(libs.coil.compose)
    implementation(libs.coil.network.okhttp)
    implementation(libs.androidx.work.runtime)
    implementation(libs.room.runtime)
    implementation(libs.room.ktx)
    ksp(libs.room.compiler)
    implementation(libs.filament.android)
    implementation(libs.filament.gltfio)
    implementation(libs.filament.utils)
    implementation(libs.androidx.profileinstaller)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.androidx.test.junit)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}
