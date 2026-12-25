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

// Apply Google Services ONLY when a real google-services.json is supplied (never required for forks/community).
val hasGoogleServicesConfig =
    file("src/official/google-services.json").isFile || file("google-services.json").isFile
if (hasGoogleServicesConfig) {
    apply(plugin = "com.google.gms.google-services")
}

fun loadKeyValueFile(file: File): Map<String, String> {
    if (!file.isFile) return emptyMap()
    return file.readLines(Charsets.UTF_8)
        .map { it.removePrefix("\uFEFF").trim() }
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
    "\"" + value
        .replace("\\", "\\\\")
        .replace("\"", "\\\"")
        .replace("\r", "")
        .replace("\n", "\\n") + "\""

fun gitOutput(vararg args: String): String = runCatching {
    val result = providers.exec {
        workingDir = rootProject.projectDir
        commandLine("git", *args)
        isIgnoreExitValue = true
    }
    if (result.result.get().exitValue == 0) {
        result.standardOutput.asText.get().trim()
    } else {
        ""
    }
}.getOrDefault("")

fun sanitizeRemoteUrl(raw: String): String {
    val trimmed = raw.trim()
    if (trimmed.isEmpty()) return ""
    val normalized = if (trimmed.startsWith("git@")) {
        val withoutPrefix = trimmed.removePrefix("git@")
        val host = withoutPrefix.substringBefore(':')
        val path = withoutPrefix.substringAfter(':', "")
        if (host.isNotBlank() && path.isNotBlank()) "https://$host/$path" else ""
    } else {
        trimmed
    }
    if (normalized.isEmpty()) return ""
    return runCatching {
        val uri = URI(normalized)
        val scheme = uri.scheme?.lowercase() ?: return@runCatching ""
        if (scheme != "https" && scheme != "http") return@runCatching ""
        val host = uri.host?.takeIf { it.isNotBlank() } ?: return@runCatching ""
        val portPart = if (uri.port > 0 && !((scheme == "https" && uri.port == 443) || (scheme == "http" && uri.port == 80))) {
            ":${uri.port}"
        } else {
            ""
        }
        val path = (uri.path ?: "").removeSuffix(".git").trimEnd('/')
        "$scheme://$host$portPart$path"
    }.getOrDefault("")
}

val rawApiBaseUrl = resolveConfig("ZIFRA_API_BASE_URL", "zifra.apiBaseUrl", "https://api.example.invalid/")
val apiBaseUrl = if (rawApiBaseUrl.endsWith("/")) rawApiBaseUrl else "$rawApiBaseUrl/"
val telegramBotUsername = resolveConfig("ZIFRA_TELEGRAM_BOT_USERNAME", "zifra.telegramBotUsername", "example_bot")
val githubRepo = resolveConfig("ZIFRA_GITHUB_REPO", "zifra.githubRepo", "example/zifra42-android")
val deepLinkScheme = resolveConfig("ZIFRA_DEEP_LINK_SCHEME", "zifra.deepLinkScheme", "zifra42").lowercase()

val resolvedVersionName = (project.findProperty("overrideVersionName") as? String)?.takeIf { it.isNotBlank() } ?: "0.11.0"
val gitCommitHash = gitOutput("rev-parse", "--short=12", "HEAD").ifBlank { "unknown" }
val originUrl = sanitizeRemoteUrl(gitOutput("config", "--get", "remote.origin.url"))

val originalProjectName = "Цифра 42"
val originalProjectUrl = "https://github.com/meponqq/zifra42-android"
val originalAuthor = "meponqq & Zifra 42 Contributors"
val upstreamVersion = resolveConfig("ZIFRA_UPSTREAM_VERSION", "zifra.upstreamVersion", "0.9.2")
val detectedUpstreamCommit = gitOutput("merge-base", "HEAD", "upstream/main").take(12)
val upstreamCommit = resolveConfig(
    "ZIFRA_UPSTREAM_COMMIT",
    "zifra.upstreamCommit",
    if (originUrl.equals(originalProjectUrl, ignoreCase = true)) gitCommitHash else detectedUpstreamCommit,
)
val forkName = resolveConfig("ZIFRA_FORK_NAME", "zifra.forkName", "")
val forkAuthor = resolveConfig("ZIFRA_FORK_AUTHOR", "zifra.forkAuthor", "")
val detectedForkRepoUrl = if (originUrl.isNotBlank() && !originUrl.equals(originalProjectUrl, ignoreCase = true)) {
    originUrl
} else {
    ""
}
val forkRepositoryUrl = resolveConfig("ZIFRA_FORK_REPOSITORY_URL", "zifra.forkRepositoryUrl", detectedForkRepoUrl)
val licenseIdentifier = "GPL-3.0-only"

val communityAppId = resolveConfig("ZIFRA_APPLICATION_ID", "zifra.applicationId", "")
val communityAppName = resolveConfig("ZIFRA_APP_NAME", "zifra.appName", "Цифра 42 Community")

val customStoreFile = resolveConfig("ZIFRA_SIGNING_STORE_FILE", "zifra.signingStoreFile", "")
val customStorePassword = resolveConfig("ZIFRA_SIGNING_STORE_PASSWORD", "zifra.signingStorePassword", "")
val customKeyAlias = resolveConfig("ZIFRA_SIGNING_KEY_ALIAS", "zifra.signingKeyAlias", "")
val customKeyPassword = resolveConfig("ZIFRA_SIGNING_KEY_PASSWORD", "zifra.signingKeyPassword", customStorePassword)
val hasInjectedSigning = (project.findProperty("android.injected.signing.store.file") as? String)?.isNotBlank() == true
val useCommunitySigning = !hasInjectedSigning &&
    customStoreFile.isNotBlank() &&
    file(customStoreFile).isFile &&
    customKeyAlias.isNotBlank() &&
    customStorePassword.isNotBlank()

val apiHost: String = runCatching { URI(apiBaseUrl).host }.getOrNull()?.takeIf { it.isNotBlank() }
    ?: throw GradleException("ZIFRA_API_BASE_URL must be a valid URL with a host.")

val isAnyReleaseRequested = gradle.startParameter.taskNames.any { it.contains("release", ignoreCase = true) }
val isOfficialReleaseRequested = gradle.startParameter.taskNames.any {
    it.contains("release", ignoreCase = true) &&
        !it.contains("community", ignoreCase = true) &&
        !it.contains("dev", ignoreCase = true)
}
if (isAnyReleaseRequested) {
    if (!Regex("^[a-z][a-z0-9+.-]{1,31}$").matches(deepLinkScheme)) {
        throw GradleException("ZIFRA_DEEP_LINK_SCHEME must be a valid RFC 3986 lowercase scheme.")
    }
}
if (isOfficialReleaseRequested) {
    if (!apiBaseUrl.startsWith("https://") || apiBaseUrl.contains("example.invalid", ignoreCase = true)) {
        throw GradleException("Official release build requires HTTPS ZIFRA_API_BASE_URL via env or uncommitted .env.")
    }
    if (telegramBotUsername.equals("example_bot", ignoreCase = true) || telegramBotUsername.isBlank()) {
        throw GradleException("Official release build requires ZIFRA_TELEGRAM_BOT_USERNAME via env or uncommitted .env.")
    }
    if (githubRepo.startsWith("example/", ignoreCase = true) || !githubRepo.contains("/")) {
        throw GradleException("Official release build requires ZIFRA_GITHUB_REPO (owner/repo) via env or uncommitted .env.")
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
        versionName = resolvedVersionName
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        vectorDrawables.useSupportLibrary = true
        // Externalized 12-factor config (env -> uncommitted .env -> local.properties -> Gradle property).
        buildConfigField("String", "API_BASE_URL", escapeBuildConfig(apiBaseUrl))
        buildConfigField("String", "TELEGRAM_BOT_USERNAME", escapeBuildConfig(telegramBotUsername))
        buildConfigField("String", "GITHUB_REPO", escapeBuildConfig(githubRepo))
        buildConfigField("String", "DEEP_LINK_SCHEME", escapeBuildConfig(deepLinkScheme))
        // Automatic Build & Fork Attribution metadata (no fabricated provenance).
        buildConfigField("String", "ORIGINAL_PROJECT_NAME", escapeBuildConfig(originalProjectName))
        buildConfigField("String", "ORIGINAL_PROJECT_URL", escapeBuildConfig(originalProjectUrl))
        buildConfigField("String", "ORIGINAL_AUTHOR", escapeBuildConfig(originalAuthor))
        buildConfigField("String", "UPSTREAM_VERSION", escapeBuildConfig(upstreamVersion))
        buildConfigField("String", "UPSTREAM_COMMIT", escapeBuildConfig(upstreamCommit))
        buildConfigField("String", "BUILD_VERSION", escapeBuildConfig(resolvedVersionName))
        buildConfigField("String", "GIT_COMMIT_HASH", escapeBuildConfig(gitCommitHash))
        buildConfigField("String", "LICENSE_IDENTIFIER", escapeBuildConfig(licenseIdentifier))
        manifestPlaceholders["deepLinkScheme"] = deepLinkScheme
        manifestPlaceholders["apiHost"] = apiHost
    }

    flavorDimensions += "distribution"
    productFlavors {
        create("official") {
            dimension = "distribution"
            resValue("string", "app_name", "Цифра 42")
            resValue("string", "widget_schedule_name", "Расписание · Цифра 42")
            buildConfigField("boolean", "IS_OFFICIAL_BUILD", "true")
            buildConfigField("String", "BUILD_DISTRIBUTION", "\"official\"")
            buildConfigField("String", "FORK_NAME", "\"\"")
            buildConfigField("String", "FORK_AUTHOR", "\"\"")
            buildConfigField("String", "FORK_REPOSITORY_URL", "\"\"")
        }
        create("community") {
            dimension = "distribution"
            if (communityAppId.isNotBlank()) {
                applicationId = communityAppId
            } else {
                applicationIdSuffix = ".community"
            }
            resValue("string", "app_name", communityAppName)
            resValue("string", "widget_schedule_name", "Расписание · $communityAppName")
            buildConfigField("boolean", "IS_OFFICIAL_BUILD", "false")
            buildConfigField("String", "BUILD_DISTRIBUTION", "\"community\"")
            buildConfigField("String", "FORK_NAME", escapeBuildConfig(forkName))
            buildConfigField("String", "FORK_AUTHOR", escapeBuildConfig(forkAuthor))
            buildConfigField("String", "FORK_REPOSITORY_URL", escapeBuildConfig(forkRepositoryUrl))
        }
        create("dev") {
            dimension = "distribution"
            applicationIdSuffix = ".dev"
            resValue("string", "app_name", "Цифра 42 Dev")
            resValue("string", "widget_schedule_name", "Расписание · Цифра 42 Dev")
            buildConfigField("boolean", "IS_OFFICIAL_BUILD", "false")
            buildConfigField("String", "BUILD_DISTRIBUTION", "\"dev\"")
            buildConfigField("String", "FORK_NAME", escapeBuildConfig(forkName))
            buildConfigField("String", "FORK_AUTHOR", escapeBuildConfig(forkAuthor))
            buildConfigField("String", "FORK_REPOSITORY_URL", escapeBuildConfig(forkRepositoryUrl))
        }
    }

    if (useCommunitySigning) {
        signingConfigs {
            create("community") {
                storeFile = file(customStoreFile)
                storePassword = customStorePassword
                keyAlias = customKeyAlias
                keyPassword = customKeyPassword
            }
        }
    }

    buildTypes {
        release {
            // R8 оставлен включенным. Официальные релизы подписываются через injected signing в CI;
            // сторонние сборки могут использовать собственный ключ через ZIFRA_SIGNING_*.
            isMinifyEnabled = true
            isShrinkResources = true
            if (useCommunitySigning) {
                signingConfig = signingConfigs.getByName("community")
            }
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
        resValues = true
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
    implementation(libs.coil.gif)
    implementation(libs.coil.network.okhttp)
    implementation(libs.androidx.work.runtime)
    implementation(libs.room.runtime)
    implementation(libs.room.ktx)
    ksp(libs.room.compiler)
    implementation(libs.filament.android)
    implementation(libs.filament.gltfio)
    implementation(libs.filament.utils)
    implementation(libs.androidx.profileinstaller)
    // FCM is scoped strictly to the official flavor; community and dev stay 100% Google-free.
    "officialImplementation"(libs.firebase.messaging)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.androidx.test.junit)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}
