# 半勺 Android 原生客户端与后端适配设计

> 版本：v0.2.1（Android 13 与 Liquid Glass 基线修订稿）
>
> 更新日期：2026-12-20
>
> 目标平台：Android 原生，Kotlin + Jetpack Compose + Backdrop Liquid Glass
>
> 线上 API：`https://spoon.yucol.top/api/v1`
>
> 关联基线：[产品与系统设计文档 v0.2](banshao-design.md)
>
> **v0.2.2 更新说明**：Android 主界面已切换到 [Pop 撞色界面](banshao-pop-ui.md)，底部功能栏按 `Kyant0/AndroidLiquidGlass` 官方 `LiquidBottomTabs` 示例重做。下方关于 Liquid Glass、Backdrop 与 GlassSurface 的内容作为设计与还原依据保留。

## 0. 文档结论

Android App 不应复制一套后端，也不应长期通过 WebView/Cookie 模拟网页登录。推荐方案是：

1. **业务能力共用**：空间、菜品、版本、试吃、媒体、烹饪记录、今晚推荐等继续使用现有 `/api/v1` 接口与同一份 SQLite 数据。
2. **客户端原生**：采用 Kotlin、Jetpack Compose、Coroutines/Flow、Room、OkHttp、Kotlinx Serialization，单 Activity、多模块、单向数据流。
3. **认证分轨**：Web/PWA 保持 `HttpOnly; Secure; SameSite=Lax` 会话 Cookie；Android 使用短期 Access Token + 可轮换 Refresh Token，服务端只保存令牌哈希。
4. **离线以草稿为主**：可离线查看最近菜单、编辑未提交草稿；默认不自动重放已提交的写请求，避免重复创建版本或烹饪记录。
5. **渐进交付**：先完成账号、空间、菜单、记一笔、版本、试吃和今晚决策，再增加原生推送、桌面组件、生物识别解锁等增强项。
6. **推送不能只假设 FCM**：中国大陆发行的 Android 设备可能没有稳定 Google Play 服务，FCM 只能作为国际版基线；国内渠道需要厂商推送或合规聚合方案。

本文件把现有 Android 原生客户端列为 Web/PWA 之后的独立产品阶段，不改变 v0.2 中“第一版 Web MVP 不做原生 App”的历史决策。

### 0.1 已确定的技术基线

| 决策 | 结论 |
| --- | --- |
| 首发系统范围 | Android 13 / API 33 及以上；`minSdk 33` |
| 编译与目标 SDK | `compileSdk 37`、`targetSdk 37`，不把 `targetSdk` 降成 34 |
| 构建工具链 | Kotlin 2.5.0、AGP 9.5.3、Compose Multiplatform 1.13.0 兼容基线，Gradle Wrapper 固定 |
| Liquid Glass | `io.github.kyant0:backdrop:2.0.2`，通过自有 `GlassSurface` 组件隔离 |
| 完整特效范围 | 所有 Android 13+ 设备都具备 AGSL Runtime Shader 能力，但须按性能、省电和无障碍偏好降级 |
| 代码仓库 | `android/` 置于当前 Banshao Monorepo，不新开仓库，不使用 Git Submodule |
| 认证 | Web 保持 Cookie；Android 使用独立的短期 Access Token + 轮换 Refresh Token |
| 离线 | MVP 仅离线草稿和只读缓存；不在没有幂等键时自动重放写请求 |

---

## 1. 目标、边界与产品原则

### 1.1 目标

- 两位成员能够在手机上快速记录一次烹饪实验，通常 30 秒内完成最少字段。
- 原生体验优于移动网页：相机/相册、系统分享、通知、深链、返回手势、离线草稿、应用图标与桌面入口。
- 与 Web 实时共享同一空间数据，不存在“网页版菜单”和“App 版菜单”分叉。
- 不牺牲私密性。未加入空间的人不能通过缓存、媒体 URL、通知预览或日志获得内容。
- 支持弱网和厨房场景：手湿、屏幕小、短时断网、频繁切换前后台。

### 1.2 非目标

- 不做公开菜谱社区、关注、评论、排行榜。
- 不做实时多人协同编辑；继续使用 `revision` 乐观锁。
- 不做完整离线写入同步引擎。首版不承诺在飞机模式下提交新菜品、版本或评分。
- 不做平板专属布局、Wear OS、Android TV。
- 不从客户端直接访问数据库、对象存储或备份。
- 不在 App 内嵌服务器地址、Gradle 签名口令、推送服务密钥或数据库凭据。

### 1.3 原生体验优先级

| 优先级 | 能力 | 原因 |
| --- | --- | --- |
| P0 | 登录注册、空间切换、邀请深链 | 没有账号和空间无法进入核心闭环 |
| P0 | 首页、菜单、详情、版本时间线 | 与 Web 对齐的核心浏览能力 |
| P0 | 记一笔、相册/相机、版本编辑 | 最高频的移动端价值 |
| P0 | 双人独立试吃、我做好了 | 完成核心数据闭环 |
| P0 | 今晚吃什么、换一批、就它了 | 首页之外的决策入口 |
| P0 | 本地草稿、基础离线缓存、错误恢复 | 厨房弱网与输入中断场景 |
| P1 | App Links、通知、应用内更新提示 | 原生留存与回流 |
| P1 | 生物识别解锁、桌面快捷方式、小组件 | 提升私密性和便利性 |
| P1 | 分享邀请、系统分享成品图、购物清单 | 原生系统能力延伸 |
| P2 | 语音记一笔、烹饪模式、离线同步 | 复杂度和隐私成本更高 |

---

## 2. Android 功能范围

### 2.1 Android MVP（A0，对应 Web 核心闭环）

**账号与空间**

- 邮箱注册、登录、退出、刷新会话。
- 启动恢复登录、Token 过期静默刷新。
- 创建空间、输入邀请码/邀请链接、接受邀请。
- 多空间列表、切换、记住本机当前空间。
- 查看和修改昵称、修改密码、退出登录。
- 创建/重命名/离开/删除空间；危险操作二次确认。

**首页与菜单**

- 首页概览：今晚吃什么、正在实验、待复刻、最近做过。
- 菜单搜索、状态筛选、设备筛选、耗时筛选、排序、分页加载。
- 翻车博物馆。
- 菜品详情、版本时间线、历史版本切换、设为当前。
- 双人评分分别展示，不平均。

**记一笔与版本**

- 快速创建带 v1 的菜品；高级字段按区折叠。
- 创建无版本的「待复刻」占位菜。
- 相机拍照或系统照片选择器选择最多 6 张图片。
- 上传进度、失败重试、移除图片、提交时上传中禁用保存。
- 基于任意版本创建新版本；只改「这次改了什么」也能保存。
- 编辑版本、结果、食材、步骤、设备参数。
- 本地自动保存版本草稿；提交成功后清理。
- 对版本进行当前用户试吃；乐观更新，失败回滚。
- 记录一次「我做好了」。

**首页决策**

- 按设备、耗时、是否包含实验菜筛选今晚候选。
- 换一批时尽量排除本轮已经展示过的菜。
- 「就它了」进入指定版本的详情页。
- 没有候选时给出放宽筛选或先记一版的引导。

