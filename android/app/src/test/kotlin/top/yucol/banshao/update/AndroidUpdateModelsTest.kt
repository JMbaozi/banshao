package top.yucol.banshao.update

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class AndroidUpdateModelsTest {
    @get:Rule
    val temporaryFolder = TemporaryFolder()

    @Test
    fun selectsNewerOptionalUpdateAndNormalizesDigest() {
        val update = parseAndSelectAndroidUpdate(
            manifestJson(versionCode = 4, sha256 = VALID_SHA256.uppercase()),
            PACKAGE_NAME,
            currentVersionCode = 3
        )

        requireNotNull(update)
        assertEquals("0.3.0", update.versionName)
        assertFalse(update.mandatory)
        assertEquals(VALID_SHA256, update.sha256)
        assertEquals(listOf("新增应用内检查更新。", "修复已知问题。"), update.releaseNotes)
    }

    @Test
    fun marksUpdateMandatoryOnlyBelowMinimumSupportedVersion() {
        val mandatory = parseAndSelectAndroidUpdate(
            manifestJson(versionCode = 5, minimumSupportedVersionCode = 4),
            PACKAGE_NAME,
            currentVersionCode = 3
        )
        val optionalForCurrent = parseAndSelectAndroidUpdate(
            manifestJson(versionCode = 5, minimumSupportedVersionCode = 3),
            PACKAGE_NAME,
            currentVersionCode = 3
        )

        assertTrue(requireNotNull(mandatory).mandatory)
        assertFalse(requireNotNull(optionalForCurrent).mandatory)
    }

    @Test
    fun treatsEqualOrOlderManifestAsUpToDate() {
        assertNull(
            parseAndSelectAndroidUpdate(
                manifestJson(versionCode = 3),
                PACKAGE_NAME,
                currentVersionCode = 3
            )
        )
        assertNull(
            parseAndSelectAndroidUpdate(
                manifestJson(versionCode = 2),
                PACKAGE_NAME,
                currentVersionCode = 3
            )
        )
    }

    @Test
    fun onlyRestoresPendingUpdatesThatAreStillMandatoryForCurrentVersion() {
        val mandatoryJson = manifestJson(
            versionCode = 5,
            minimumSupportedVersionCode = 4
        )
        val optionalJson = manifestJson(
            versionCode = 5,
            minimumSupportedVersionCode = 2
        )

        assertEquals(
            5L,
            parsePendingMandatoryAndroidUpdate(
                mandatoryJson,
                PACKAGE_NAME,
                currentVersionCode = 3
            )?.versionCode
        )
        assertNull(parsePendingMandatoryAndroidUpdate(optionalJson, PACKAGE_NAME, 3))
        assertNull(parsePendingMandatoryAndroidUpdate(mandatoryJson, PACKAGE_NAME, 5))
    }

    @Test
    fun rejectsManifestsThatCouldInstallUnexpectedPackagesOrInsecureDownloads() {
        val invalidManifests = listOf(
            manifestJson(packageName = "top.yucol.other"),
            manifestJson(apkUrl = "http://spoon.yucol.top/downloads/android/app.apk"),
            manifestJson(sha256 = "not-a-sha256"),
            manifestJson(versionCode = 4, minimumSupportedVersionCode = 5),
            manifestJson(sizeBytes = 0)
        )

        invalidManifests.forEach { json ->
            try {
                parseAndSelectAndroidUpdate(json, PACKAGE_NAME, currentVersionCode = 3)
                fail("无效更新清单不应通过校验")
            } catch (error: UpdateException) {
                assertEquals("INVALID_MANIFEST", error.code)
            }
        }
    }

    @Test
    fun hashesDownloadedApkAndFormatsSize() {
        val file = temporaryFolder.newFile("update.apk")
        file.writeBytes("banshao-update".toByteArray())

        assertEquals(
            "b173edaa43d11eb18c07f7ee1db098b0ed661a035ca8f4ec83fca07b829fd141",
            sha256Hex(file)
        )
        assertEquals("512 B", formatUpdateSize(512))
        assertEquals("2 KB", formatUpdateSize(2048))
        assertEquals("1.5 MB", formatUpdateSize(1_572_864))
    }

    private fun manifestJson(
        packageName: String = PACKAGE_NAME,
        versionCode: Long = 4,
        minimumSupportedVersionCode: Long = 0,
        apkUrl: String = "https://spoon.yucol.top/downloads/android/banshao-android-v0.3.0.apk",
        sizeBytes: Long = 12_345_678,
        sha256: String = VALID_SHA256
    ): String = """
        {
          "schema_version": 1,
          "package_name": "$packageName",
          "version_code": $versionCode,
          "version_name": "0.3.0",
          "minimum_supported_version_code": $minimumSupportedVersionCode,
          "apk_url": "$apkUrl",
          "apk_size_bytes": $sizeBytes,
          "apk_sha256": "$sha256",
          "release_notes": ["新增应用内检查更新。", "修复已知问题。"],
          "published_at": "2027-01-02T00:00:00Z",
          "future_field": true
        }
    """.trimIndent()

    private companion object {
        const val PACKAGE_NAME = "top.yucol.banshao"
        const val VALID_SHA256 =
            "0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef"
    }
}
