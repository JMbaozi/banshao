# Android v0.2.1 发布记录

发布日期：2027-01-02

`android-v0.2.1` 是正式签名版本，最低系统要求由 Android 14（API 34）降至 Android 13（API 33），支持 Android 13 及以上设备，仅通过自有渠道直接分发，不上架应用商店。

## 发布内容

- `app` 与 `core:designsystem` 的 `minSdk` 均降至 33，目标 SDK 保持 37。
- 版本更新为 `versionName 0.2.1` / `versionCode 4`。
- 保持应用内更新、玻璃视觉、认证与现有业务功能不变。
- 同一发布证书、更高 `versionCode`，Android 14 及以上的 `0.2.0` 正式版满足应用内升级条件。
- Android 13 设备无法安装 `0.2.0`，需直接安装 `0.2.1`。

## 正式产物

| 项目 | 值 |
| --- | --- |
| Git 标签 | `android-v0.2.1` |
| 发布提交 | `2eb562ace376eda97b290fd31aa96be7bd4f431b` |
| GitHub Release | <https://github.com/JMbaozi/banshao/releases/tag/android-v0.2.1> |
| APK | `banshao-android-v0.2.1.apk` |
| 版本 | `versionName 0.2.1` / `versionCode 4` |
| 大小 | `2,844,599` 字节 |
| SHA-256 | `ff749b3753ab70e65a53d52780a3757ea2ff28ccbf409a1fdf68426b1a73f45f` |
| 最低系统 | Android 13（API 33） |
| 目标 SDK | API 37 |
| 发布证书 SHA-256 | `df47884278bd94d4b37b6059b59796fde26f19dfc447c736675eacf369fd6778` |

发布证书与 `v0.1.0`、`v0.2.0` 相同。APK 使用 APK Signature Scheme v2 签名，`apksigner` 验签通过；`aapt2` 核验包名、版本、最低 SDK、目标 SDK 与上表一致。

## 自动发布结果

GitHub Actions 工作流 [Android Release](https://github.com/JMbaozi/banshao/actions/runs/53256228599) 全部步骤成功，生成：

- GitHub Release 中的 APK、`SHA256SUMS.txt` 和指向 GitHub APK 的 `stable.json`；
- 名为 `android-update-site-0.2.1` 的部署产物，包含指向自有域名 APK 的 `stable.json` 和同版本 APK。

已独立复核 Release 中的 APK 实际 SHA-256、大小、版本号、清单字段、`releases/latest` 指向和发布证书，结果与上表一致。

## 更新渠道状态

`0.2.1` 客户端优先读取 `https://spoon.yucol.top/downloads/android/stable.json`。自有域名的 APK 与更新清单已经部署，公网核验结果如下：

- `stable.json` 返回 `200`、`application/json` 和 `Cache-Control: no-store`；
- 清单中的 APK 地址指向自有域名，版本 `0.2.1`、`versionCode 4`、大小 `2,844,599` 字节、SHA-256 与 GitHub Release 完全一致；
- APK 返回 `200`、`application/vnd.android.package-archive` 和一年不可变缓存头；
- 从自有域名重新下载的 APK 已独立核对 SHA-256；
- Web 登录页已切换到 `v0.2.1`，显示 Android 13 及以上，公网入口与新版资源已核验生效。

GitHub Release 的 `stable.json` 保留为回退清单。自有域名清单暂时不可用或内容无效时，客户端会自动读取：

```text
https://github.com/JMbaozi/banshao/releases/latest/download/stable.json
```

## 验证范围

- 本地 Gradle 完成 JVM 单测、Lint、Debug、Preview 与 Release/R8 构建，全部成功。
- 魅族 17 Pro（Android 13 / Flyme 10.5）已安装并冷启动 `0.2.1` 调试包，首屏、布局与玻璃效果正常，无崩溃日志。
- 正式签名包完成签名、版本、SDK 与摘要核验，并从 GitHub Release 和自有域名分别下载比对。
- 前端 ESLint、TypeScript、11 项 Vitest 测试与生产构建通过。