### 2.2 Android P1

- App Links：邀请链接、菜品详情、今晚吃什么直接打开 App。
- 本地通知与推送：今晚提醒、伴侣新增菜品/版本/试吃提醒。
- Android 桌面快捷方式：记一笔、今晚吃什么。
- 生物识别解锁或应用锁，仅保护本机重新进入，不替代服务端鉴权。
- 系统分享邀请链接和成品图。
- 购物清单勾选、复制。
- 版本差异视图。
- 简洁桌面小组件，只展示空间名和今晚入口，不展示敏感菜名。

### 2.3 Android P2

- 完整烹饪模式：大字号、逐步勾选、屏幕常亮、计时器。
- 离线写入队列与幂等同步。
- JSON/ZIP 导出到系统文件选择器。
- 语音快速记录、语音播报步骤。
- 多语言；首版只交付简体中文，文案全部进入资源文件。

---

## 3. 信息架构与导航

### 3.1 底部导航

延续 Web 的四项信息架构：

1. **首页**：空间切换、情侣/成员状态、今晚入口、最近动态。
2. **菜单**：搜索筛选、菜品网格/列表、翻车博物馆入口。
3. **记一笔**：中间主按钮，进入快速记录。
4. **我们**：空间、成员、邀请、账号、设置。

「今晚吃什么」是首页主卡片，也接收通知和深链跳转。

### 3.2 页面/路由

| 路由 | 页面 | 认证/空间要求 |
| --- | --- | --- |
| `login` | 登录 | 未登录 |
| `register` | 注册 | 未登录 |
| `onboarding` | 创建/加入空间 | 已登录无空间 |
| `invite/{token}` | 接受邀请 | 可先登录再继续 |
| `home` | 首页 | 已登录且有空间 |
| `menu?view=...` | 菜单/翻车博物馆 | 已登录且有空间 |
| `tonight` | 今晚吃什么 | 已登录且有空间 |
| `dish/create` | 记一笔 | 已登录且有空间 |
| `dish/{dishId}?versionId=...` | 菜品详情 | 成员 |
| `version/edit?dishId=...&versionId=...` | 编辑版本 | 成员 |
| `version/new?dishId=...&fromVersionId=...` | 新版本 | 成员 |
| `settings/space` | 空间与邀请 | 成员/owner 区分操作 |
| `settings/account` | 账号设置 | 已登录 |

Compose Navigation 使用类型安全路由；`dishId`、`versionId`、`spaceId` 是唯一业务标识，不用列表下标或数据库自增 ID。

### 3.3 启动与返回

- 启动页只做短暂品牌展示，同时恢复本地会话和缓存；不做固定 2 秒广告式等待。
- 未登录访问受保护深链：保存经过校验的站内路由，登录后继续。
- 已登录无空间：进入 onboarding；邀请深链例外。
- 切换空间：清空旧空间页面返回栈以及依赖旧空间的选择状态，重新进入首页。
- 支持系统预测返回手势；有未保存草稿时返回先弹确认，不直接丢弃。
- 进程被系统回收后，通过 `SavedStateHandle` 恢复输入焦点以外的最小导航状态；长表单主要依赖草稿。

### 3.4 深链

正式域名：

```text
https://spoon.yucol.top/invite/{token}
https://spoon.yucol.top/dishes/{dishId}
https://spoon.yucol.top/tonight
```

使用 Android App Links（`autoVerify=true`）。1Panel OpenResty 在站点根目录提供：

```text
/.well-known/assetlinks.json
```

其中绑定 release 签名证书的 SHA-256 和包名。Play App Signing 场景需使用 Google Play 提供的应用签名证书指纹，而不是只填上传证书。调试构建使用不同包名或单独指纹，避免把 debug key 写进生产声明。

未安装 App 时链接继续落到 Web 站；安装但不支持该版本时出现系统选择器或浏览器兜底。自定义 scheme `banshao://` 只用于内部测试，不作为正式分享链接。

---

## 4. 总体架构

```mermaid
flowchart LR
    UI[Compose Screens] --> VM[ViewModel / UI State]
    VM --> UC[Use Cases]
    UC --> REPO[Repositories]
    REPO --> API[Retrofit + OkHttp]
    REPO --> ROOM[Room Cache]
    REPO --> DS[DataStore Drafts / Preferences]
    API --> AUTH[Token Authenticator / Keystore]
    API --> BACKEND[Banshao FastAPI /api/v1]
    WORK[WorkManager Uploads] --> REPO
    FCM[Push Provider] --> DEEP[Deep Link Router]
    BACKEND --> DB[(SQLite)]
    BACKEND --> FS[(Uploads)]
```

### 4.1 分层职责

- **UI**：只渲染不可变 `UiState` 并发送用户事件；不直接调用网络或访问 Room。
- **ViewModel**：组合 Flow、处理生命周期、产生一次性效果（Toast、导航、权限请求）。
- **UseCase**：跨仓库业务动作，例如「创建菜品并上传图片」「切换当前空间」「刷新令牌并重试」。
- **Repository**：协调远端、本地缓存、离线草稿和冲突；向 UI 暴露领域模型，不暴露 DTO 或数据库 Entity。
- **Remote DataSource**：HTTP、序列化、错误映射、鉴权刷新。
- **Local DataSource**：Room、DataStore、草稿与媒体本地 URI。
- **Core**：设计系统、网络、数据库、鉴权、媒体、分析、通用结果类型。

### 4.2 推荐模块

```text
android/
  app/
  build-logic/                  # convention plugins，统一 Compose/Hilt/测试配置
  core/
    model/                      # 领域模型与纯 Kotlin 类型
    network/                    # API、DTO、拦截器、OpenAPI 生成类型
    database/                   # Room、DAO、迁移
    datastore/                  # 偏好、加密 Token、草稿元数据
    designsystem/               # Theme、Token、通用组件、图标
    ui/                         # 通用状态容器、错误/空态、格式化
    media/                      # Coil、相机、压缩、上传队列
    auth/                       # TokenManager、Authenticator、会话仓库
    common/                     # Dispatcher、时间、Result、日志脱敏
  feature/
    auth/
    onboarding/
    spaces/
    home/
    menu/
    dish/
    version/
    tasting/
    tonight/
    settings/
  sync/                         # P1 WorkManager 与离线同步
  benchmark/                    # Macrobenchmark / Baseline Profile
```

首轮可按 feature 模块数量控制成本，但 `core:model/network/database/auth` 从一开始独立，避免后期把认证和数据库逻辑从单体页面中拆出。

---

## 5. Android 技术选型

### 5.1 基础工具链

