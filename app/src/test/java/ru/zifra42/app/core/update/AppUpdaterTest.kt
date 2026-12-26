package ru.zifra42.app.core.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import ru.zifra42.app.core.model.UpdateChannel

class AppUpdaterTest {
    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun semVerComparisonHandlesAlphaAndStableTags() {
        assertTrue(isNewerVersion("v0.1.0-alpha.2", "0.1.0-alpha.1"))
        assertTrue(isNewerVersion("v0.1.0-beta.12", "0.1.0-beta.2"))
        assertTrue(isNewerVersion("v0.1.0", "0.1.0-beta.99"))
        assertTrue(isNewerVersion("v0.1.0", "0.1.0-alpha.9"))
        assertTrue(isNewerVersion("v0.2.0", "0.1.9"))
        assertTrue(isNewerVersion("v1.0.0", "0.9.9"))
        assertFalse(isNewerVersion("v0.1.0-alpha.1", "0.1.0-alpha.1"))
        assertFalse(isNewerVersion("v0.1.0-alpha.1", "0.1.0"))
        assertFalse(isNewerVersion("invalid-tag", "0.1.0"))
    }

    @Test
    fun parseSha256SumsHandlesStandardAndBinaryPrefixes() {
        val hashA = "a".repeat(64)
        val hashB = "B".repeat(64)
        val raw = """
            $hashA  zifra42-v0.1.0-arm64-v8a.apk
            $hashB *dist/zifra42-v0.1.0-universal.apk
            not a checksum line
        """.trimIndent()
        val parsed = parseSha256Sums(raw)
        assertEquals(hashA, parsed["zifra42-v0.1.0-arm64-v8a.apk"])
        assertEquals(hashB.lowercase(), parsed["zifra42-v0.1.0-universal.apk"])
        assertEquals(2, parsed.size)
    }

    @Test
    fun extractInlineSha256FindsHashInReleaseNotesTable() {
        val hash = "0123456789abcdef".repeat(4)
        val body = """
            | Файл | SHA-256 |
            |---|---|
            | `zifra42-v0.2.0-arm64-v8a.apk` | `$hash` |
        """.trimIndent()
        assertEquals(hash, extractInlineSha256(body, "zifra42-v0.2.0-arm64-v8a.apk"))
        assertNull(extractInlineSha256(body, "missing.apk"))
    }

    @Test
    fun selectBestApkAssetPrefersMatchingAbiThenUniversal() {
        val assets = listOf(
            ReleaseAsset("SHA256SUMS.txt", "https://example.com/SHA256SUMS.txt"),
            ReleaseAsset("zifra42-v0.2.0-armeabi-v7a.apk", "https://example.com/v7.apk"),
            ReleaseAsset("zifra42-v0.2.0-arm64-v8a.apk", "https://example.com/v8.apk"),
            ReleaseAsset("zifra42-v0.2.0-universal.apk", "https://example.com/uni.apk"),
        )
        assertEquals("zifra42-v0.2.0-arm64-v8a.apk", selectBestApkAsset(assets, listOf("arm64-v8a"))?.name)
        assertEquals("zifra42-v0.2.0-armeabi-v7a.apk", selectBestApkAsset(assets, listOf("armeabi-v7a"))?.name)
        assertEquals("zifra42-v0.2.0-universal.apk", selectBestApkAsset(assets, listOf("x86_64"))?.name)
        assertNull(selectBestApkAsset(listOf(assets.first()), listOf("arm64-v8a")))
    }

    @Test
    fun verifyFileSha256DetectsValidAndTamperedFiles() {
        val file = tempFolder.newFile("sample.apk")
        file.writeText("zifra42-update-payload")
        val actual = computeFileSha256(file)
        assertEquals(64, actual.length)
        assertTrue(verifyFileSha256(file, actual))
        assertTrue(verifyFileSha256(file, actual.uppercase()))
        assertFalse(verifyFileSha256(file, "0".repeat(64)))
        assertFalse(verifyFileSha256(file, "short"))
    }

    @Test
    fun selectReleaseCandidateRespectsStableAndBetaChannels() {
        val candidates = listOf(
            ReleaseCandidate("v0.2.0-beta.15", prerelease = true, draft = false),
            ReleaseCandidate("v0.1.0", prerelease = false, draft = false),
            ReleaseCandidate("v0.2.0-beta.2", prerelease = true, draft = false),
            ReleaseCandidate("v0.3.0", prerelease = false, draft = true),
        )
        assertEquals("v0.1.0", selectReleaseCandidate(candidates, UpdateChannel.STABLE)?.tagName)
        assertEquals("v0.2.0-beta.15", selectReleaseCandidate(candidates, UpdateChannel.BETA)?.tagName)

        val betaOnly = listOf(
            ReleaseCandidate("v0.1.0-beta.1", prerelease = true, draft = false),
            ReleaseCandidate("v0.1.0-beta.3", prerelease = true, draft = false),
        )
        assertNull(selectReleaseCandidate(betaOnly, UpdateChannel.STABLE))
        assertEquals("v0.1.0-beta.3", selectReleaseCandidate(betaOnly, UpdateChannel.BETA)?.tagName)

        val stableNewer = listOf(
            ReleaseCandidate("v0.1.0-beta.99", prerelease = true, draft = false),
            ReleaseCandidate("v0.1.0", prerelease = false, draft = false),
        )
        assertEquals("v0.1.0", selectReleaseCandidate(stableNewer, UpdateChannel.BETA)?.tagName)
    }

    @Test
    fun isImportantReleaseRecognizesMarkersAndIgnoresRoutineReleases() {
        assertTrue(isImportantRelease("[Important] Zifra 42 v0.12.0", "Исправлены ошибки"))
        assertTrue(isImportantRelease("Zifra 42 v0.12.0", "Важное обновление: улучшена стабильность входа"))
        assertTrue(isImportantRelease("Hotfix", "priority: critical"))
        assertFalse(isImportantRelease("Zifra 42 v0.12.0-beta.54", "Улучшена анимация расписания"))
    }
}
