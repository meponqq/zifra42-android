import java.net.URI
import java.util.Properties

// Модуль приложения. namespaced = package для ресурсов и BuildConfig.
// Встроенный Kotlin из AGP 9: плагин org.jetbrains.kotlin.android не нужен.
plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
}

fun loadKeyValueFile(file: File): Map<String, String> {
    if (!file.isFile) return emptyMap()
    return file.readLines(Charsets.UTF_8)
        .map(String::trim)
        .filter { it.isNotEmpty() && !it.startsWith("#") && '=' in it }
        .associate { line ->
            val idx = line.indexOf('=')
            val key = line.substring(0, idx).trim()
            val rawVal = line.substring(idx + 1).trim()
            val unquoted = if (
                (rawVal.startsWith("\"") && rawVal.endsWith("\"")) ||
                (rawVal.startsWith("'") && rawVal.endsWith("'"))
            ) {
                rawVal.substring(1, rawVal.length - 1)
            } else {
                rawVal
            }
            key to unquoted
        }
}

val dotEnvValues = loadKeyValueFile(rootProject.file(".env"))
val localProps = Properties().apply {
    val f = rootProject.file("local.properties")
    if (f.isFile) f.inputStream().use { load(it) }
}

fun resolveConfig(envKey: String, propKey: String, devDefault: String): String =
    System.getenv(envKey)?.trim()?.takeIf { it.isNotEmpty() }
        ?: dotEnvValues[envKey]?.trim()?.takeIf { it.isNotEmpty() }
        ?: localProps.getProperty(propKey)?.trim()?.takeIf { it.isNotEmpty() }
        ?: (project.findProperty(propKey) as? String)?.trim()?.takeIf { it.isNotEmpty() }
        ?: devDefault

fun escapeBuildConfig(value: String): String =
    "\"" + value.replace("\\", "\\\\").replace("\"", "\\\"") + "\""

val rawApiBaseUrl = resolveConfig("ZIFRA_API_BASE_URL", "zifra.apiBaseUrl", "https://api.example.invalid/")
val apiBaseUrl = if (rawApiBaseUrl.endsWith("/")) rawApiBaseUrl else "$rawApiBaseUrl/"
val telegramBotUsername = resolveConfig("ZIFRA_TELEGRAM_BOT_USERNAME", "zifra.telegramBotUsername", "example_bot")
val githubRepo = resolveConfig("ZIFRA_GITHUB_REPO", "zifra.githubRepo", "example/zifra42-android")
val deepLinkScheme = resolveConfig("ZIFRA_DEEP_LINK_SCHEME", "zifra.deepLinkScheme", "zifra42").lowercase()

val apiHost: String = runCatching { URI(apiBaseUrl).host }.getOrNull()?.takeIf { it.isNotBlank() }
    ?: throw GradleException("ZIFRA_API_BASE_URL must be a valid URL with a host.")

val isReleaseRequested = gradle.startParameter.taskNames.any { it.contains("release", ignoreCase = true) }
if (isReleaseRequested) {
    if (!apiBaseUrl.startsWith("https://") || apiBaseUrl.contains("example.invalid", ignoreCase = true)) {
        throw GradleException("Release build requires HTTPS ZIFRA_API_BASE_URL via env or uncommitted .env.")
    }
    if (telegramBotUsername.equals("example_bot", ignoreCase = true) || telegramBotUsername.isBlank()) {
        throw GradleException("Release build requires ZIFRA_TELEGRAM_BOT_USERNAME via env or uncommitted .env.")
    }
    if (githubRepo.startsWith("example/", ignoreCase = true) || !githubRepo.contains("/")) {
        throw GradleException("Release build requires ZIFRA_GITHUB_REPO (owner/repo) via env or uncommitted .env.")
    }
    if (!Regex("^[a-z][a-z0-9+.-]{1,31}$").matches(deepLinkScheme)) {
        throw GradleException("ZIFRA_DEEP_LINK_SCHEME must be a valid RFC 3986 lowercase scheme.")
    }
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
        // Externalized 12-factor config (env -> uncommitted .env -> local.properties -> Gradle property).
        buildConfigField("String", "API_BASE_URL", escapeBuildConfig(apiBaseUrl))
        buildConfigField("String", "TELEGRAM_BOT_USERNAME", escapeBuildConfig(telegramBotUsername))
        buildConfigField("String", "GITHUB_REPO", escapeBuildConfig(githubRepo))
        buildConfigField("String", "DEEP_LINK_SCHEME", escapeBuildConfig(deepLinkScheme))
        manifestPlaceholders["deepLinkScheme"] = deepLinkScheme
        manifestPlaceholders["apiHost"] = apiHost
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