| 类别 | 推荐 | 说明 |
| --- | --- | --- |
| 语言 | Kotlin **2.5.0** | 与 Backdrop 当前参考工程一致；协程、Flow、Serialization |
| UI | Jetpack Compose + Material 3 | 单 Activity、声明式 UI；自定义品牌 Token |
| 视觉特效 | Backdrop **2.0.2** | Liquid Glass/AGSL；业务页面不直接依赖库 API |
| 构建插件 | Android Gradle Plugin **9.5.3** | 与参考工程的构建 DSL 对齐 |
| Compose 兼容基线 | Compose Multiplatform **1.13.0** | Backdrop 为 KMP 制品；App 仍只发布 Android，不建设 iOS 共享模块 |
| 构建方式 | Gradle Kotlin DSL + Version Catalog | `libs.versions.toml` 集中版本，Gradle Wrapper 校验发行包 |
| SDK | `minSdk 33`、`compileSdk 37`、`targetSdk 37` | 仅 Android 13+；所有目标设备均支持完整 Runtime Shader |
| 构建工具 | Build Tools 37.x | 与 `compileSdk 37` 对齐，使用 AGP 默认或明确锁定版本 |
| JDK | AGP 9.5.3 支持的 JDK 17 或更高 LTS | 本地、IDE 与 CI 统一 |
| DI | Hilt | 与 ViewModel/WorkManager 集成成熟 |
| 网络 | Retrofit + OkHttp + Kotlinx Serialization | 拦截器、认证器、MockWebServer 成熟 |
| 并发 | Coroutines + Flow | 取消、结构化并发、一次性事件 |
| 本地数据库 | Room | 只缓存服务端只读视图与映射，不复制业务规则 |
| 偏好存储 | DataStore | 空间选择、启动时间、UI 偏好 |
| 安全存储 | Android Keystore + Tink/AES-GCM | Token 密文才落盘 |
| 图片 | Coil 3 + CameraX/Photo Picker | 统一图片加载和鉴权请求头 |
| 分页 | Paging 3 | 与现有 `Page<T>` 契约衔接 |
| 后台任务 | WorkManager | 上传补偿、清理本地缓存、P1 同步 |
| 测试 | JUnit、kotlinx-coroutines-test、Turbine、MockWebServer、Robolectric、Compose UI Test | 单元到设备层分布式覆盖 |
| 质量 | Detekt、ktlint/Spotless、Android Lint、dependency analysis | CI 强制 |

不建议引入完整 MVI 框架、重量级代码生成或跨平台框架。界面采用轻量 UDF：每个页面一个 `UiState`、一个 `ViewModel`、事件为 sealed interface。简单页面不强行拆成大量 UseCase。

Backdrop 2.0.2 以 Compose Multiplatform 工程发布，Android App 消费其 Android 变体，并不因此把整个应用改成 KMP。由于它同时涉及 Kotlin 编译器插件、Compose 运行时和 Android 资源，实施第一步必须做一次最小依赖验证：在同一个工程中同时解析 Material 3、Navigation、Hilt、Coil 与 Backdrop，运行 Release 构建和 Android 13 真机渲染。验证通过后锁定整套版本；禁止把 AndroidX Compose BOM 与 JetBrains Compose 的不同版本随意混搭。若产品只使用 Android，不新增 `commonMain` 业务代码或 iOS target。

### 5.2 依赖策略

- 版本 Catalog 锁版本，Gradle Wrapper 锁发行版并校验 SHA-256。
- 国内开发者可配置企业镜像加速 Maven/Gradle 下载，但镜像不可成为唯一可信源；CI 保留官方仓库回退。
- 生产依赖尽量使用 AndroidX/Jetpack 官方库；Backdrop 属于高关注度的视觉专用依赖，固定 2.0.2 版本并记录 Apache-2.0 归属声明。
- `core:designsystem` 暴露自己的 `GlassSurface`、`GlassContainer` 与 `GlassMode`；feature 模块不得直接 import `com.kyant.backdrop.*`，以便升级或替换实现。
- 许可证扫描和依赖更新在 CI 中执行；新增 SDK 要说明网络、设备信息与隐私影响。

---

## 6. 状态管理、缓存与离线

### 6.1 UiState 规则

每个主功能至少覆盖：

- Loading（骨架屏，不默认全屏转圈）。
- Content（真实空数据与有数据分开）。
- Empty（解释原因并给出下一步）。
- Error（网络、鉴权、权限、404、409 分开）。
- Refreshing（保留旧内容并显示轻量刷新状态）。
- Submitting（按钮禁用、进度可见、防重复点击）。

一次性事件不放持久 UiState 中反复重放。Toast、Snackbar、导航通过 `Channel` 或 `SharedFlow`。

### 6.2 本地缓存边界

Room 可缓存：

- 用户与空间摘要。
- 当前空间的菜品列表摘要和最近访问的详情。
- 最近概览、今晚候选的短时结果。
- 未提交草稿的引用与上传媒体映射。

Room 不缓存：

- Access/Refresh Token 明文。
- 已注销账号的数据。
- 其他空间的敏感数据。
- 原图二进制；图片由 Coil 内存或受控缓存管理。

缓存表带 `space_id`、`owner_user_id`、`updated_at`，所有查询强制包含当前账号/空间条件。退出登录、切换账号、被移出空间、删除空间时清除对应缓存。

### 6.3 离线草稿

「记一笔」和版本编辑器使用本地草稿：

- DataStore/Room 保存结构化表单 JSON、更新时间、基底版本 ID、服务器 `revision`。
- 草稿按 `userId + spaceId + dishId/versionId/new` 隔离，默认 7 天过期。
- 图片先保存为应用私有目录副本或持久 URI 权限引用；用户明确放弃后清理。
- 保存成功清除草稿；提交失败保留草稿并展示可恢复错误。
- 离开未保存表单需要确认。

### 6.4 离线读取与写入

**首版 P0**

- 离线可打开已缓存的首页、菜单、详情和草稿。
- 离线不能提交评分、烹饪记录、新版本、空间操作。
- 恢复网络后不自动重放已经发出的写请求，由用户主动重试。

**P1 幂等队列**

只有后端支持 `Idempotency-Key` 后，才允许 WorkManager 自动重试：

- 创建菜品、版本、烹饪记录、媒体上传由客户端生成 UUID Key。
- 服务端将 `user_id + route + key` 和结果状态保存一段时间（建议 24 小时至 7 天）。
- 同 Key 同请求体返回首次结果；同 Key 不同请求体返回 409。
- 草稿提交前仍由用户主动触发，后台只负责可靠送达已经确认提交的请求。

---

## 7. 后端认证适配

### 7.1 为什么不让 Android 长期复用 Cookie

技术上 OkHttp CookieJar 可以保存 `HttpOnly` Cookie，现有 API 可被原生客户端调用；但这会把 Web 同源模型带到 App：

- 页面和 API 的 CSRF/Origin 模型对原生请求并不自然。
- Cookie 缺少明确的设备会话列表、Refresh Rotate 和重用检测。
- Token 刷新与多个并发请求容易产生竞争。
- 未来接入 iOS 时仍需要重新设计 App 认证。

因此 Web Cookie 不改，Android 增加独立的原生令牌认证流程。

### 7.2 令牌设计

