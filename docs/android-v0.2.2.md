# Android v0.2.2 发布记录

发布日期：2027-01-02

`android-v0.2.2` 是正式签名版本，支持 Android 13（API 33）及以上设备，仅通过自有渠道直接分发，不上架应用商店。

## 发布内容

- 版本更新为 `versionName 0.2.2` / `versionCode 5`。
- 主界面切换到 Pop 撞色设计语言：纯白场、粗圆黑字、六色平涂卡片、26dp 圆角、黑胶囊主按钮与统一顶部/底部层次。
- 底部功能栏按 `Kyant0/AndroidLiquidGlass` 官方 `LiquidBottomTabs` 示例重做：64/56dp 浮空 Capsule、`vibrancy + blur(8dp) + lens(24dp)`、可点击/横向拖动的折射高亮胶囊与统一蓝色 accent。
- “记一笔”不再使用特殊纯红圆钮，四个入口统一为黑色线性图标。
- 重新设计极简半勺 SVG 品牌标，并同步替换 Android 启动图标、启动页、登录页与首页品牌标。
- 首页移除“刷新首页”文字，点击底栏“首页”即可刷新。
- 保留账号空间、菜单、版本时间线、照片、草稿、双人试吃、今晚推荐、烹饪记录与应用内更新等完整能力。

## 正式产物

| 项目 | 值 |
| --- | --- |
| Git 标签 | `android-v0.2.2` |
| 发布提交 | `92cfcc60441c9c2a1706530351031bff73a999de` |
| GitHub Release | <https://github.com/JMbaozi/banshao/releases/tag/android-v0.2.2> |
| APK | `banshao-android-v0.2.2.apk` |
| 版本 | `versionName 0.2.2` / `versionCode 5` |
| 大小 | `2,886,367` 字节 |
| SHA-256 | `4b48b2039f610272a8c78399d90e32f0fbe1f56106fd76cef0c17431363fe96b` |
| 最低系统 | Android 13（API 33） |
| 目标 SDK | API 37 |
| 发布证书 SHA-256 | `df47884278bd94d4b37b6059b59796fde26f19dfc447c736675eacf369fd6778` |

发布证书与 `v0.1.0`、`v0.2.0`、`v0.2.1` 相同。APK 使用 APK Signature Scheme v2 签名，`apksigner` 验签通过；`aapt2` 核验包名、版本、最低 SDK 与目标 SDK 与上表一致。

## 自动发布结果

GitHub Actions 工作流 [Android Release](https://github.com/JMbaozi/banshao/actions/runs/53298959833) 全部步骤成功，生成：

- GitHub Release 中的 APK、`SHA256SUMS.txt` 和指向 GitHub APK 的 `stable.json`；
- 名为 `android-update-site-0.2.2` 的 Actions Artifact，包含指向自有域名 APK 的 `stable.json` 和同版本 APK。

已独立复核 Release APK 的版本、最低/目标 SDK、SHA-256、大小与 v2 发布证书，结果与上表一致；`minimum_supported_version_code` 为 `0`，本次不是强制更新。

## 更新渠道状态

`0.2.2` 客户端优先读取 `https://spoon.yucol.top/downloads/android/stable.json`。自有域名的 APK 与更新清单已经部署，公网核验结果如下：

- `stable.json` 返回 `200`、`application/json` 和 `Cache-Control: no-store`；
- 清单中的 APK 地址指向自有域名，版本 `0.2.2`、`versionCode 5`、大小 `2,886,367` 字节、SHA-256 与 GitHub Release 完全一致；
- APK 返回 `200`、`application/vnd.android.package-archive` 和一年不可变缓存头；
- 从自有域名重新下载的 APK 已独立核对 SHA-256；
- GitHub Release 的 `stable.json` 保留为回退清单，版本、大小和摘要与自有域名清单一致；
- Web 生产入口已切换到包含 v0.2.2 下载地址的新资源，登录页下载按钮与 `v0.2.2` 标记已在浏览器中核验生效。

## 验证范围

- 本地全量检查通过：后端 Ruff、mypy、16 项 pytest，前端 ESLint、TypeScript、13 项 Vitest、生产构建，Android JVM 单测、Lint、Debug 与 Release/R8 构建。
- 本地 Release 产物通过 `aapt2` 核验为 `versionName 0.2.2 / versionCode 5 / minSdk 33 / targetSdk 37`。
- GitHub Actions 正式签名包完成 v2 验签、包名、版本、SDK、摘要与证书核验。
- 魅族真机完成发布前最终 preview 代码的 Pop 主界面与官方 AndroidLiquidGlass 底栏验收，覆盖点击、横向拖动与页面切换。
- README 已更新 Android 与 Web 的真实界面截图，截图资源经 WebP 压缩后存于 `docs/screenshots/`。

## 升级说明

- 与 `v0.2.0`、`v0.2.1` 使用同一发布证书；正式版用户满足应用内升级条件。
- Preview 使用调试证书，不能覆盖正式版，仅用于开发和真机视觉验收。
