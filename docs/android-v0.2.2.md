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
| 发布提交 | 待发布后填写 |
| GitHub Release | <https://github.com/JMbaozi/banshao/releases/tag/android-v0.2.2> |
| APK | `banshao-android-v0.2.2.apk` |
| 版本 | `versionName 0.2.2` / `versionCode 5` |
| 大小 | 待发布后核对 |
| SHA-256 | 待发布后核对 |
| 最低系统 | Android 13（API 33） |
| 目标 SDK | API 37 |
| 发布证书 SHA-256 | 待发布后核对 |

## 升级说明

- 与 `v0.2.0`、`v0.2.1` 使用同一发布证书；正式版用户满足应用内升级条件。
- Preview 使用调试证书，不能覆盖正式版，仅用于开发和真机视觉验收。

## 验证范围

- 本地全量检查：后端 Ruff/mypy/pytest、前端 ESLint/TypeScript/Vitest/生产构建、Android JVM 单测、Lint、Debug 与 Release/R8 全部通过。
- Web 截图与 README 预览图已更新，涵盖 Android 首页、菜单、详情、记一笔、今晚推荐，以及 Web 首页、菜单、详情、今晚推荐。
- 魅族真机完成 Pop 主界面与官方液态玻璃底栏的点击、横向拖动、页面切换验收。