- **Access Token**：随机不可解析不透明令牌，建议有效期 15 分钟；数据库只存 SHA-256 哈希。
- **Refresh Token**：随机不可解析令牌，建议有效期 30 天；服务端只存哈希。
- **轮换**：每次刷新签发新 Access + 新 Refresh，旧 Refresh 立即失效。
- **重用检测**：同一 Refresh 第二次出现视为泄露，撤销整个令牌族并要求重新登录。
- **设备绑定**：客户端首次安装生成随机 `install_id`，只用于区分会话，不采集 IMEI、序列号、Android ID 或广告 ID。
- **存储**：服务端新增应用会话/令牌族表，不把长期令牌塞入 Cookie `sessions` 语义中。
- **撤销**：退出当前设备、修改密码、退出其他设备、成员移除/空间删除不要求立刻撤销账号会话，但资源鉴权始终实时检查 membership。

不推荐把用户角色、空间权限全部写进 JWT：MVP 只有单进程后端，随机令牌更易撤销且无需管理签名密钥。未来多实例时可保留不透明令牌 + 共享会话存储，或在有明确扩展需求后再评估短期 JWT。

### 7.3 建议 API

Web 现有 `/auth/register|login|logout` 行为保持不变。新增原生端点：

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| POST | `/api/v1/auth/app/register` | 注册并返回 Token Pair、User、Spaces；不设置 Cookie |
| POST | `/api/v1/auth/app/login` | 邮箱密码登录，返回 Token Pair；不设置 Cookie |
| POST | `/api/v1/auth/app/refresh` | 使用 Refresh Token 轮换 Token Pair |
| POST | `/api/v1/auth/app/logout` | 撤销当前 App 会话及令牌族 |
| POST | `/api/v1/auth/app/logout-all` | 撤销该用户全部 App 会话，可选保留当前设备 |
| GET | `/api/v1/auth/app/sessions` | 查看当前用户的设备会话，P1 可提供管理界面 |
| DELETE | `/api/v1/auth/app/sessions/{id}` | 撤销指定设备会话 |

原有 `GET/PATCH /auth/me`、修改密码及全部业务接口同时接受：

```http
Authorization: Bearer <access_token>
```

认证依赖先解析 Bearer；没有 Bearer 时才读取 Cookie。两种凭证不能混合放宽权限。

**登录请求示例**

```json
{
  "email": "cook@example.com",
  "password": "password",
  "device": {
    "install_id": "random-install-uuid",
    "name": "Pixel 9",
    "platform": "android",
    "app_version": "1.0.0"
  }
}
```

**响应示例**

```json
{
  "access_token": "opaque-access-token",
  "access_expires_at": "2026-12-20T12:15:00Z",
  "refresh_token": "opaque-refresh-token",
  "refresh_expires_at": "2027-01-19T12:00:00Z",
  "token_type": "Bearer",
  "user": { "id": "uuid", "nickname": "小半", "email": "cook@example.com" },
  "spaces": []
}
```

Refresh Token 只通过 HTTPS JSON 响应体传输，绝不放 URL、日志或分析事件。

### 7.4 数据模型建议

新增 `app_token_families`：

| 字段 | 说明 |
| --- | --- |
| `id` | UUID，令牌族 ID |
| `user_id` | 用户 FK |
| `install_id_hash` | 安装标识哈希，不作为硬件指纹 |
| `device_name` | 用户可识别名称，截断 |
| `platform` | `android` / 未来 `ios` |
| `app_version` | 最近登录版本 |
| `created_at` / `last_used_at` | 审计与清理 |
| `revoked_at` | 撤销时间 |
| `revoke_reason` | logout / rotated / reuse / password_change |

新增 `app_refresh_tokens`：

| 字段 | 说明 |
| --- | --- |
| `id` | UUID |
| `family_id` | 所属令牌族 |
| `token_hash` | UNIQUE；只存哈希 |
| `expires_at` | 过期时间 |
| `used_at` | 已轮换时间；再次出现触发重用保护 |
| `created_at` | 创建时间 |

Access Token 可使用短期签名引用或独立的 `app_access_tokens` 哈希记录。为了保持即时撤销简单，建议首版也存哈希并设置短 TTL，刷新时写新记录、清理过期记录。后续通过性能测试决定是否优化为族级 epoch + 缓存。

### 7.5 并发刷新和客户端状态机

多个请求同时收到 401 时：

1. 只允许一个 `Authenticator` 单飞刷新请求。
2. 其他请求等待同一个刷新结果。
3. 刷新成功后使用新 Access Token 重试原请求一次。
4. Refresh 无效、过期或重用检测触发后，不再重试；清空 Keystore 中令牌、Room 缓存和内存用户状态，跳转登录。
5. 原请求若是非幂等写请求，不能无条件重试；必须确认服务端未处理或具备幂等键。

### 7.6 CSRF、Origin 与 CORS

当前后端中间件对带 `Origin` 的写请求做白名单校验。原生改造时：

- Cookie 鉴权写请求继续强制校验可信 `Origin`/`Referer`。
- Bearer 鉴权不依赖 Cookie，CSRF 防护由“令牌不被浏览器自动携带”提供。
- 不能仅因为请求带了一个任意 `Authorization` 头就绕过 Cookie 的 Origin 校验；必须先确认 Bearer 有效且没有使用 Cookie 身份。
- Android 不发送浏览器 Cookie，不需要为原生登录开放通配 CORS。
- OpenResty 继续透传 `Authorization`，并保持 HTTPS、请求体上限和日志脱敏。

### 7.7 错误码

保留现有 problem+json，新增：

| HTTP | code | 场景 |
| --- | --- | --- |
| 401 | `TOKEN_EXPIRED` | Access Token 过期，可尝试刷新 |
| 401 | `TOKEN_INVALID` | Access Token 无效 |
| 401 | `REFRESH_INVALID` | Refresh 无效/过期/已撤销，需重新登录 |
| 401 | `REFRESH_REUSED` | Refresh 重用，令牌族已撤销 |
| 429 | `RATE_LIMITED` | 登录、注册、刷新限流 |

业务资源不存在仍统一 404，不因 Android 端泄露其他空间资源存在性。

---

## 8. API、媒体与契约适配

### 8.1 复用原则

- 现有 `/api/v1` 路径和 snake_case 字段不改名。
- 客户端把网络 DTO 映射成领域模型；Compose 不直接引用生成 DTO。
- 服务端时间是 UTC ISO-8601，客户端用 `Instant` 解析并以设备时区展示。
- 金额无关，但时间、评分、版本号、revision 都使用不可空/可空明确的 Kotlin 类型。
- 写操作 `revision` 继续必传；409 不自动覆盖，提示“TA 刚刚更新了这份内容”，提供刷新/查看差异。

### 8.2 DTO 生成与契约测试

建议两种结合：

1. 从 FastAPI OpenAPI 生成 Kotlin DTO/枚举到 `core:network`，禁止手改生成文件。
2. 手写较薄的 API 接口与领域映射，保留 snake_case ↔ Kotlin 命名策略。

CI 保存 OpenAPI 快照；后端字段删除、类型变化、枚举值变化必须显式更新快照并运行客户端契约测试。`MockWebServer` 使用真实响应样例覆盖登录、刷新、409、422、媒体和分页。

