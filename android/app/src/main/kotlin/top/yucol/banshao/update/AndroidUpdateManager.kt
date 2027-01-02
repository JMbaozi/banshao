package top.yucol.banshao.update

import android.app.PendingIntent
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.content.pm.PackageManager
import android.content.pm.Signature
import android.provider.Settings
import androidx.core.content.edit
import androidx.core.net.toUri
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import java.util.concurrent.atomic.AtomicReference
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.withContext
import okhttp3.Call
import okhttp3.OkHttpClient
import okhttp3.Request
import top.yucol.banshao.BuildConfig

class AndroidUpdateManager(
    context: Context,
    private val client: OkHttpClient,
    private val manifestUrl: String,
    private val fallbackManifestUrl: String? = null,
    private val currentVersionCode: Long = BuildConfig.VERSION_CODE.toLong(),
    val enabled: Boolean = BuildConfig.UPDATE_ENABLED,
    private val clock: () -> Long = System::currentTimeMillis
) {
    private val appContext = context.applicationContext
    private val packageName = appContext.packageName
    private val preferences = appContext.getSharedPreferences("banshao_updates", Context.MODE_PRIVATE)
    private val activeDownloadCall = AtomicReference<Call?>(null)
    private val _installEvents = MutableSharedFlow<UpdateInstallEvent>(
        extraBufferCapacity = 4,
        onBufferOverflow = BufferOverflow.DROP_OLDEST
    )
    val installEvents: SharedFlow<UpdateInstallEvent> = _installEvents.asSharedFlow()

    suspend fun check(force: Boolean): UpdateCheckResult {
        if (!enabled) {
            throw UpdateException("UPDATE_DISABLED", "当前构建不检查正式版本更新。")
        }
        val now = clock()
        val lastCheck = preferences.getLong(KEY_LAST_CHECK_AT, 0L)
        if (!force && now - lastCheck in 0 until CHECK_INTERVAL_MILLIS) {
            val pendingMandatory = preferences.getString(KEY_PENDING_MANDATORY_MANIFEST, null)
            if (pendingMandatory != null) {
                val update = parsePendingMandatoryAndroidUpdate(
                    pendingMandatory,
                    packageName,
                    currentVersionCode
                )
                if (update != null) {
                    return UpdateCheckResult.Available(update)
                }
                preferences.edit { remove(KEY_PENDING_MANDATORY_MANIFEST) }
            }
            return UpdateCheckResult.Skipped
        }
        val (json, update) = fetchManifestAndSelect()
        preferences.edit {
            putLong(KEY_LAST_CHECK_AT, now)
            if (update?.mandatory == true) {
                putString(KEY_PENDING_MANDATORY_MANIFEST, json)
            } else {
                remove(KEY_PENDING_MANDATORY_MANIFEST)
            }
        }
        return if (update == null) {
            UpdateCheckResult.UpToDate
        } else {
            UpdateCheckResult.Available(update)
        }
    }

    suspend fun prepareUpdate(
        update: AndroidUpdate,
        onProgress: (downloadedBytes: Long, totalBytes: Long) -> Unit
    ): File = withContext(Dispatchers.IO) {
        val directory = File(appContext.cacheDir, UPDATE_CACHE_DIRECTORY).apply { mkdirs() }
        if (!directory.isDirectory) {
            throw UpdateException("CACHE_UNAVAILABLE", "手机存储暂时不可用，无法下载更新。")
        }
        val target = File(directory, "banshao-update-${update.versionCode}.apk")
        directory.listFiles()
            ?.filter { it != target && it.name.startsWith("banshao-update-") }
            ?.forEach { it.delete() }
        if (
            target.isFile &&
            target.length() == update.sizeBytes &&
            sha256Hex(target) == update.sha256
        ) {
            try {
                verifyDownloadedApk(target, update)
            } catch (error: UpdateException) {
                target.delete()
                throw error
            }
            onProgress(update.sizeBytes, update.sizeBytes)
            return@withContext target
        }
        if (target.exists()) target.delete()

        val partial = File(directory, "${target.name}.part")
        partial.delete()
        val request = Request.Builder()
            .url(update.manifest.apkUrl)
            .header("Accept", "application/vnd.android.package-archive")
            .build()
        val call = client.newCall(request)
        activeDownloadCall.set(call)
        try {
            call.execute().use { response ->
                if (!response.isSuccessful) {
                    throw UpdateException(
                        "DOWNLOAD_HTTP",
                        "更新包下载失败（HTTP ${response.code}）。"
                    )
                }
                if (!response.request.url.isHttps) {
                    throw UpdateException("DOWNLOAD_INSECURE", "更新包地址不是安全的 HTTPS 连接。")
                }
                val contentLength = response.body.contentLength()
                if (contentLength >= 0 && contentLength != update.sizeBytes) {
                    throw UpdateException("DOWNLOAD_SIZE", "更新包大小与版本清单不一致。")
                }
                var downloaded = 0L
                var lastPercent = -1
                response.body.byteStream().use { input ->
                    FileOutputStream(partial).use { output ->
                        val buffer = ByteArray(DOWNLOAD_BUFFER_SIZE)
                        while (true) {
                            currentCoroutineContext().ensureActive()
                            val count = input.read(buffer)
                            if (count < 0) break
                            if (count == 0) continue
                            downloaded += count
                            if (downloaded > update.sizeBytes) {
                                throw UpdateException("DOWNLOAD_SIZE", "更新包大小与版本清单不一致。")
                            }
                            output.write(buffer, 0, count)
                            val percent = ((downloaded * 100) / update.sizeBytes).toInt()
                            if (percent != lastPercent) {
                                lastPercent = percent
                                onProgress(downloaded, update.sizeBytes)
                            }
                        }
                        output.fd.sync()
                    }
                }
                if (downloaded != update.sizeBytes) {
                    throw UpdateException("DOWNLOAD_INCOMPLETE", "更新包没有下载完整，请重试。")
                }
            }
            currentCoroutineContext().ensureActive()
            if (sha256Hex(partial) != update.sha256) {
                throw UpdateException("DOWNLOAD_HASH", "更新包校验失败，文件可能已损坏，请重试。")
            }
            if (!partial.renameTo(target)) {
                throw UpdateException("CACHE_WRITE", "无法保存下载完成的更新包。")
            }
            verifyDownloadedApk(target, update)
            target
        } catch (error: CancellationException) {
            partial.delete()
            throw error
        } catch (error: UpdateException) {
            partial.delete()
            if (
                error.code == "DOWNLOAD_HASH" ||
                error.code == "APP_INFO" ||
                error.code.startsWith("APK_")
            ) {
                target.delete()
            }
            throw error
        } catch (_: IOException) {
            partial.delete()
            if (call.isCanceled()) {
                currentCoroutineContext().ensureActive()
                throw UpdateException("DOWNLOAD_CANCELED", "更新下载已取消。")
            }
            throw UpdateException("DOWNLOAD_FAILED", "更新下载失败，请检查网络后重试。")
        } catch (_: SecurityException) {
            partial.delete()
            throw UpdateException("CACHE_DENIED", "无法写入应用缓存，请检查手机存储设置。")
        } finally {
            activeDownloadCall.compareAndSet(call, null)
        }
    }

    fun cancelDownload() {
        activeDownloadCall.getAndSet(null)?.cancel()
    }

    suspend fun installPrepared(update: AndroidUpdate, apkFile: File): InstallLaunchResult {
        val needsPermission = withContext(Dispatchers.IO) {
            verifyDownloadedApk(apkFile, update)
            !appContext.packageManager.canRequestPackageInstalls()
        }
        if (needsPermission) {
            try {
                withContext(Dispatchers.Main.immediate) {
                    val intent = Intent(
                        Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                        "package:$packageName".toUri()
                    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    appContext.startActivity(intent)
                }
            } catch (_: ActivityNotFoundException) {
                throw UpdateException("INSTALL_SETTINGS", "无法打开安装权限设置，请在系统设置中允许半勺安装未知应用。")
            }
            return InstallLaunchResult.PermissionRequired
        }

        return withContext(Dispatchers.IO) {
            commitInstallSession(apkFile)
        }
    }

    private fun commitInstallSession(apkFile: File): InstallLaunchResult {
        val installer = appContext.packageManager.packageInstaller
        val size = apkFile.length()
        val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL).apply {
            setAppPackageName(packageName)
            setSize(size)
        }
        val sessionId = try {
            installer.createSession(params)
        } catch (_: IOException) {
            throw UpdateException("INSTALL_SESSION", "无法创建系统安装任务，请稍后重试。")
        }
        var committed = false
        try {
            installer.openSession(sessionId).use { session ->
                FileInputStream(apkFile).use { input ->
                    session.openWrite("base.apk", 0L, size).use { output ->
                        input.copyTo(output, INSTALL_BUFFER_SIZE)
                        session.fsync(output)
                    }
                }
                val callback = Intent(appContext, UpdateInstallReceiver::class.java)
                    .setAction(UpdateInstallReceiver.ACTION_INSTALL_STATUS)
                    .putExtra(UpdateInstallReceiver.EXTRA_SESSION_ID, sessionId)
                val pendingIntent = PendingIntent.getBroadcast(
                    appContext,
                    sessionId,
                    callback,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
                )
                session.commit(pendingIntent.intentSender)
                committed = true
            }
        } catch (_: IOException) {
            throw UpdateException("INSTALL_WRITE", "无法把更新包交给系统安装器，请重试。")
        } catch (_: SecurityException) {
            throw UpdateException("INSTALL_DENIED", "系统拒绝了安装请求，请检查安装权限。")
        } finally {
            if (!committed) {
                try {
                    installer.abandonSession(sessionId)
                } catch (_: RuntimeException) {
                }
            }
        }
        return InstallLaunchResult.Started
    }

    fun reportInstallStatus(status: Int, statusMessage: String?) {
        val message = when (status) {
            PackageInstaller.STATUS_FAILURE_ABORTED,
            PackageInstaller.STATUS_FAILURE_BLOCKED -> "已经取消系统安装，可以稍后重试。"
            PackageInstaller.STATUS_FAILURE_CONFLICT -> "安装包与当前版本冲突，已停止更新。"
            PackageInstaller.STATUS_FAILURE_STORAGE -> "手机存储空间不足，无法完成更新。"
            PackageInstaller.STATUS_FAILURE_INCOMPATIBLE -> "系统无法兼容这个更新包，已停止安装。"
            PackageInstaller.STATUS_FAILURE_TIMEOUT -> "系统安装等待超时，请重试。"
            else -> statusMessage?.takeIf { it.isNotBlank() }?.let { "系统没有完成安装：$it" }
                ?: "系统安装器没有完成更新，请稍后重试。"
        }
        _installEvents.tryEmit(UpdateInstallEvent.Failed(message))
    }

    private suspend fun fetchManifestAndSelect(): Pair<String, AndroidUpdate?> {
        val urls = listOfNotNull(manifestUrl, fallbackManifestUrl).distinct()
        var firstError: UpdateException? = null
        for (url in urls) {
            try {
                val json = fetchManifest(url)
                val update = parseAndSelectAndroidUpdate(json, packageName, currentVersionCode)
                return json to update
            } catch (error: UpdateException) {
                if (firstError == null) firstError = error
            }
        }
        throw firstError ?: UpdateException("MANIFEST_URL", "更新检查地址配置无效。")
    }

    private suspend fun fetchManifest(url: String): String = withContext(Dispatchers.IO) {
        val request = Request.Builder()
            .url(url)
            .cacheControl(okhttp3.CacheControl.FORCE_NETWORK)
            .build()
        try {
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    throw UpdateException(
                        "MANIFEST_HTTP",
                        "检查更新失败（HTTP ${response.code}），请稍后重试。"
                    )
                }
                if (!response.request.url.isHttps) {
                    throw UpdateException("MANIFEST_INSECURE", "更新检查地址不是安全的 HTTPS 连接。")
                }
                val length = response.body.contentLength()
                if (length > MAX_MANIFEST_BYTES) {
                    throw UpdateException("MANIFEST_TOO_LARGE", "服务器返回的更新信息过大。")
                }
                readUtf8Limited(response.body.byteStream(), MAX_MANIFEST_BYTES)
            }
        } catch (error: UpdateException) {
            throw error
        } catch (_: IOException) {
            throw UpdateException("MANIFEST_NETWORK", "检查更新失败，请检查网络后重试。")
        } catch (_: IllegalArgumentException) {
            throw UpdateException("MANIFEST_URL", "更新检查地址配置无效。")
        }
    }

    private fun readUtf8Limited(input: java.io.InputStream, limit: Int): String {
        val output = ByteArrayOutputStream()
        val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
        var total = 0
        input.use {
            while (true) {
                val count = it.read(buffer)
                if (count < 0) break
                total += count
                if (total > limit) {
                    throw UpdateException("MANIFEST_TOO_LARGE", "服务器返回的更新信息过大。")
                }
                output.write(buffer, 0, count)
            }
        }
        return output.toByteArray().toString(Charsets.UTF_8)
    }

    private fun verifyDownloadedApk(file: File, update: AndroidUpdate) {
        if (!file.isFile) {
            throw UpdateException("APK_MISSING", "更新包不存在，请重新下载。")
        }
        val flags = PackageManager.PackageInfoFlags.of(
            PackageManager.GET_SIGNING_CERTIFICATES.toLong()
        )
        val installed = try {
            appContext.packageManager.getPackageInfo(packageName, flags)
        } catch (_: PackageManager.NameNotFoundException) {
            throw UpdateException("APP_INFO", "无法读取当前应用版本，已停止更新。")
        }
        val archive = try {
            appContext.packageManager.getPackageArchiveInfo(file.absolutePath, flags)
        } catch (_: SecurityException) {
            null
        } ?: throw UpdateException("APK_INVALID", "更新包无法解析，文件可能已损坏。")

        if (archive.packageName != packageName) {
            throw UpdateException("APK_MISMATCH", "更新包不是半勺 Android 客户端，已停止安装。")
        }
        if (archive.longVersionCode != update.versionCode) {
            throw UpdateException("APK_MISMATCH", "更新包版本与版本清单不一致，已停止安装。")
        }
        if (archive.longVersionCode <= installed.longVersionCode) {
            throw UpdateException("APK_OLDER", "这个更新包的版本并不比当前版本新。")
        }
        if (!hasCompatibleSigner(installed, archive)) {
            throw UpdateException(
                "APK_SIGNATURE",
                "更新包签名与当前应用不一致，已停止安装。请从官方地址下载正式版。"
            )
        }
    }

    private fun hasCompatibleSigner(installed: android.content.pm.PackageInfo, archive: android.content.pm.PackageInfo): Boolean {
        val current = signatureDigests(installed.signingInfo?.apkContentsSigners)
        val offered = signatureDigests(archive.signingInfo?.apkContentsSigners)
        if (current.isEmpty() || offered.isEmpty()) return false
        if (current == offered) return true
        val history = signatureDigests(archive.signingInfo?.signingCertificateHistory)
        return current.all { it in history }
    }

    private fun signatureDigests(signatures: Array<Signature>?): Set<String> =
        signatures.orEmpty().mapTo(mutableSetOf()) { signature ->
            sha256Hex(signature.toByteArray())
        }

    private companion object {
        const val CHECK_INTERVAL_MILLIS = 24 * 60 * 60 * 1000L
        const val MAX_MANIFEST_BYTES = 256 * 1024
        const val UPDATE_CACHE_DIRECTORY = "updates"
        const val DOWNLOAD_BUFFER_SIZE = 16 * 1024
        const val INSTALL_BUFFER_SIZE = 64 * 1024
        const val KEY_LAST_CHECK_AT = "last_check_at"
        const val KEY_PENDING_MANDATORY_MANIFEST = "pending_mandatory_manifest"
    }
}
