# 半勺（Banshao）

两个人的自创菜单：把每次自创、改良、翻车与重做都留下来，形成一份只属于两个人的私房菜单。

当前仓库已经从纯设计稿推进到**可运行的核心产品切片**。设计基线见 [产品与系统设计文档 v0.2](docs/design/banshao-design.md)，原生客户端方案见 [Android 客户端与后端适配设计 v0.2.2](docs/design/banshao-android-design.md)。

线上地址：<https://spoon.yucol.top>

## 界面预览

### Android

<p>
  <img src="docs/screenshots/app-home.webp" width="170" alt="Android 首页" />
  <img src="docs/screenshots/app-menu.webp" width="170" alt="Android 菜单" />
  <img src="docs/screenshots/app-dish.webp" width="170" alt="Android 菜品详情" />
  <img src="docs/screenshots/app-create.webp" width="170" alt="Android 记一笔" />
  <img src="docs/screenshots/app-tonight.webp" width="170" alt="Android 今晚推荐" />
</p>

### Web

<p>
  <img src="docs/screenshots/web-home.webp" width="300" alt="Web 首页" />
  <img src="docs/screenshots/web-menu.webp" width="300" alt="Web 菜单" />
  <img src="docs/screenshots/web-dish.webp" width="300" alt="Web 菜品详情" />
  <img src="docs/screenshots/web-tonight.webp" width="300" alt="Web 今晚推荐" />
</p>

## 现在可以做什么

- 邮箱注册、登录、退出、保持会话；HttpOnly + SameSite Cookie，密码使用 Argon2id。
- 创建空间、生成一次性邀请、第二位成员加入、多空间切换、改名、离开或删除空间。
- 快速记菜并创建 v1，也可以先建无版本的「待复刻」占位菜。
- 基于任意版本创建 v2/v3…，旧版本不覆盖；版本号、当前版本与乐观锁均按设计规则执行。
- 招牌状态约束与自动降级；失败版本进入「翻车博物馆」，不会被当成菜品状态。
- 两位成员分别打分、选择是否愿意再做并写备注，不做平均、不互相覆盖。
- 图片上传、EXIF 转正、WebP 压缩、缩略图与鉴权访问。
- 首页概览、菜单搜索/筛选/排序、加权「今晚吃什么」、换一批、烹饪记录与最近做过。
- 响应式纸张感界面、移动端底部导航、PWA manifest 与离线应用壳。
- Alembic 首版迁移、统一 problem+json 错误、请求 ID、健康检查与基础安全响应头。
- 1Panel OpenResty 静态前端 + 回环地址后端容器、自动续期 HTTPS 与每日完整性备份。
- Android 原生客户端功能完整版：Kotlin、Compose 与 Pop 撞色界面（纯白场、六色平涂、粗圆黑字与黑胶囊），覆盖账号与空间、首页、菜单筛选与翻车博物馆、菜品详情与版本时间线、完整版本编辑、照片上传、本地草稿、双人独立试吃、今晚推荐和烹饪记录；品牌标见 [半勺 SVG](docs/brand/banshao-mark.svg)。
- Android 正式版应用内更新：启动与设置页检查版本、自有域名下载、摘要与签名核验、系统安装器覆盖安装。

## 本机环境

环境已直接配置完成：

| 工具 | 版本 / 位置 | 说明 |
| --- | --- | --- |
| Python | 3.12.10，用户级安装 | 后端虚拟环境在 `.venv/` |
| Node.js | 24.24.0 | 使用本机已有运行时 |
| pnpm | 11.25.0 | 依赖已安装并生成 `frontend/pnpm-lock.yaml` |
| PyPI | 清华镜像 | 写入用户 pip 配置及 `.venv/pip.ini` |
| npm | npmmirror | 写入 `.npmrc` 与 `frontend/.npmrc` |

本地开发配置在 `.env`（已被 Git 忽略）；模板是 `.env.example`。不要提交数据库、上传目录或真实环境密钥。

需要重建环境时运行：

```powershell
.\scripts\setup.ps1
```

## 启动开发环境

先在一个终端启动 API：

```powershell
cd backend
..\.venv\Scripts\python.exe -m uvicorn app.main:app --reload --host 127.0.0.1 --port 8000
```

开发环境首次启动会自动建表；也可以显式执行迁移：

```powershell
cd backend
..\.venv\Scripts\python.exe -m alembic upgrade head
```

再开一个终端启动前端：

```powershell
pnpm --dir frontend dev --host 127.0.0.1
```

打开 <http://localhost:5173>。开发 API 文档位于 <http://127.0.0.1:8000/api/v1/docs>，健康检查位于 <http://127.0.0.1:8000/api/v1/health>。

开发数据默认写入仓库根目录的 `data/banshao.db` 与 `data/uploads/`，两者都在 `.gitignore` 中。

## Android 原生开发

Android 工具链独立安装在用户目录，不提交到仓库。重新配置可运行：

```powershell
.\scripts\setup-android.ps1
```

当前固定 JDK 17、Kotlin 2.5.0、AGP 9.5.3、Compose 1.13.0、Backdrop 2.0.2 + kyant-shapes 1.2.0（仅底部液态玻璃栏）、`minSdk 33 / compileSdk 37 / targetSdk 37`。JDK 使用华为云镜像，Android 命令行工具和 Gradle 使用腾讯云镜像，Maven 依赖优先使用阿里云镜像。