### 8.3 幂等与重试

- GET 可对网络错误/5xx 做有上限退避重试，401 由认证器单飞刷新。
- 写请求默认不自动重试。
- 增加可选 `Idempotency-Key` 后，创建菜品、版本、评分 PUT、烹饪记录和媒体上传可安全重试；PUT 试吃本身已是幂等 upsert。
- 客户端超时建议连接 10 秒、读取 30 秒、上传按文件大小延长，但必须支持取消与进度。

### 8.4 媒体上传

- 使用 Android Photo Picker，用户只授予所选图片访问权；不申请全量存储权限。
- 相机拍摄使用 CameraX 或系统相机 + FileProvider，输出到应用私有缓存。
- 选择后先校验格式/大小/数量；预览在本地完成。
- 可先按最长边 2560px、质量约 85 预压缩降低移动网络流量，但服务端仍必须执行 10MB、像素上限、格式解码与 WebP 重编码。
- 上传并发最多 2；每张独立进度、取消、失败重试。
- 只有取得 `media_id` 的图片能写入版本；正在上传时禁用提交。
- 取消表单产生的未引用媒体由后端 24 小时清理；客户端退出页面时清理未上传本地副本。

### 8.5 鉴权图片

图片仍走 `/api/v1/media/{id}?variant=thumb|full`，不使用公开 CDN，不把 Token 放图片 URL。Coil 通过自定义 Fetcher 使用独立 OkHttpClient，只对 `spoon.yucol.top` 的 `/api/v1/media/` 添加 Authorization。

- 缩略图用于列表，原图只在详情和查看大图时使用。
- 响应为 `private, no-store`，客户端默认内存缓存，不做跨账号持久磁盘缓存。
- 退出登录、切换账号、离开空间后清理图片内存缓存。
- 不跟随媒体响应中的外部重定向到任意域名并附带 Authorization。

### 8.6 文件大小与 OpenResty

现有 1Panel OpenResty 已设置 `/api/` 12MB 上限，高于应用 10MB 限制；Android 上传继续走同一入口。生产 API 文档关闭，开发/测试环境 OpenAPI 提供给代码生成与契约快照。

---

## 9. UI/UX 与设计系统

### 9.1 品牌映射

Figma/Compose Token 延续 Web：

- 奶油纸底、深咖文字、赤陶橙主色、蛋黄黄仅作强调。
- 状态色与版本结果色保持同一语义，不在 Android 端重新起名。
- 主色、成功、危险色在 Compose 中提供 lightColorScheme 映射，但保留品牌背景，不启用 Material You 动态取色，避免品牌失真。
- 圆角 10/16/24dp，间距 4dp 网格，卡片阴影克制。
- 标题使用中文衬线展示字，正文使用系统无衬线；字体资源需验证包体积与开源许可。

首版先支持浅色主题；深色主题在品牌色对比度复核完后作为 P1，不在首版用简单颜色反转。

### 9.2 原生组件

复用 Compose Material 3 的无障碍与交互基础，但视觉由 `core:designsystem` 封装：

- `BanshaoButton`、`BanshaoTextField`、`StatusBadge`。
- `RatingStars` 支持 TalkBack 增减与 1—5 状态描述。
- `RatingPair` 分开显示两个人，不给平均值。
- `DishCard`、`VersionTimeline`、`EmptyState`、`ErrorState`、`Skeleton`。
- `PhotoPickerStrip`、`UploadTaskRow`。
- `DestructiveConfirmDialog`：删除空间要求输入空间名。

按钮、标签、返回、关闭、拍照、选图等可点击区域至少 48dp。不能只靠颜色区分状态，必须带文字。

### 9.3 布局

- 手机以 360dp 为设计基线，兼容 320dp 窄屏与系统大字体。
- 首页使用可滚动 LazyColumn；正在实验横向列表；最近做过为简洁列表。
- 菜单手机端单列卡片或紧凑列表，不照搬桌面三列。
- 菜品详情将「当前版本、时间线、双人试吃、烹饪记录」清楚分段；底部固定主操作要考虑手势导航 inset。
- 表单使用分组折叠，键盘类型、IME action、错误焦点正确。
- 适配 edge-to-edge、刘海/挖孔、手势导航栏、横屏不崩；横屏不强制专属双栏。
- 中文长文本最多行数、换行与 ellipsis 在 200% 字体缩放下验证。

### 9.4 动效与反馈

- 150—220ms ease-out，无夸张弹跳。
- 尊重系统“移除动画”与字体缩放。
- 评分先乐观显示，失败回滚并用 Snackbar 说明。
- 保存成功用 Snackbar，不依赖遮挡式 Toast。
- 下拉刷新使用系统组件，弱网保留旧内容。
- 危险操作震动反馈可关闭，不作为唯一提示。

### 9.5 Liquid Glass 视觉策略

#### 9.5.1 技术边界

参考项目当前使用 Backdrop 2.0.2，通过 AGSL `RuntimeShader` 实现折射、模糊、高光和边缘变形。Android 的 `RenderEffect` 从 API 31 可用，`RuntimeShader` 从 API 33 可用；本项目 `minSdk 33`，所以所有受支持设备在系统能力上都可运行完整效果。Android 13 不是兼容性降级线，性能与可访问性才是运行时降级依据。

视觉效果统一由设计系统枚举控制，而不是在页面中散落 `if (SDK_INT)`：

```kotlin
enum class GlassMode {
    Full,       // 默认：完整着色器效果
    Reduced,    // 降模糊/降位移/静态高光，保留品牌玻璃感
    Solid       // 不透明纸张卡片，信息与交互完全一致
}
```

- 默认 `Full`，但必须支持用户的「减少透明效果」应用内设置。
- 省电模式、系统关闭动画、应用退到后台、页面不可见时停止连续动画。
- `Reduced` 使用更低模糊半径/更弱位移、无动态高光或较短动画，不能仅降低 alpha 导致文字更难读。
- `Solid` 使用现有奶油表面和清晰边框，不是“功能被禁用”的错误态。
- 首版不根据内存大小或厂商型号硬编码“低端机黑名单”；先看真实帧耗时和用户设置，设备名单只能作为经测试后的补充。

#### 9.5.2 使用范围与信息层级

液态玻璃是导航和浮层的材质，不是所有卡片的默认背景。推荐范围：

- 底部导航、悬浮「记一笔」主按钮和目标指示器。
- 顶部栏、空间切换器、筛选 Sheet、确认 Dialog。
- 首页「今晚吃什么」主视觉容器。
- 小型状态徽章或按压反馈，不能影响状态文字对比度。

禁止或默认不使用：

- 菜品正文、食材、步骤、双人评分、输入框大面积背景。
- 翻车原因、删除空间等高风险管理文本只放在玻璃上。
- 长列表的每一个 `LazyColumn` item；这会重复捕获背景并造成 GPU overdraw。
- 两层以上玻璃相互嵌套；同一视觉组最多一层，子元素用实色或轻微透明表面。
- 纯色且没有可折射背景的大面积区域，因为既看不出效果又浪费性能。

