package ru.zifra42.app.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BuildIdentityTest {

    private fun baseOfficial() = BuildIdentity(
        originalProjectName = "Цифра 42",
        originalProjectUrl = "https://github.com/meponqq/zifra42-android",
        originalAuthor = "meponqq & Zifra 42 Contributors",
        upstreamVersion = "0.8.1",
        upstreamCommit = "abc123def456",
        forkName = "",
        forkAuthor = "",
        forkRepositoryUrl = "",
        buildType = "official/release",
        buildVersion = "0.8.1",
        gitCommitHash = "abc123def456",
        licenseIdentifier = "GPL-3.0-only",
        distribution = BuildDistribution.OFFICIAL,
        applicationId = BuildIdentity.OFFICIAL_APPLICATION_ID,
        githubRepo = BuildIdentity.OFFICIAL_GITHUB_REPO,
    )

    @Test
    fun officialBuildHasNoUnofficialNoticeAndAllowsOfficialUpdater() {
        val official = baseOfficial()
        assertTrue(official.isOfficialBuild)
        assertNull(official.unofficialNotice())
        assertEquals(
            UpdateEligibility.Allowed(BuildIdentity.OFFICIAL_GITHUB_REPO),
            evaluateUpdateEligibility(official),
        )
        assertEquals(
            "https://github.com/meponqq/zifra42-android",
            official.sourceRepositoryUrl,
        )
    }

    @Test
    fun communityBuildShowsExactUnofficialNoticeAndBlocksOfficialUpdaterCollision() {
        val community = baseOfficial().copy(
            distribution = BuildDistribution.COMMUNITY,
            applicationId = "ru.zifra42.app.community",
            buildType = "community/debug",
            forkName = "Campus Fork",
            forkAuthor = "Student Dev",
        )
        assertFalse(community.isOfficialBuild)
        assertEquals(
            "Вы используете неофициальную модификацию оригинального приложения Цифра 42, основанную на версии 0.8.1. Данная сборка поддерживается независимым разработчиком.",
            community.unofficialNotice(),
        )
        val eligibility = evaluateUpdateEligibility(community)
        assertTrue(eligibility is UpdateEligibility.Blocked)
    }

    @Test
    fun communityForkAllowsOwnGithubRepoUpdater() {
        val fork = baseOfficial().copy(
            distribution = BuildDistribution.COMMUNITY,
            applicationId = "com.example.campus",
            buildType = "community/release",
            githubRepo = "student/campus-zifra",
            forkRepositoryUrl = "https://github.com/student/campus-zifra",
        )
        assertEquals(
            UpdateEligibility.Allowed("student/campus-zifra"),
            evaluateUpdateEligibility(fork),
        )
        assertEquals("https://github.com/student/campus-zifra/releases", fork.releasesUrl)
        assertEquals("https://github.com/student/campus-zifra/issues", fork.issuesUrl)
    }

    @Test
    fun devBuildUsesForkRepositoryUrlWhenProvidedElseOriginalProjectUrl() {
        val devDefault = baseOfficial().copy(
            distribution = BuildDistribution.DEV,
            applicationId = "ru.zifra42.app.dev",
            buildType = "dev/debug",
            githubRepo = "example/zifra42-android",
            forkRepositoryUrl = "",
        )
        assertFalse(devDefault.isOfficialBuild)
        assertEquals("https://github.com/meponqq/zifra42-android", devDefault.sourceRepositoryUrl)
        assertTrue(evaluateUpdateEligibility(devDefault) is UpdateEligibility.Blocked)

        val devFork = devDefault.copy(forkRepositoryUrl = "https://github.com/alice/zifra-dev/")
        assertEquals("https://github.com/alice/zifra-dev", devFork.sourceRepositoryUrl)
    }
}
