package ru.zifra42.app.core.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class AppUpdaterTest {
    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun semVerComparisonHandlesAlphaAndStableTags() {
        assertTrue(isNewerVersion("v0.1.0-alpha.2", "0.1.0-alpha.1"))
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
}