保留 Web 的奶油纸张、赤陶橙、深咖文字和克制阴影。玻璃只增强“浮在菜单之上的一层控件”，不能把产品变成全屏透明高光展示。

#### 9.5.3 组件接口与依赖隔离

设计系统提供稳定 API，业务模块只传语义和槽位：

```kotlin
@Composable
fun GlassSurface(
    modifier: Modifier = Modifier,
    mode: GlassMode = LocalGlassMode.current,
    shape: Shape = BanshaoTheme.shapes.large,
    content: @Composable () -> Unit
)
```

- `GlassSurface` 内部封装 Backdrop 的背景捕获、shader、边框、阴影和降级；feature 不直接 import 第三方包。
- 需要背景采样的组件由页面提供稳定的 `GlassBackdropHost`，只捕获可见区域；滚动内容不触发无界全屏捕获。
- 非交互装饰默认静态；只有出现/消失、按压、选中指示器移动时播放短动画。
- 库升级先通过设计系统截图与 Macrobenchmark，再修改实现，不批量改业务页面。
- Backdrop 仍处于快速演进期，固定 `2.0.2`，记录升级差异、许可证与回滚方案；若上游破坏 Android 构建，`Solid` 与普通 `Reduced` 实现必须能独立工作。

#### 9.5.4 性能预算与降级

- 目标设备在 Full 模式下滚动/导航保持 60fps；高刷设备允许系统动态调整，不强制锁 120fps。
- P90 帧耗时、jank 比例、RenderThread 和 GPU 峰值进入 Macrobenchmark/Perfetto 验收，不以“模拟器看起来流畅”代替真机。
- 玻璃区域限制在首屏少量固定 chrome；不在滚动监听中逐帧更新 shader uniform。
- 切到后台或打开相机、图片选择器时释放/暂停 render effect；返回前台再恢复。
- 连续掉帧、设备过热或省电模式时可自动降为 `Reduced`，但不得自行修改用户明确选择的 `Solid`。
- Release 必须验证 R8 后 AGSL 字符串、反射/序列化规则和资源未被错误裁剪。

#### 9.5.5 可读性与无障碍

- 玻璃上的正文按最终叠加背景复核 WCAG AA，普通文字至少 4.5:1，大字/图形至少 3:1；不能只看设计稿纯色底。
- 标题、分数、结果、危险操作优先放在有确定底色的内层，不依赖动态模糊保证可读。
- 系统大字体、粗体文字、颜色校正和 TalkBack 下布局不能溢出；玻璃装饰对语义树透明，不重复播报。
- 系统“移除动画”时保留静态玻璃外观，取消光泽扫动、弹性位移等非必要动画。
- 应用设置提供「液态玻璃：完整 / 减少 / 关闭」，并允许跟随省电模式自动切换；该设置仅本机保存。
- 截图测试同时生成 Full、Reduced、Solid 三套黄金图；普通页面可用 Paparazzi/Roborazzi，但 AGSL 玻璃黄金图必须在 API 33+ Emulator 或真机的 instrumentation 测试中生成，不能假设 JVM 截图能忠实渲染 `RuntimeShader`。真机至少覆盖一台国产 OEM 与一台接近 AOSP 的设备，检查偏色、裁切和 GPU 帧耗时。

---

## 10. 通知与后台能力

### 10.1 推送架构

推送是 P1，不与 Android MVP 阻塞。

后端抽象 `PushProvider`：

- `FcmPushProvider`：国际版和带 GMS 的设备。
- `VendorPushProvider`：华为、荣耀、小米、OPPO、vivo 等国内通道，按实际发布渠道接入。
- `NoopPushProvider`：开发/测试。

不能假设一个 FCM Token 能覆盖所有中国大陆设备。国内多厂商推送需要分别申请应用、配置签名/包名、隐私合规和后台限制；若成本过高，P1 可先仅做“App 打开时刷新提醒”，把 FCM 作为可选正式通道，不能宣称离线必达。

### 10.2 通知类型

- 今晚提醒：用户显式设置的本地/服务端定时提醒。
- 伴侣新增菜品、版本或试吃：由同一空间另一成员触发。
- 不发送营销、公开推荐或非空间事件。

默认通知文案只包含通用信息，例如「菜单有更新」，不在锁屏直接展示菜名或备注。用户可在设置中选择是否显示内容。点击通知通过已验证的内部路由进入对应页面，不直接执行写操作。

### 10.3 Android 实现

- 使用通知渠道，用户可为提醒和协作更新分别开关。
- Android 13+ 在用户首次需要提醒时解释用途后再请求 `POST_NOTIFICATIONS`，不在首次启动强弹。
- FCM Token 刷新后上报；登出时注销设备 Token。
- 服务端按 `user_id + provider + installation` 保存订阅，支持失效 Token 清理。
- 推送负载带 `notification_id`、类型、资源 ID；不包含邀请明文 Token、密码、完整邮箱。

### 10.4 WorkManager 边界

适合：上传补偿、清理过期本地草稿/缓存、P1 幂等同步。

不适合：要求精确时刻的今晚提醒。WorkManager 是延迟保证而非定时闹钟；若需精确本地提醒可使用 AlarmManager，并清楚说明厂商省电策略影响。

---

## 11. 安全与隐私

### 11.1 客户端存储

- Release 包禁用明文 HTTP，`networkSecurityConfig` 只允许系统信任 CA。
- Access/Refresh Token 使用 Android Keystore 主密钥加密后存入 DataStore；密钥不可导出、不可备份。
- `android:allowBackup=false` 或 Data Extraction Rules 排除 Token、数据库、草稿与上传缓存。
- 崩溃日志、Logcat、分析事件不包含 Token、Cookie、密码、邀请明文、完整邮箱和图片 URL。
- 退出登录清 Room、DataStore 会话、Coil 缓存、WorkManager 任务与通知。
- Root/越狱检测只能作为风险信号，不做硬阻断，避免误伤正常用户。

### 11.2 网络安全

- 只使用 `https://spoon.yucol.top`；debug/staging 地址走 BuildConfig flavor。
- 不把 Let's Encrypt 叶子证书公钥硬编码。若做证书固定，固定中间 CA 且配置备份 Pin，并把证书轮换纳入发布流程；首版建议依赖系统 CA + 正确域名验证。
- Release 禁止用户 CA；Debug 可按需允许本地 MockWebServer 或测试代理。
- 不通过 WebView 登录，不在外部浏览器回调 URL 中携带长效 Token。
- 邀请 Token 属于一次性秘密：不写日志、不进入统计、不接受无限期剪贴板保留。

### 11.3 权限最小化

首版权限：

- 网络。
- 可选相机。
- Android 13+ 通知（P1，仅用户开启提醒时）。

不申请位置、通讯录、短信、电话状态、全量外部存储、“所有文件访问”和广告 ID。Photo Picker 不需要读存储权限；相机也可交由系统相机减少 CameraX 权限复杂度。

### 11.4 隐私边界

