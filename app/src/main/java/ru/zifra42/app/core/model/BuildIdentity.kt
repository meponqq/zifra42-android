package ru.zifra42.app.core.model

import ru.zifra42.app.BuildConfig

/**
 * Distribution flavor for the Android client.
 * Note: client-side build metadata is informational and never proves cryptographic authenticity.
 */
enum class BuildDistribution(val wireName: String) {
    OFFICIAL("official"),
    COMMUNITY("community"),
    DEV("dev");

    companion object {
        fun fromWireName(raw: String): BuildDistribution =
            entries.firstOrNull { it.wireName.equals(raw.trim(), ignoreCase = true) } ?: COMMUNITY
    }
}

/**
 * Build and fork attribution metadata generated at build time from Gradle and Git.
 */
data class BuildIdentity(
    val originalProjectName: String,
    val originalProjectUrl: String,
    val originalAuthor: String,
    val upstreamVersion: String,
    val upstreamCommit: String,
    val forkName: String,
    val forkAuthor: String,
    val forkRepositoryUrl: String,
    val buildType: String,
    val buildVersion: String,
    val gitCommitHash: String,
    val licenseIdentifier: String,
    val distribution: BuildDistribution,
    val applicationId: String,
    val githubRepo: String,
) {
    val isOfficialBuild: Boolean
        get() = distribution == BuildDistribution.OFFICIAL &&
            applicationId == OFFICIAL_APPLICATION_ID

    val displayBuildLabel: String
        get() = when {
            isOfficialBuild -> "Официальная сборка"
            distribution == BuildDistribution.DEV -> "Сборка для разработки (Dev)"
            else -> "Неофициальная сборка (Community)"
        }

    fun unofficialNotice(): String? {
        if (isOfficialBuild) return null
        return "Вы используете неофициальную модификацию оригинального приложения $originalProjectName, основанную на версии $upstreamVersion. Данная сборка поддерживается независимым разработчиком."
    }

    val sourceRepositoryUrl: String
        get() {
            val forkUrl = forkRepositoryUrl.trim()
            if (forkUrl.startsWith("https://") || forkUrl.startsWith("http://")) {
                return forkUrl.trimEnd('/')
            }
            val repo = githubRepo.trim()
            if (isConfiguredGithubRepo(repo)) {
                return "https://github.com/$repo"
            }
            return originalProjectUrl.trimEnd('/')
        }

    val issuesUrl: String
        get() = "${sourceRepositoryUrl.trimEnd('/')}/issues"

    val releasesUrl: String
        get() = "${sourceRepositoryUrl.trimEnd('/')}/releases"

    val licenseUrl: String
        get() = "${originalProjectUrl.trimEnd('/')}/blob/main/LICENSE"

    companion object {
        const val OFFICIAL_APPLICATION_ID = "ru.zifra42.app"
        const val OFFICIAL_GITHUB_REPO = "meponqq/zifra42-android"

        fun current(): BuildIdentity = BuildIdentity(
            originalProjectName = BuildConfig.ORIGINAL_PROJECT_NAME,
            originalProjectUrl = BuildConfig.ORIGINAL_PROJECT_URL,
            originalAuthor = BuildConfig.ORIGINAL_AUTHOR,
            upstreamVersion = BuildConfig.UPSTREAM_VERSION,
            upstreamCommit = BuildConfig.UPSTREAM_COMMIT,
            forkName = BuildConfig.FORK_NAME,
            forkAuthor = BuildConfig.FORK_AUTHOR,
            forkRepositoryUrl = BuildConfig.FORK_REPOSITORY_URL,
            buildType = "${BuildConfig.BUILD_DISTRIBUTION}/${BuildConfig.BUILD_TYPE}",
            buildVersion = BuildConfig.BUILD_VERSION,
            gitCommitHash = BuildConfig.GIT_COMMIT_HASH,
            licenseIdentifier = BuildConfig.LICENSE_IDENTIFIER,
            distribution = BuildDistribution.fromWireName(BuildConfig.BUILD_DISTRIBUTION),
            applicationId = BuildConfig.APPLICATION_ID,
            githubRepo = BuildConfig.GITHUB_REPO,
        )
    }
}

sealed interface UpdateEligibility {
    data class Allowed(val repo: String) : UpdateEligibility
    data class Blocked(val reason: String) : UpdateEligibility
}

internal fun isConfiguredGithubRepo(raw: String): Boolean {
    val trimmed = raw.trim()
    if (trimmed.isEmpty() || !trimmed.contains('/')) return false
    if (trimmed.startsWith("example/", ignoreCase = true)) return false
    if (trimmed.equals("owner/repo", ignoreCase = true)) return false
    val parts = trimmed.split('/')
    return parts.size == 2 && parts[0].isNotBlank() && parts[1].isNotBlank()
}

/**
 * Prevents unofficial/community/fork builds from confusing official releases with their own
 * signing identity while still allowing forks to point updates at their own repository.
 */
fun evaluateUpdateEligibility(
    identity: BuildIdentity,
    configuredRepo: String = identity.githubRepo,
): UpdateEligibility {
    val repo = configuredRepo.trim()
    if (!isConfiguredGithubRepo(repo)) {
        return UpdateEligibility.Blocked("Репозиторий обновлений не настроен для этой сборки.")
    }
    if (!identity.isOfficialBuild && repo.equals(BuildIdentity.OFFICIAL_GITHUB_REPO, ignoreCase = true)) {
        return UpdateEligibility.Blocked(
            "Автообновление из официального репозитория отключено для неофициальных сборок из-за различия подписи APK. Укажите ZIFRA_GITHUB_REPO вашего форка или обновите приложение вручную.",
        )
    }
    if (identity.isOfficialBuild && !repo.equals(BuildIdentity.OFFICIAL_GITHUB_REPO, ignoreCase = true)) {
        return UpdateEligibility.Blocked("Репозиторий обновлений не совпадает с официальным.")
    }
    return UpdateEligibility.Allowed(repo)
}
