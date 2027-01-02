package top.yucol.banshao.update

import java.io.File
import java.io.FileInputStream
import java.security.MessageDigest
import java.util.Locale
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

@Serializable
data class AndroidUpdateManifest(
    @SerialName("schema_version") val schemaVersion: Int,
    @SerialName("package_name") val packageName: String,
    @SerialName("version_code") val versionCode: Long,
    @SerialName("version_name") val versionName: String,
    @SerialName("minimum_supported_version_code") val minimumSupportedVersionCode: Long = 0,
    @SerialName("apk_url") val apkUrl: String,
    @SerialName("apk_size_bytes") val apkSizeBytes: Long,
    @SerialName("apk_sha256") val apkSha256: String,
    @SerialName("release_notes") val releaseNotes: List<String> = emptyList(),
    @SerialName("published_at") val publishedAt: String? = null
)

data class AndroidUpdate(
    val manifest: AndroidUpdateManifest,
    val mandatory: Boolean
) {
    val versionCode: Long get() = manifest.versionCode
    val versionName: String get() = manifest.versionName
    val sizeBytes: Long get() = manifest.apkSizeBytes
    val sha256: String get() = manifest.apkSha256
    val releaseNotes: List<String> get() = manifest.releaseNotes
}

enum class UpdatePhase {
    Idle,
    Checking,
    Available,
    Downloading,
    AwaitingConfirmation
}

data class UpdateUiState(
    val enabled: Boolean = false,
    val phase: UpdatePhase = UpdatePhase.Idle,
    val update: AndroidUpdate? = null,
    val downloadedBytes: Long = 0,
    val dialogVisible: Boolean = false,
    val permissionRequired: Boolean = false,
    val message: String? = null
) {
    val progress: Float
        get() {
            val total = update?.sizeBytes ?: return 0f
            if (total <= 0) return 0f
            return (downloadedBytes.toDouble() / total.toDouble()).coerceIn(0.0, 1.0).toFloat()
        }
}

sealed interface UpdateCheckResult {
    data object Skipped : UpdateCheckResult
    data object UpToDate : UpdateCheckResult
    data class Available(val update: AndroidUpdate) : UpdateCheckResult
}

sealed interface InstallLaunchResult {
    data object Started : InstallLaunchResult
    data object PermissionRequired : InstallLaunchResult
}

sealed interface UpdateInstallEvent {
    data class Failed(val message: String) : UpdateInstallEvent
}

class UpdateException(val code: String, message: String) : Exception(message)

private val UpdateManifestJson = Json {
    ignoreUnknownKeys = true
    explicitNulls = false
    coerceInputValues = true
}

private val SHA256_PATTERN = Regex("^[0-9a-fA-F]{64}$")
private const val SUPPORTED_SCHEMA_VERSION = 1
private const val MAX_VERSION_CODE = 2_100_000_000L
private const val MAX_APK_SIZE_BYTES = 256L * 1024 * 1024
private const val MAX_RELEASE_NOTES = 20
private const val MAX_RELEASE_NOTE_LENGTH = 500

fun parseAndSelectAndroidUpdate(
    json: String,
    currentPackageName: String,
    currentVersionCode: Long
): AndroidUpdate? {
    val manifest = try {
        UpdateManifestJson.decodeFromString<AndroidUpdateManifest>(json)
    } catch (_: SerializationException) {
        throw UpdateException("INVALID_MANIFEST", "服务器返回的更新信息无法识别。")
    } catch (_: IllegalArgumentException) {
        throw UpdateException("INVALID_MANIFEST", "服务器返回的更新信息无法识别。")
    }
    validateManifest(manifest, currentPackageName)
    if (manifest.versionCode <= currentVersionCode) return null
    return AndroidUpdate(
        manifest = manifest.copy(apkSha256 = manifest.apkSha256.lowercase(Locale.ROOT)),
        mandatory = currentVersionCode < manifest.minimumSupportedVersionCode
    )
}

fun parsePendingMandatoryAndroidUpdate(
    json: String,
    currentPackageName: String,
    currentVersionCode: Long
): AndroidUpdate? = runCatching {
    parseAndSelectAndroidUpdate(json, currentPackageName, currentVersionCode)
}.getOrNull()?.takeIf { it.mandatory }

private fun validateManifest(manifest: AndroidUpdateManifest, currentPackageName: String) {
    fun invalid(reason: String): Nothing {
        throw UpdateException("INVALID_MANIFEST", "服务器返回的更新信息无效：$reason")
    }

    if (manifest.schemaVersion != SUPPORTED_SCHEMA_VERSION) invalid("不支持的清单版本")
    if (manifest.packageName != currentPackageName) invalid("应用包名不一致")
    if (manifest.versionCode !in 1..MAX_VERSION_CODE) invalid("版本号超出范围")
    if (manifest.versionName.isBlank() || manifest.versionName.length > 80) invalid("版本名称无效")
    if (
        manifest.minimumSupportedVersionCode !in 0..MAX_VERSION_CODE ||
        manifest.minimumSupportedVersionCode > manifest.versionCode
    ) {
        invalid("最低支持版本无效")
    }
    if (manifest.apkSizeBytes !in 1..MAX_APK_SIZE_BYTES) invalid("安装包大小超出范围")
    if (!SHA256_PATTERN.matches(manifest.apkSha256)) invalid("安装包摘要格式错误")
    if (manifest.releaseNotes.size > MAX_RELEASE_NOTES) invalid("更新说明过长")
    if (manifest.releaseNotes.any { it.length > MAX_RELEASE_NOTE_LENGTH }) invalid("更新说明过长")

    val apkUrl = manifest.apkUrl.toHttpUrlOrNull()
    if (
        apkUrl == null ||
        !apkUrl.isHttps ||
        apkUrl.username.isNotEmpty() ||
        apkUrl.password.isNotEmpty()
    ) {
        invalid("安装包地址必须使用 HTTPS")
    }
}

fun formatUpdateSize(bytes: Long): String {
    if (bytes < 1024) return "$bytes B"
    val kib = bytes / 1024.0
    if (kib < 1024) return String.format(Locale.ROOT, "%.0f KB", kib)
    return String.format(Locale.ROOT, "%.1f MB", kib / 1024.0)
}

fun sha256Hex(bytes: ByteArray): String =
    MessageDigest.getInstance("SHA-256")
        .digest(bytes)
        .joinToString(separator = "") { byte -> "%02x".format(Locale.ROOT, byte.toInt() and 0xff) }

fun sha256Hex(file: File): String {
    val digest = MessageDigest.getInstance("SHA-256")
    FileInputStream(file).use { input ->
        val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
        while (true) {
            val count = input.read(buffer)
            if (count < 0) break
            if (count > 0) digest.update(buffer, 0, count)
        }
    }
    return digest.digest().joinToString(separator = "") { byte ->
        "%02x".format(Locale.ROOT, byte.toInt() and 0xff)
    }
}