- 不采集广告 ID、IMEI、MAC、序列号、精确位置。
- `install_id` 是随机 UUID，可在退出/清除数据后重置。
- 分析只记录页面名、匿名性能指标和错误码，不记录菜名、备注、图片、邀请 Token。
- 崩溃上报若启用，关闭请求体、Authorization、Cookie 和用户邮箱采集，仅在受控日志中保留 `request_id`。

### 11.5 危险操作

- 删除空间：显示会物理删除数据且不可恢复，要求输入空间名；Android 返回键不能绕过。
- 离开空间：说明本人试吃删除、公共内容保留。
- 归档菜品：说明可恢复，与删除空间明确区分。
- 修改密码成功后撤销其他设备 App 会话并保留当前设备。

---

## 12. 测试策略

### 12.1 单元测试

- Repository DTO ↔ 领域映射、日期/状态/错误映射。
- ViewModel UiState reducer、一次性事件、防重复提交。
- 草稿序列化、7 天过期、账号/空间隔离。
- Token 刷新单飞、并发 401、刷新失败清空状态。
- revision 409 不覆盖、试吃乐观更新回滚。

### 12.2 网络契约测试

- MockWebServer 回放 FastAPI 真实响应。
- 验证 Authorization 头只发往本站 API，不跟随跨域重定向泄露。
- 验证 401 → refresh → retry 一次；Refresh 重用失效不循环。
- 验证 multipart 10MB、6 图、上传进度取消。
- OpenAPI 快照与 Kotlin DTO 生成检查。

### 12.3 数据库与后台

- Room schema 导出和迁移测试。
- 退出/切换账号清理数据。
- 草稿恢复、进程死亡恢复。
- P1 WorkManager 重复约束、幂等键和离线重试。

### 12.4 UI 与可访问性

- Compose UI Test 覆盖加载、空、错误、内容、提交中。
- TalkBack 语义：评分可控、图标按钮有描述、状态有文字。
- 200% 字体、320dp 宽度、横竖屏、手势导航、深色系统栏。
- 截图测试覆盖品牌 Token 和关键页面；可用 Paparazzi/Roborazzi，减少真机截图抖动。

### 12.5 设备与性能测试

- Emulator API 33（最低线）与 API 37（编译/目标线）；至少一台国内厂商 Android 13+ 真机和一台接近 AOSP 的真机。
- 冷启动、首页首屏、列表滚动、图片加载、内存峰值。
- Macrobenchmark + Baseline Profile；Debug 禁用了性能分析干扰。
- Liquid Glass 分别测试 Full/Reduced/Solid：首屏、底栏切换、打开 Sheet/Dialog、连续滚动、前后台切换、省电模式与系统移除动画。
- 用 Perfetto/FrameMetrics 观察 shader 初始化、RenderThread、GPU 峰值、掉帧和发热；截图回归覆盖三家状态与深浅文字叠加位置。
- 断网 30 秒、弱网 2G/高延迟、切换 Wi-Fi/蜂窝、后台杀进程。
- 相机取消、权限拒绝、超大 HEIC/图片、旋转、低存储。

### 12.6 后端测试

- App 登录/刷新/轮换/重用检测/撤销/过期/限流。
- Access Token 与 Cookie 权限等价，但 Cookie 的 Origin 防护不能绕过。
- 非成员访问媒体、菜品、版本仍统一 404。
- 成员离开后 Token 仍可用，但访问旧空间返回 404。
- 修改密码撤销其他 App 会话，当前设备行为符合设计。
- 令牌哈希落库，日志与响应头不泄露明文。

---

## 13. CI/CD 与发布

### 13.1 仓库策略

Android 源码位于当前 Monorepo 的 `android/`，不新开仓库、不使用 Git Submodule：

- 原生登录、Bearer 媒体读取和刷新机制必须与后端一起修改，单次 PR 可以同时完成后端迁移、OpenAPI 与 Android 消费者。
- Web、Android 共用领域文档、设计 Token、错误码和响应样例，减少接口“各写一份”后的漂移。
- 你女朋友已经拥有当前仓库协作权限；新增仓库只会增加邀请、Secrets、Issue 与权限管理成本。
- Android 使用独立 `android-vX.Y.Z` 标签，业务版本不与 Web/后端强绑定；后端仍保证 N/N-1 客户端兼容。

GitHub Actions 使用路径过滤：`android/**` 触发 Android 作业，`backend/**` 触发后端与契约作业，`deploy/**` 触发部署配置检查。不得用 submodule 固定后端版本。未来只有在 Android 有独立团队/权限、单独开源或发布节奏完全分离时，才评估拆仓。

Pull Request 至少包含：

- Detekt/ktlint/Android Lint。
- 单元测试、MockWebServer 契约测试、Compose 测试。
- Debug 构建；主分支生成可分发 QA APK/AAB。
- 后端改动触发认证契约测试。

### 13.2 签名与密钥

- 上传密钥、keystore 口令只存 GitHub Encrypted Secrets 或团队密钥管理，不进仓库、不进 ECS。
- 首选 Play App Signing；保存恢复码和签名证书指纹。
- Debug、QA、Release 使用不同 applicationId 后缀或明确环境，避免共享生产数据。
- Release 构建开启 R8、资源压缩与 mapping 上传归档。

### 13.3 发布

- Play 轨道：internal → closed testing → production staged rollout。
- 国内渠道若无法使用 Play，同一 AAB/APK 仍需逐渠道配置签名、隐私政策、权限说明和推送 SDK。
- `versionCode` 单调递增；`versionName` 语义化。
- 首个公开版本前完成隐私政策、数据安全表、权限说明、账号删除入口/说明。
- 后端保持至少 N/N-1 客户端兼容；不兼容变化必须升级 `/api/v2` 或通过服务端最低版本提示。

### 13.4 国内分发现实

Google Play 在中国大陆不可直接使用，应用商店上架通常需要软件著作权、备案/隐私合规和厂商审核。工程上应把构建产物与分发渠道解耦，不因商店流程改变业务后端。FCM 与 Play 内更新只能用于适用地区，国内版本需要厂商更新提示或自有下载引导，不能依赖 Play Core。

---

## 14. 可观测性与性能

### 14.1 性能预算

- 冷启动可交互目标：中端设备 ≤ 2.0 秒（不含强制网络等待）。
- 首页首屏优先使用本地缓存并后台刷新。
- 列表只加载缩略图；滚动期间不做同步磁盘/大图解码。
- 首版 APK/AAB 下载体积目标 ≤ 15MB，持续监控新增 SDK。
- 网络请求空闲时合并刷新；页面不可见时取消。
- 图片预压缩后再上传，避免原图数十 MB 占用蜂窝网络。

### 14.2 错误上报

- 统一 `AppError`：网络、超时、TLS、401、403、404、409、413、422、429、5xx。
- 错误展示保留用户可执行动作：重试、刷新、重新登录、换图、放宽筛选。
- 可选 Sentry/Crashlytics，但必须评估中国大陆可达性、隐私和第三方 SDK 合规；首版可只做脱敏本地日志 + 后端 request_id。
- 上报字段包含 app version、android api、设备型号脱敏级别、错误码、request_id；不含内容与令牌。

---

## 15. 对现有后端与 ECS 的具体改动

