# Android v0.2.0 发布记录

发布日期：2027-01-02

`android-v0.2.0` 是首个包含应用内更新能力的正式签名版本，继续面向 Android 14（API 34）及以上，仅通过自有渠道直接分发，不上架应用商店。

## 发布内容

- 启动时低频检查更新，设置页支持随时手动检查。
- 展示版本号、更新说明和安装包大小，支持下载进度与取消。
- 下载后校验包名、`versionCode`、文件大小、SHA-256 和发布证书，再交给 Android 系统安装器覆盖安装。
- 支持 `minimum_supported_version_code` 兼容性更新；强制更新状态会跨进程重启保留。
- 自有域名更新清单不可用时回退 GitHub Release 清单。
- Debug 与 Preview 构建不检查正式版更新。

## 正式产物

| 项目 | 值 |
| --- | --- |
| Git 标签 | `android-v0.2.0` |
| 发布提交 | `5195aa299734fc8fa71066770b4e171aad02e938` |
| GitHub Release | <https://github.com/JMbaozi/banshao/releases/tag/android-v0.2.0> |
| APK | `banshao-android-v0.2.0.apk` |
| 版本 | `versionName 0.2.0` / `versionCode 3` |
| 大小 | `2,828,211` 字节 |
| SHA-256 | `8b0b398a1feb97c1c38d5cc8d4dbde8881b55df658fc8696934e63f6202d0bf8` |
| 最低系统 | Android 14（API 34） |
| 目标 SDK | API 37 |
| 发布证书 SHA-256 | `df47884278bd94d4b37b6059b59796fde26f19dfc447c736675eacf369fd6778` |

发布证书与 `v0.1.0` 相同，后续正式版继续沿用该证书即可覆盖升级并保留 App 数据。APK 使用 APK Signature Scheme v2 签名，`apksigner` 验签通过。

## 自动发布结果

GitHub Actions 工作流 [Android Release](https://github.com/JMbaozi/banshao/actions/runs/53250580333) 全部步骤成功，生成：

- GitHub Release 中的 APK、`SHA256SUMS.txt` 和指向 GitHub APK 的 `stable.json`；
- 名为 `android-update-site-0.2.0` 的部署产物，包含指向自有域名 APK 的 `stable.json` 和同版本 APK。

已独立复核 APK 实际 SHA-256、大小、版本号、清单字段、`releases/latest` 指向和发布证书，结果与上表一致。

## 更新渠道状态

`0.2.0` 客户端优先读取 `https://spoon.yucol.top/downloads/android/stable.json`。自有域名的 APK 与更新清单已经部署，公网核验结果如下：

- `stable.json` 返回 `200`、`application/json` 和 `Cache-Control: no-store`；
- 清单中的 APK 地址指向自有域名，版本 `0.2.0`、`versionCode 3`、大小 `2,828,211` 字节、SHA-256 与 GitHub Release 完全一致；
- APK 返回 `200`、`application/vnd.android.package-archive` 和一年不可变缓存头；
- 从自有域名重新下载的 APK 已独立核对 SHA-256；
- Web 登录页已切换到新版，Android 下载入口与 `v0.2.0` 标记均已生效。

GitHub Release 的 `stable.json` 仍保留为回退清单。自有域名清单暂时不可用或内容无效时，客户端会自动读取：

```text
https://github.com/JMbaozi/banshao/releases/latest/download/stable.json
```

后续版本继续按照 [Android 应用内更新](android-in-app-update.md) 先上传不可变 APK、再原子替换清单；GitHub Release 回退清单作为自有域名异常时的备用通道保留。

## 升级说明

`v0.1.0` 不包含更新器，因此用户需要先手动安装一次 `v0.2.0`。从 `v0.2.0` 起，后续同证书、更高 `versionCode` 的正式版本可以在 App 内下载并由系统确认覆盖安装。

自动化验证覆盖清单解析、版本选择、强制更新恢复、哈希计算、Lint、R8 Debug/Preview/Release 构建和正式 APK 验签。系统“安装未知应用”授权、安装确认、取消与最终覆盖启动仍需在同一台 Android 14+ 真机上完成一次人工验收。