```powershell
cd android
.\gradlew.bat :app:testDebugUnitTest :app:lintDebug :app:assembleDebug :app:assembleRelease
```

`preview` 构建用于开发验证，使用 Android 调试证书签名，输出在 `android/app/build/outputs/apk/preview/app-preview.apk`。正式包由 `android-v*` 标签触发 GitHub Actions：工作流恢复受保护的签名材料、构建 `release` APK、使用 `apksigner` 验签并发布 GitHub Release。签名密钥与口令只保存在仓库外的受保护位置及 GitHub Encrypted Secrets 中，不进入 Git。

当前正式版为 [Android v0.2.2](https://github.com/JMbaozi/banshao/releases/tag/android-v0.2.2)，已发布到 GitHub Releases 和自有站点，可通过 Web 登录页或 `https://spoon.yucol.top/downloads/android/` 下载。`android-v0.2.2` 带来 Pop 撞色主界面、全新半勺品牌标与官方 AndroidLiquidGlass 液态玻璃底栏。`android-v0.1.0` 是首个功能完整且使用正式发布证书签名的版本，`android-v0.2.0` 首次加入应用内更新。Android 默认连接 `https://spoon.yucol.top/api/v1/`，使用 App 专用 Bearer Token，不共享 Web Cookie。生产环境已有真实数据，联调不得运行清库或破坏性测试。

Android JVM 契约测试默认使用本地 Mock 响应；设置 `BANSHAO_INTEGRATION_BASE_URL` 后，会额外对一个隔离的后端执行注册、空间、图片、菜品、版本、试吃、烹饪、筛选、今晚与账号设置的完整原生接口流程。

逐项功能对照、验收范围与签名说明见 [Android v0.1.0 功能对齐与发布记录](docs/android-v0.1.0.md)。

Android `0.2.2` 是当前正式版，最低系统保持 Android 13（API 33），并保留应用内更新。更新清单优先读取自有域名，自有域名暂不可用时回退到 GitHub Release；发布校验值与渠道状态见 [Android v0.2.2 发布记录](docs/android-v0.2.2.md)，实现与后续发布方式见 [Android 应用内更新](docs/android-in-app-update.md)。普通 App 不能静默覆盖安装，最后一步由用户在 Android 系统安装界面确认。

## 验证

一条命令执行后端 Ruff、mypy、pytest，以及前端 ESLint、TypeScript、Vitest 和生产构建：

```powershell
.\scripts\check.ps1
```

浏览器端到端测试使用本机 Chrome，不需要另外下载浏览器：

```powershell
pnpm --dir frontend e2e
```

E2E 覆盖双人邀请与独立试吃、版本演化与翻车博物馆、今晚决策与烹饪记录，以及 390px 移动端横向溢出检查。

## 目录

```text
backend/
  app/
    api/v1/       HTTP 路由、认证依赖
    core/         配置、Argon2 会话安全、统一错误
    db/           SQLite 连接、PRAGMA、事务辅助
    models/       SQLAlchemy 2 数据模型
    schemas/      Pydantic 请求契约
    services/     领域规则、序列化、媒体处理与推荐
  alembic/        首版完整 P0 schema 与迁移环境
  tests/          接口、业务规则与迁移测试
frontend/
  src/app/        路由、认证上下文、Toast、响应式布局
  src/pages/      全部核心页面
  src/components/ 品牌、按钮、徽章、评分、弹窗与菜品卡片
  src/features/   版本表单、图片上传与草稿基础组件
  src/lib/        API client、DTO 类型与安全 returnTo
  tests/e2e/      Playwright 验收流程
scripts/          Windows 环境初始化与完整检查脚本
docs/design/      产品与系统设计基线
```

## 当前阶段与后续

Web 端已交付 **M0 工程底座 + M1 核心闭环 + M2 主要体验**；Android `v0.1.0` 已对齐当前 Web 的用户功能，并完成正式证书签名发布。当前正式版 Android `0.2.2` 支持 Android 13 及以上，已发布到 GitHub Releases 和自有站点，尚未上架应用商店。

以下仍属于后续加固项，不应把当前版本误称为“生产验收完成”：

- 独立 CLI 的 24 小时孤儿媒体/过期会话清理任务与备份共享锁。
- 备份到 ECS 之外私有存储的异地同步；当前每日备份已落盘本机，但尚未配置异地副本。
- 登录/注册限流的持久化或生产级实现。
- 409 冲突专用弹窗（当前会明确提示且绝不覆盖，但交互仍是 Toast）、完整的版本草稿冲突恢复体验。
- 由 OpenAPI 自动生成并校验 TypeScript 类型；当前 DTO 为手工对齐并已有 E2E 覆盖。
- 100% P0 边界用例与弱网、iOS Safari/Android Chrome 多真机验收。
- Android 的平台增强项仍按原设计留在后续阶段：App Links、通知与推送、桌面快捷方式、生物识别应用锁、离线写入队列和商店上架材料。

生产部署目录、更新方式、备份恢复步骤见 [deploy/README.md](deploy/README.md)。