### 15.1 后端目录建议

```text
backend/app/
  core/
    auth_context.py          # Cookie/Bearer 统一身份上下文
    token_security.py        # 随机令牌、哈希、常量时间比较
  models/
    app_auth.py
  schemas/
    app_auth.py
  services/
    app_auth_service.py
  api/v1/
    app_auth.py
    deps.py                  # 统一 current_user + 认证方式标记
  jobs/
    cleanup_app_tokens.py
```

现有 `SessionRecord` 与 Cookie 登录继续服务 Web；不删除、不改表语义。移动令牌独立表更容易撤销、过期清理和审计。

### 15.2 迁移顺序

1. 增加 token 表迁移与索引。
2. 发布 `/auth/app/*` 和统一认证依赖，Web 回归测试确认 Cookie 行为不变。
3. 发布 Android Debug 客户端联调。
4. 启用令牌清理定时任务与登录/刷新限流。
5. App MVP 上线后，再根据渠道启用推送订阅表与 Provider。

迁移必须先备份，向前兼容；Android 未使用新业务字段前，不在同一发布中破坏 Web DTO。

### 15.3 运维

- `/api/v1/health` 继续只返回 `{"status":"ok"}`。
- 日志只记 user_id、session/token family 的内部 ID、request_id，不记令牌明文。
- 定期清理过期/已撤销 Refresh Token 和过期 Access Token。
- 监视 401 刷新失败率、429、5xx、上传失败、数据库锁、磁盘与备份。
- OpenResty 透传 `Authorization`，无需为 Android 增加额外公网端口。
- `/api/v1/openapi.json` 生产关闭不阻碍客户端构建：CI 从受控测试环境生成并比较快照。
- `/.well-known/assetlinks.json` 由 OpenResty 静态托管，纳入证书/站点配置备份。

---

## 16. 里程碑与验收

### A0：Liquid Glass 技术可行性验证

**交付**

- 最小 Android 工程验证 Kotlin 2.5.0、AGP 9.5.3、Compose Multiplatform 1.13.0、Backdrop 2.0.2、Material 3、Navigation、Hilt 与 Coil 的依赖解析。
- 固定 `minSdk 33 / compileSdk 37 / targetSdk 37`，在 Android 13 真机运行底栏、悬浮按钮、Sheet 三层示例。
- 验证 Full/Reduced/Solid 切换、进程后台恢复、省电模式、系统移除动画与 Release R8 构建。
- 记录冷启动、帧耗时、GPU/RenderThread 和安装包体积基线。

**退出标准**

- Debug 与 Release 都能稳定渲染，无资源裁剪、ABI、Compose 运行时冲突。
- 若整套最新版本不能共存，必须在 A2 前锁定一组经过验证的兼容版本并回写本设计，不能把风险带进业务模块。

### A1：后端认证适配

**交付**

- App token 数据表、迁移、登录/刷新/撤销接口。
- 业务接口统一支持 Cookie 或 Bearer。
- Cookie Origin 规则无回归；媒体鉴权支持 Bearer。
- OpenAPI 更新与认证测试。

**退出标准**

- 多并发 401 只触发一次刷新。
- Refresh 轮换、重用撤销、退出、改密、过期测试全通过。
- Web 4 条 E2E 仍通过，生产数据库升级/备份恢复演练通过。

### A2：Android 工程底座与只读核心

**交付**

- Gradle 多模块、Compose 设计系统、网络/数据库/Auth 基础。
- 登录、注册、空间列表/切换、首页、菜单、详情、时间线。
- 缓存、骨架屏、空态、错误态与 409 页面。

**退出标准**

- Debug/QA 构建可安装。
- 登录刷新与退出清理可靠；非成员资源统一展示不存在。
- 320dp、200% 字体和 TalkBack 基础检查通过。

### A3：记录闭环

**交付**

- 快速记一笔、占位菜、版本编辑器、图片选择/上传、草稿。
- 双人试吃乐观更新、烹饪记录。
- 今晚筛选/换一批/就它了。

**退出标准**

- Android 真机完成「注册 → 邀请 → 记一道带图菜 → 评分 → v2 → 失败版本 → 今晚 → 我做好了」。
- Web 创建的版本/评分在 Android 正确出现，反向亦然。
- 弱网、上传失败、进程被杀、草稿恢复场景通过。

### A4：原生增强与发布

**交付**

- App Links、权限说明、通知（按目标市场选择 FCM/厂商通道）。
- Baseline Profile、R8 mapping、签名 CI、隐私政策与商店材料。
- QA 渠道真实设备测试、分阶段发布和崩溃/反馈监控。

**退出标准**

- 邀请与菜品深链可自动打开 App，失败可回退 Web。
- Release 包无明文流量、无 Token 日志、无调试菜单和测试数据。
- 目标设备冷启动、崩溃率、ANR、上传成功率达标。

---

## 17. 风险与待确认事项

| 事项 | 默认建议 | 需要确认 |
| --- | --- | --- |
| 应用名称 | 半勺 | 商店重名/商标检索 |
| applicationId | `top.yucol.banshao` 或团队持有域名反写 | 正式包名一旦发布不可改 |
| 最低系统 | **Android 13（API 33）** | `0.2.1` 起降级以覆盖 Android 13 测试机与用户设备 |
| 视觉特效 | Backdrop 2.0.2，设计系统隔离，三档降级 | 依赖仍快速演进，升级需截图和性能回归 |
| 构建版本 | Kotlin 2.5.0 / AGP 9.5.3 / CMP 1.13.0 / SDK 37 | 正式建项前做最小依赖兼容 Spike |
| 首版布局 | 手机竖屏优先 | 平板是否同步首发 |
| 推送市场 | 国际 FCM 可选，国内独立评估厂商推送 | 首发渠道和厂商账号 |
| 生物识别 | P1 可选开启 | 是否要求每次从后台恢复都验证 |
| 崩溃上报 | 隐私优先，可先只做脱敏本地日志 | 是否接受第三方 SDK |
| 图片缓存 | 默认仅内存，不做跨账号磁盘缓存 | 大图频繁查看的体验取舍 |
| 离线写入 | MVP 只草稿，P1 幂等队列 | 能否接受首版离线不能提交 |
| UI 自动化 | Compose Test + 少量真机 | 是否维护多机型云真机 |

---

## 18. 最终推荐

Android 端采用**原生 Kotlin 2.5 + Compose、Android 13 最低线、API 37 编译/目标、Backdrop 2.0.2 Liquid Glass（通过设计系统隔离并支持 Full/Reduced/Solid 降级）、共享 `/api/v1` 业务后端、独立 Bearer Token 认证、Room 只读缓存与本地草稿**的方案。代码放在当前仓库 `android/`，与后端、Web 一起提交和验证。

第一批实现先做依赖兼容 Spike 和后端 App 认证，再打通 Android 核心闭环；不要先做复杂推送、独立仓库、Submodule 或完整离线同步。这样 Web 与 Android 可以持续共享同一份数据与业务规则，同时保留原生玻璃质感、设备会话管理和未来扩展的清晰边界。
