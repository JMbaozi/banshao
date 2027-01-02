# Android 应用内更新

Android 正式版从 `0.2.0` 开始支持检查更新、下载更新包并在用户确认后覆盖安装。目标是在不依赖应用商店和 GitHub API 的前提下，让自有域名分发的正式 APK 可以持续升级。

当前正式版为 `0.2.2`（`versionCode 5`）。`0.2.0` 及以上的正式版可直接通过应用内更新升级到同发布证书、更高 `versionCode` 的新版本；`0.1.0` 不含更新器，首次升级仍需手动安装一次。

## 更新体验与边界

- App 启动时轻量检查一次，同一天最多查询一次；设置页的“检查更新”不受该频率限制。
- 发现新版本后展示版本号、更新说明和安装包大小，由用户点击“下载并更新”。
- 下载过程显示进度，可以取消；完成后依次校验文件大小、SHA-256、包名、`versionCode` 和发布证书。
- 校验通过后交给 Android `PackageInstaller`。首次使用需要允许半勺“安装未知应用”，每次安装都由系统确认页执行覆盖安装。
- 普通应用不能静默安装。只有 Device Owner、MDM 或系统签名应用可以绕过系统确认，本项目不采用这些方式。
- Debug 与 Preview 构建不检查正式更新。Preview 使用调试证书，不能覆盖正式版；正式版也只能升级到同一发布证书签名的更高 `versionCode`。
- 覆盖安装默认保留 App 数据和本地草稿，不能把“卸载后重装”作为常规升级步骤。

当前 `0.1.0` 不包含更新器，因此首次升级到包含更新器的版本仍需手动安装。后续正式版本才能使用应用内更新。

## 版本清单

正式版优先读取自有域名：

```text
https://spoon.yucol.top/downloads/android/stable.json
```

自有域名尚未部署或暂时不可用时，客户端会回退读取 GitHub Release 的最新正式版清单：

```text
https://github.com/JMbaozi/banshao/releases/latest/download/stable.json
```

GitHub Release 中的清单指向同一 Release 的 APK；自有域名部署包中的清单指向自有域名 APK。两条路径描述同一 `versionCode`、大小和 SHA-256，APK 证书校验规则完全相同。

清单位于 `deploy/openresty-spoon.*.conf` 单独声明的静态目录，不与 Web 前端构建产物混放。示例：

```json
{
  "schema_version": 1,
  "package_name": "top.yucol.banshao",
  "version_code": 3,
  "version_name": "0.2.0",
  "minimum_supported_version_code": 0,
  "apk_url": "https://spoon.yucol.top/downloads/android/banshao-android-v0.2.0.apk",
  "apk_size_bytes": 12345678,
  "apk_sha256": "64 位小写 SHA-256",
  "release_notes": ["更新内容一", "更新内容二"],
  "published_at": "2027-01-02T00:00:00Z"
}
```

Web PWA 的 Workbox 导航回退同时排除了 `/api/` 与 `/downloads/`。否则已经安装或访问过 Web 版的浏览器会由 Service Worker 把 APK 和 `stable.json` 请求拦截成 SPA 的站内 404 页面；该规则由前端构建测试覆盖。

`version_code` 是唯一的新旧比较依据，必须大于客户端当前值。`minimum_supported_version_code` 大于客户端当前值时，客户端显示不可跳过的兼容性更新提示；默认值 `0` 表示不强制。正式发布不兼容的接口变更时，通过仓库 Actions Variable `BANSHAO_ANDROID_MIN_SUPPORTED_VERSION_CODE` 设置该值。

SHA-256 用于发现下载损坏或清单与安装包不一致，不作为身份信任根。真正阻止伪造安装包的是 Android 对 APK 包名和发布证书的校验；客户端还会在交给系统前比较下载包与当前已安装应用的签名。

## 客户端结构

- `update/AndroidUpdateModels.kt`：清单模型、HTTPS 与字段约束、版本选择和摘要计算。
- `update/AndroidUpdateManager.kt`：限频检查、流式下载、证书核验、`PackageInstaller` 会话和安装结果映射。
- `update/UpdateInstallReceiver.kt`：接收系统安装状态，打开系统确认界面。
- `ui/UpdateDialog.kt` 与 `ui/SettingsScreen.kt`：全局更新提示、设置页入口、进度与重试。

检查与下载仅面向正式版构建。下载使用内存常量缓冲写入应用私有缓存，不申请外部存储权限；安装不需要 `FileProvider`。APK URL 必须为 HTTPS，清单中的包名、大小、摘要、版本号与最低支持版本均在客户端再次验证。

## 发布流程

1. 同时递增 `android/app/build.gradle.kts` 中的 `versionCode` 与 `versionName`，保证 `versionName` 与标签 `android-v<version>` 一致。
2. 在 `android/release-notes/<version>.md` 添加面向用户的更新说明；不提供时使用通用的稳定性修复文案。
3. 需要强制升级时设置 GitHub Actions Variable `BANSHAO_ANDROID_MIN_SUPPORTED_VERSION_CODE`，否则保持未设置或 `0`。
4. 推送 `android-v<version>` 标签。工作流继续验签并发布 GitHub Release，同时生成：
   - GitHub Release 中的 APK、指向该 Release APK 的 `stable.json` 和 `SHA256SUMS.txt`；
   - 名为 `android-update-site-<version>` 的 Actions Artifact，包含指向自有域名 APK 的 `stable.json` 与可部署的 `downloads/android` 目录。
5. 下载并解压该 Artifact 到服务器临时目录。先部署不可变 APK，再原子替换版本清单：

   ```bash
   APK="downloads/android/banshao-android-v<version>.apk"
   DEST="/www/sites/spoon.yucol.top/downloads/android"
   install -d -m 755 "$DEST"
   install -m 644 "$APK" "$DEST/"
   install -m 644 downloads/android/stable.json "$DEST/stable.json.next"
   mv -f "$DEST/stable.json.next" "$DEST/stable.json"
   ```

6. 确认公开地址可访问，且下载内容与 `SHA256SUMS.txt` 一致：

   ```bash
   curl -fsS https://spoon.yucol.top/downloads/android/stable.json
   curl -fL https://spoon.yucol.top/downloads/android/banshao-android-v<version>.apk -o /tmp/banshao.apk
   sha256sum /tmp/banshao.apk
   ```

版本清单必须在 APK 已完整上传后更新；不要原地替换旧版本 APK。APK 文件名包含版本号并使用一年不可变缓存，`stable.json` 使用 `no-store`。

## 验证范围

JVM 单测覆盖清单解析、版本选择、强制升级判断、无效包名/HTTP 地址/摘要/大小拒绝，以及文件摘要计算。Android 构建还会运行 Lint、R8 Release 与正式证书验签。

系统“允许安装未知应用”、系统确认页、取消、权限拒绝和最终覆盖启动依赖 Android 设备与 `PackageInstaller`，发布前必须用同一发布证书的连续两个 APK 在 Android 13 及以上真机做一次升级验收；自动化 JVM 测试不能替代这一步。
