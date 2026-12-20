# 半勺（Banshao）产品与系统设计文档

> 版本：v0.2（设计评审修订稿）
>
> 更新日期：2026-12-20
>
> 技术栈：React + TypeScript + Tailwind CSS + FastAPI + SQLite
>
> 文档位置：`docs/design/banshao-design.md`
>
> 关联扩展：[Android 原生客户端与后端适配设计 v0.1](banshao-android-design.md)

## 0. 文档说明

本文档是「半勺」的第一版产品与系统设计基线，面向产品、设计、前端、后端和部署同学，用来统一 MVP 范围、页面结构、领域模型、接口契约和技术方案。

### 0.1 关键词约定

- **MUST / 必须**：MVP 上线前必须满足。
- **SHOULD / 建议**：默认采用，若因实现成本调整，需要记录原因。
- **MAY / 可选**：不影响 MVP 验收，可在后续迭代补充。
- **P0 / P1 / P2**：分别对应 MVP、增强迭代、远期规划。

### 0.2 一句话结论

**半勺不是菜谱大全，而是两个人共同维护的「自创菜单 + 菜品版本日志」：把每次自创、改良、翻车和重做都留下来，最后形成一份只属于你们的私房菜单。**

### 0.3 v0.2 评审修订摘要

- 统一 `signature` 与 current version 的关系：招牌菜必须指向 `success/partial` 版本；其他写操作使当前版本变为 `failed/untested` 时自动降为 `experiment`，并明确所有 revision 递增规则。
- 补齐成员生命周期：成员离开会删除本人试吃，菜品/版本/烹饪历史保留，释放出的席位可由新成员加入；MVP 增加基础多空间切换，避免加入第二个空间后旧菜单“消失”。
- 消除实现歧义：归档恢复改为显式目标状态，旧未使用邀请改为事务内物理删除，`signature` 状态相关错误码统一为 `CURRENT_VERSION_NOT_STABLE`。
- 加固数据与运维：孤儿媒体清理改为“事务内复核并删记录、提交后删文件、目录对账补偿”，健康检查不再向公网返回内部细节。
- 修正可访问性与密钥表述：主色及语义色通过 WCAG AA 对比度复核，交互边界新增专用 Token；移除当前 P0 不需要的 `SECRET_KEY` 要求。

---

## 1. 产品定位

### 1.1 品牌

| 项目 | 内容 |
| --- | --- |
| 中文名 | 半勺 |
| 英文名 | Banshao |
| 产品副标题 | 两个人的自创菜单 |
| 核心隐喻 | 每家私房菜馆都有一份菜单；每道菜都有配方版本；每一次改良都是「半勺」的调整 |
| 品牌气质 | 温暖、手作、轻微实验感、不腻的情侣感、允许翻车 |
| 建议 Slogan | 把每道菜，做成我们的版本。 |
| 备用 Slogan | 只记录我们改过的味道。 |

### 1.2 要解决的问题

喜欢一起做饭、折腾甜品的两个人，通常会遇到以下问题：

1. **配方散落**：教程收藏在小红书、下厨房、微信收藏、截图和备忘录里，真正做的时候找不到。
2. **改良记不住**：上次少放了糖、换了粉、微波炉多转了 30 秒，但下一次又凭感觉重来。
3. **翻车无法复盘**：失败了就过去了，没有留下「为什么失败」「下次怎么改」。
4. **两个人的评价丢失**：一个人觉得好吃，另一个人觉得太甜，但没有结构化记录。
5. **菜做多了反而不知道吃什么**：菜单没有形成「今晚可以做什么」的决策入口。
6. **缺少共同作品感**：一起研发出来的菜，没有被整理成一份可以被回顾、展示的私房菜单。

### 1.3 目标用户

**核心用户**

- 两个人共同生活、共同做饭，或经常一起研究菜谱的情侣/伴侣。
- 会自创菜、会根据教程做改良、会玩微波炉甜品/空气炸锅/小份烘焙等轻量实验。
- 愿意用手机拍照记录，但不愿意写长篇菜谱。

**扩展用户**

- 一个人住但喜欢研发菜品的家庭料理爱好者：可单独使用，把另一个成员席位空着。
- 偶尔来家里吃饭的朋友/家人：P2 可提供只读菜单分享，不进入 MVP。

**非目标用户**

- 只想看海量现成菜谱、不需要记录自己版本的人。
- 需要专业营养分析、热量管理、过敏原追踪的用户。
- 需要公开内容社区、粉丝和流量分发的创作者。

### 1.4 核心价值主张

1. **30 秒记下来**：照片 + 菜名 + 这次改了什么 + 结果，就能留下一个版本。
2. **每一次改良都有版本**：从当前版本 fork 出新版本，永远不覆盖上一次的尝试。
3. **两个人分别试吃、分别打分**：不把两个人的意见平均掉，保留「A 觉得刚好，B 觉得偏甜」。
4. **翻车也是资产**：失败版本进入「翻车博物馆」，避免重复踩坑。
5. **从菜单回到餐桌**：今晚吃什么直接从自己的菜单里选，而不是打开外卖软件。

### 1.5 与常见产品的差异

| 产品形态 | 它们通常解决什么 | 半勺的不同 |
| --- | --- | --- |
| 下厨房/菜谱网站 | 提供标准菜谱 | 半勺只关心「我们的版本」，不追求权威做法 |
| 小红书/收藏夹 | 收集教程和灵感 | 半勺把来源变成起点，继续记录改编和结果 |
| 备忘录/Notion | 自由记录 | 半勺用结构化版本、试吃、状态和今晚推荐，减少整理成本 |
| 情侣相册/日记 | 记录情绪和生活 | 半勺记录可复用的生活技能和共同作品 |
| 菜谱 App 的评分 | 给菜谱打星 | 半勺的两个成员分别评分，并保留版本之间的差异 |

### 1.6 产品原则

1. **先记录，后完善**：不强迫用户一开始就填完整食材和步骤。
2. **菜单优先于档案**：首页和核心入口要能回答「今晚吃什么」，而不是展示一个静态列表。
3. **版本优先于覆盖**：改良意味着创建新版本，旧版本不消失。
4. **双人独立评价**：两个人各自打分、各自备注，系统只做展示，不替他们做平均。
5. **允许不完美**：翻车、半成功、没做完都值得记录，不把「失败」藏起来。
6. **私密默认**：菜单只对空间成员可见，不做默认公开主页。
7. **轻量优先**：不做社区、不做推荐流、不做复杂聊天。

### 1.7 核心指标

MVP 关注「是否真的形成了两人共同维护的菜单」，而不是下载量。

| 指标 | 定义 | MVP 目标 |
| --- | --- | --- |
| 激活 | 创建空间后 7 天内至少新增 1 道菜，且空间有 2 名成员 | ≥ 40% 新建空间 |
| 核心内容 | 至少 3 道菜有 current version，且有 1 道菜存在 ≥ 2 个版本 | ≥ 50% 激活空间 |
| 双人试吃 | 至少 1 个版本被两名成员分别评分 | ≥ 40% 激活空间 |
| 今晚决策 | 每周至少使用一次「今晚吃什么」并选中菜品 | ≥ 2 次/周/活跃空间 |
| 次周留存 | 激活后第 2 周仍有新增菜品/版本/评分/今晚决策 | ≥ 35% |
| 复盘闭环 | 结果为 `failed/partial` 的版本中，至少填写了 `result_note` 或 `next_change` 的比例 | ≥ 50% |

---

## 2. 范围与版本规划

### 2.1 MVP（P0）

MVP 必须完成一条完整闭环：

> 注册 → 创建/加入空间 → 记录一道菜或复刻一道菜 → 基于当前版本改良出 v2 → 两个人分别试吃评分 → 从菜单里决定今晚吃什么 → 做完记录一次 cook log。

**P0 功能清单**

- 账号：邮箱 + 密码注册/登录/退出，HttpOnly 会话 Cookie。
- 空间：创建空间、邀请码/邀请链接、第二人加入、成员列表、空间重命名、已加入空间的基础切换。
- 菜单：菜品列表、状态筛选、设备筛选、时间筛选、关键词搜索、排序。
- 菜品：创建、编辑元信息、查看、归档；支持无版本的「待复刻」占位菜。
- 版本：创建 v1、基于任意版本 fork 新版本、版本时间线、设为当前版本、编辑版本内容。
- 快速记录：照片 + 菜名 + 本次改动 + 结果/评分，一次表单完成；高级字段折叠。
- 试吃：每个用户对每个版本 1—5 分 + 是否愿意再做 + 备注；双人分数分别展示。
- 当前版本：同一道菜可以保留多个版本，但只有一个 current version。
- 翻车博物馆：按版本结果 `failed` 聚合展示，不把整道菜永久标成失败。
- 今晚吃什么：按设备、耗时、状态筛选，从当前版本中返回候选菜品。
- 烹饪记录：记录一次实际烹饪（谁做的、什么时候、哪个版本、备注）。
- 首页：今晚入口、最近更新、待复刻、最近做过。
- 响应式：移动端优先，桌面端可用；PWA 可安装。
- 运维：单机 Docker Compose 部署、SQLite + 上传目录持久化、每日备份。

### 2.2 P1 增强

- Web Push：每天可配置的「今晚吃什么」提醒。
- 双人今晚否决/确认会话：一人发起，另一人可以接受或换一个。
- 从版本食材生成买菜清单；勾选后一键复制。
- 烹饪模式：大字号步骤、逐步勾选、屏幕常亮（Screen Wake Lock）。
- 版本差异视图：自动对比两个版本的食材/步骤变化。
- 「我们的私房菜单」海报或只读分享页。
- JSON + 图片 ZIP 导出；空间级数据导出。
- 邀请二维码；PWA 安装引导。
- 深色模式（若设计系统稳定后再做）。

### 2.3 P2 远期

- 从教程链接、截图或文本中 AI 辅助提取来源与食材，用户确认后入库。
- 公开只读菜单页、朋友点菜（不默认开放）。
- 多空间（例如「二人厨房」「和朋友的研究小组」）。
- 营养估算、过敏原标签、单位换算。
- 语音快速记录、步骤语音播报。
- 原生 App 壳或更好的离线编辑同步。

### 2.4 明确不做

- 不做公开菜谱社区、关注、评论、点赞、排行榜。
- 不做外卖、买菜配送、团购。
- 不做实时协同编辑（同一版本同时编辑）；MVP 用乐观锁避免静默覆盖。
- 不做视频上传和视频处理。
- 不做 AI 自动生成完整菜谱作为核心价值。
- 不做医疗/营养建议。
- MVP 不做原生 iOS/Android 客户端，先做响应式 Web + PWA。

---

## 3. 品牌与体验方向

### 3.1 视觉关键词

- **纸张感**：奶油底色、轻微暖灰边框、像一本放在厨房台面上的手写菜单。
- **餐具感**：半勺图形、圆角卡片、陶器色、蛋黄黄、香草绿。
- **实验感**：版本号、时间线、状态标签、翻车章、轻微手写批注。
- **克制的情侣感**：用「我们」「两个人」表达，不使用大量爱心、粉色和腻味文案。

### 3.2 Logo 方向

图标建议使用一个抽象勺子：

- 勺柄是一条略微弯曲的线；
- 勺面是一个半填充的半圆，像被舀走一半的酱汁；
- 默认使用赤陶橙 `#B44325`；
- 小尺寸只保留勺形轮廓，不依赖文字；
- 不用写实食物插画，避免在小图标里变糊。

### 3.3 色彩 Tokens

> 以下为逻辑 Token，前端使用 CSS Variables，并通过 Tailwind `@theme` 映射为工具类。下列组合已按 WCAG AA 复核，实现时仍须用自动化对比度测试防止回归。

| Token | 色值 | 用途 |
| --- | --- | --- |
| `--color-bg` | `#FAF6EE` | 页面背景，暖奶油纸色 |
| `--color-surface` | `#FFFDF8` | 卡片、弹层、输入框背景 |
| `--color-surface-muted` | `#F3EBDD` | 次级区域、空状态底 |
| `--color-ink` | `#2A2118` | 主文字，深咖色 |
| `--color-ink-muted` | `#7D6F60` | 次级文字 |
| `--color-line` | `#E8DDCE` | 分割线、卡片描边 |
| `--color-control-border` | `#8F8172` | 输入框、未选中控件等交互边界 |
| `--color-primary` | `#B44325` | 主操作、品牌强调，赤陶橙 |
| `--color-primary-hover` | `#9D351D` | 主操作 hover/active |
| `--color-primary-soft` | `#FCE7DD` | 主色浅底 |
| `--color-accent` | `#E4AE4B` | 蛋黄黄，仅作徽章/强调底色并搭配深色文字 |
| `--color-herb` | `#587448` | 香草绿，成功/待复刻 |
| `--color-berry` | `#AD5263` | 莓果红，用于失败/提醒的柔和变体 |
| `--color-danger` | `#BF4032` | 错误、危险操作 |

以上核心 Token 已按 WCAG AA 复核：`primary` 在 `bg`、`surface`、`surface-muted`、`primary-soft` 上的文字对比度均 ≥ 4.5:1，白字置于 `primary` 上也 ≥ 4.5:1；`herb`、`berry`、`danger` 在 `bg`/`surface` 上均 ≥ 4.5:1。`accent` 对浅色背景不足 3:1，禁止直接作为正文/图标色，只能作为底色并搭配 `ink`。`line` 只用于装饰性分割和卡片描边；输入框、可选择控件的边界必须使用 `control-border`（对 `surface` ≥ 3:1），焦点环使用 `primary`。后续新增颜色组合仍须通过自动化对比度检查。

**状态语义色**

| 状态 | 文字色 | 背景色 | 说明 |
| --- | --- | --- | --- |
| `signature` 招牌 | `#8A4F0F` | `#FBEBD3` | 稳定、愿意反复做 |
| `experiment` 实验中 | `#A84325` | `#FCE7DD` | 仍在调整 |
| `remake` 待复刻 | `#4F6B45` | `#E8F0E2` | 想吃、想再试、尚未稳定 |
| `failed` 翻车（版本结果） | `#7A4E5B` | `#F2E8EC` | 失败版本，保留但不推荐 |
| `archived` 已归档 | `#6F655A` | `#EEE9E1` | 隐藏，不在普通列表出现 |

### 3.4 字体与排版

- **正文字体**：`system-ui, -apple-system, "PingFang SC", "Microsoft YaHei", sans-serif`，优先使用系统字体，避免外部字体 CDN。
- **展示字体**：可选自托管 `Noto Serif SC` 子集，用于 Logo 旁标题、页面大标题和菜单封面；未加载时回退到 `"Songti SC", SimSun, serif`。
- **数字与版本号**：使用等宽或半等宽数字样式，例如 `v2`、`4.5`，让版本时间线有秩序感。
- **移动端字号**：正文 15—16px，辅助文字 13—14px，页面标题 26—32px，菜品名 22—28px。
- **行高**：正文 1.65，标题 1.25，中文长文本避免过宽，阅读区最大宽度约 720px。

### 3.5 圆角、间距与阴影

| Token | 值 | 用途 |
| --- | --- | --- |
| `--radius-sm` | `10px` | 标签、输入框小元素 |
| `--radius-md` | `16px` | 常规按钮、小卡片 |
| `--radius-lg` | `24px` | 主卡片、图片、底部弹层顶部 |
| `--radius-full` | `9999px` | 胶囊按钮、头像、状态标签 |
| `--shadow-card` | `0 8px 24px rgba(64, 44, 24, 0.06)` | 主卡片，不要过重 |
| `--shadow-float` | `0 12px 36px rgba(64, 44, 24, 0.14)` | 悬浮操作、底部导航 |

间距以 4px 为基准：4、8、12、16、20、24、32、40、48。移动端页面左右留白 20px，卡片内边距 16—20px；桌面端内容最大宽度 1120px。

### 3.6 动效

- 常规过渡 150—220ms，使用 `ease-out`。
- 卡片进入使用轻微上移 + 淡入；不要使用夸张弹跳。
- 版本时间线新增节点时可以使用 180ms 展开。
- 必须尊重 `prefers-reduced-motion: reduce`，关闭非必要动画。
- 图片懒加载，列表骨架屏使用轻微脉冲，不使用旋转 Loading 作为主要加载态。

### 3.7 基础组件清单

`Button`、`IconButton`、`Input`、`Textarea`、`Select`、`Chip`、`StatusBadge`、`RatingStars`、`RatingPair`、`DishCard`、`VersionCard`、`VersionTimeline`、`PhotoUploader`、`IngredientEditor`、`StepEditor`、`BottomNav`、`TopBar`、`Sheet`、`Dialog`、`Toast`、`EmptyState`、`ErrorState`、`Skeleton`。

组件必须覆盖默认、hover、active、focus-visible、disabled、loading 和错误状态；移动端点击目标最小 44×44px。

### 3.8 文案基调

语气像坐在厨房桌边说话，温暖但不做作，允许一点自嘲。

- 空菜单：`菜单还是空的。先做一道，哪怕只是微波炉蛋糕。`
- 没有当前版本：`这道菜还在脑子里，先记下想复刻的样子。`
- 翻车版本：`翻车也算配方。把原因记下来，下次少走一勺弯路。`
- 对方还没评分：`等 TA 试吃。`
- 双人评分不同：`一个说刚好，一个说偏甜，都记下来。`
- 今晚吃什么空结果：`筛选有点严格，放宽设备或时间试试。`
- 保存成功：`已存进我们的菜单。`

---

## 4. 信息架构与页面设计

### 4.1 路由表

| 路由 | 页面 | 访问条件 | 说明 |
| --- | --- | --- | --- |
| `/login` | 登录 | 未登录 | 邮箱 + 密码；登录后回到 `returnTo` 或首页 |
| `/register` | 注册 | 未登录 | 注册后进入 onboarding 或首页 |
| `/onboarding` | 创建/加入空间 | 已登录且无空间 | 创建空间；输入邀请码加入 |
| `/invite/:token` | 接受邀请 | 可未登录 | 未登录先登录/注册，再回到邀请确认 |
| `/` | 首页 | 已登录且有空间 | 今晚吃什么、最近动态、待复刻、最近做过 |
| `/menu` | 菜单 | 已登录且有空间 | 支持 `?view=all\|signature\|experiment\|remake\|failed` |
| `/tonight` | 今晚吃什么 | 已登录且有空间 | 筛选条件 + 候选菜品 + 换一批 + 就它了 |
| `/dishes/new` | 记一笔 | 已登录且有空间 | 快速记录新菜；高级字段可展开 |
| `/dishes/:dishId` | 菜品详情 | 空间成员 | 当前版本、版本时间线、双人试吃、烹饪记录 |
| `/dishes/:dishId/versions/new` | 新建版本 | 空间成员 | `?from=:versionId`；默认以当前版本为基底 |
| `/dishes/:dishId/versions/:versionId/edit` | 编辑版本 | 空间成员 | 编辑已有版本，带 revision 乐观锁 |
| `/settings/space` | 空间与邀请 | 空间成员 | 空间名、成员、邀请码/链接、离开/删除 |
| `/settings/account` | 账号设置 | 已登录 | 昵称、邮箱、修改密码、退出 |

首版不单独做 `/museum` 路由；「翻车博物馆」作为 `/menu?view=failed` 的一个视图存在，保证概念完整但实现不分裂。

### 4.2 导航

**移动端底部导航（4 项）**

1. 首页
2. 菜单
3. 记一笔（中间主按钮，赤陶橙圆形，点击进入 `/dishes/new`）
4. 我们（空间与账号设置）

`今晚吃什么` 不占底部 Tab，而是首页最显眼的主卡片和独立的 `/tonight` 页面；桌面端左侧导航可以同时显示「首页、菜单、今晚吃什么、记一笔、我们」。

移动端点击首页顶部的空间名可打开空间切换 Sheet；「我们」中也提供完整的已加入空间列表与切换入口。

**桌面端**

- 宽度 ≥ 1024px：左侧固定导航 220px，右侧内容最大宽度 1120px。
- 宽度 768—1023px：顶部导航 + 两列菜品网格。
- 宽度 < 768px：底部导航 + 单列卡片；底部内容需要留出 `safe-area-inset-bottom`。

### 4.3 页面说明

#### 4.3.1 首页 `/`

**目标**：让用户一打开就知道今晚可以吃什么，以及菜单最近发生了什么。

**模块顺序**

1. 顶部：品牌标识「半勺」+ 空间名 + 两个成员头像/昵称；如果伴侣尚未加入，显示邀请提示条。
2. 主视觉卡片「今晚吃什么」：按钮「帮我们选一道」进入 `/tonight`；次级链接「先看看菜单」。
3. 快捷操作：「记一笔」「待复刻」「翻车博物馆」。
4. 「正在实验」：当前状态为 `experiment` 的菜品卡片，最多 3 个，横向滚动。
5. 「待复刻」：状态为 `remake` 的菜品，最多 4 个；空状态显示「还没有想复刻的菜」。
6. 「最近做过」：最近 5 条 cook log，显示菜名、版本、日期、谁做的。
7. 「最近更新」：最近修改的菜品/版本，最多 5 条。

**空状态**

- 空间没有任何菜品：大空状态插画（半勺图标变体）+「菜单还是空的，先记下第一道菜」+ 主按钮「记一笔」。
- 没有伴侣：顶部提示「把另一半拉进来，你们看到的是同一份菜单」+ 按钮「去邀请」。

#### 4.3.2 菜单 `/menu`

**目标**：浏览、搜索、筛选所有菜品；同时能进入翻车版本视图。

**顶部**

- 页面标题「我们的菜单」+ 菜品数量。
- 搜索框：按菜名、标签、来源名、食材名搜索；输入 250ms 防抖。
- 主筛选 Tab：全部 / 招牌 / 实验中 / 待复刻 / 翻车博物馆。
- 筛选行：设备（微波炉、灶台、烤箱、空气炸锅、免开火）、耗时（≤15 分钟、≤30 分钟、≤60 分钟）、排序（最近更新、评分最高、最常做、字母序）。

**菜品卡片**

- 封面图（无图时用半勺占位图，不使用随机网络图片）。
- 菜名、状态徽章、版本号 `v2`。
- 双人评分：`A 4 · B 5`；未评分显示 `等 TA 试吃`。
- 设备与耗时：`微波炉 · 15 分钟`。
- 最近一次烹饪时间：`上次做：3 天前` 或 `还没做过`。
- 点击卡片进入菜品详情。

**翻车博物馆视图**

- 列表对象是版本，不是菜品：`菜名 v2` + 失败备注 + 失败时间 + 谁做的。
- 可看到同一道菜的其他版本存在，点击进入菜品详情对应版本。
- 顶部文案：`翻车也算配方。这里放没成功的版本，不丢人。`

**空状态**

- 全部为空：引导「记一笔」。
- 筛选为空：保留筛选条件，提供「清除筛选」。

#### 4.3.3 菜品详情 `/dishes/:dishId`

**目标**：一道菜的主页，展示当前版本、历史版本、双人试吃和烹饪记录。

**顶部区域**

- 封面图/照片条（当前版本最多 6 张；可横向滑动）。
- 菜名 + 状态徽章 + 标签。
- 双人评分摘要：两个头像，各自分数与「愿意再做」标记；未评分显示「等 TA 试吃」。
- 主操作：「基于这个版本改良」；次级操作：更多菜单（编辑菜品信息、设为当前版本、归档菜品）。
- 如果当前版本为空：显示「待复刻」空状态 + 主按钮「开始复刻」。

**当前版本卡片**

- 版本号 `v2 · 当前` + 版本标题（可选）+ 创建者 + 日期。
- `这次改了什么`：最醒目的文本，例如「糖从 40g 减到 30g，微波炉改为 700W 3 分钟」。
- 结果徽章：成功 / 还行 / 翻车 / 未测试。
- 设备、耗时、份数、来源（自创/改良 + 来源名/链接）。
- 食材清单：名称、用量、单位、备注；空时显示「还没补食材」。
- 步骤列表：编号 + 文本 + 可选小贴士；支持点击勾选（仅本地 UI 状态，P1 做持久化烹饪模式）。
- 设备参数：如「微波炉：700W，3 分钟，中途搅拌一次」；使用结构化键值或文本块。
- `这次结果` / `下次想改什么`：文本块。
- 照片条。

**版本时间线**

- 倒序排列：v3 → v2 → v1。
- 每项显示：版本号、当前标记、结果、改动摘要、创建者、日期、双方评分摘要。
- 每项操作：查看该版本、设为当前版本、以此为起点改良。
- 点击可切换展示指定版本内容；URL 可带 `?version=:versionId`，方便分享给自己。

**双人试吃**

- 两张并排/堆叠卡片：我的试吃、TA 的试吃。
- 每张显示：1—5 分、是否愿意再做、备注、最后更新时间。
- 我的卡片可编辑（点击「更新我的试吃」打开 Sheet 或内联表单）；TA 的卡片只读。
- 不显示一个平均分盖过两个人的分歧；如后续需要汇总，也只能作为次级信息，并保留双人原始分。

**烹饪记录**

- 最近 3 条 cook log。
- 按钮「我做好了」：打开底部 Sheet，默认当前版本、默认现在时间、可填备注，提交后记录 cook log。

#### 4.3.4 记一笔 `/dishes/new`

**目标**：30 秒内保存一道新菜的第一个版本。

**快速模式（默认）**

1. 照片（可选，最多 6 张，首张可设为封面）。
2. 菜名（必填，1—60 字）。
3. 来源：自创 / 改良（默认自创；选「改良」时出现来源名/链接，可后补）。
4. 这次改了什么/初版说明（必填，默认「初版」；1—300 字）。
5. 这次结果：成功 / 还行 / 翻车 / 还没做（默认「还没做」，做完再改也可以）。
6. 我的评分（可选）：1—5 星 + 愿不愿意再做。
7. 主按钮「存进菜单」。

**高级模式（折叠面板，可展开）**

- 菜品状态：招牌 / 实验中 / 待复刻（默认实验中；选择待复刻且无照片/版本时允许只保存菜名）。
- 标签：输入 + 推荐标签（微波炉、快手、甜品、咸口、空气炸锅、翻车预警、待改进等）。
- 食材编辑器：名称、用量、单位、备注；支持添加/删除/拖拽排序。
- 步骤编辑器：步骤文本、可选时长、可选贴士；支持添加/删除/排序。
- 设备与参数：多选设备 + 设备参数文本。
- 耗时（分钟）、份数、版本标题、下次想改什么。

**保存逻辑**

- 新菜 + 至少一个版本：在一个事务内创建 dish、v1、version_media、tasting（如有评分），并设置 `current_version_id = v1`。
- 仅保存「待复刻」占位菜：允许 `first_version` 为空，`current_version_id` 为空。
- 照片上传是异步的：选择后立即上传并显示进度；上传中的照片不能提交；上传失败可重试或移除；提交时只带已上传的 `media_id`。
- 编辑器草稿每 1 秒防抖写入 `localStorage`，保存成功或明确放弃后清除；再次打开同一路由时提示恢复草稿。

#### 4.3.5 新建/编辑版本 `/dishes/:dishId/versions/new`

**新建版本**

- 顶部固定提示：`基于 v2 改良`，让用户知道不会覆盖原版本。
- 默认完整预填基版本的食材、步骤、设备、耗时、份数、来源、照片；只要求填写「这次想改什么」。
- 结果默认 `untested`；如果用户选了「翻车」，显示开关「保留原版本为当前版本」，默认开启。
- 保存后创建新版本，`version_no = max(version_no) + 1`；如果 `set_as_current=true`，更新 dish.current_version_id。若新版本成为当前版本且结果为 `failed` 或 `untested`，原 `signature` 菜品会自动降为 `experiment`，编辑页在开关旁明确提示这一点。
- 保存成功回到菜品详情，聚焦/高亮新版本。

**编辑版本**

- 可编辑内容字段、结果、备注、标签、照片；不改变版本号和 `based_on_version_id`。
- PATCH 必须携带 `revision`；如果返回 409，展示冲突弹窗：`TA 刚刚改过这个版本，要刷新看看最新内容吗？`

#### 4.3.6 今晚吃什么 `/tonight`

**目标**：从自己的菜单里快速做决定，而不是打开外卖软件。

**顶部与筛选**

- 标题「今晚吃什么」+ 副标题「从我们的菜单里挑一道」。
- 筛选 Chips：设备（不限/微波炉/灶台/烤箱/空气炸锅/免开火）、最长耗时（不限/15/30/60 分钟）、是否包含实验菜（默认包含）。
- 点击「帮我们选」请求 3 个候选菜品。

**结果区**

- 主候选大卡片 + 两个备选小卡片；每张显示菜名、封面、状态、版本、耗时、来源、推荐理由。
- 推荐理由示例：`微波炉 · 15 分钟 · 你们一个 4 分一个 5 分`、`好久没做了`、`正在实验 · 刚好试试新版本`。
- 操作：「就它了」进入菜品详情并带 `?intent=cook`；「换一批」排除本次已展示的菜品重新请求；「重新筛选」回到筛选。
- 无结果：保留筛选并提示「菜单里还没有符合条件的菜，放宽一个条件，或者先去记一道」。

#### 4.3.7 空间与账号设置

**空间设置 `/settings/space`**

- 空间切换：列出已加入空间，标记当前空间；选择其他空间后更新本机 `activeSpaceId` 并回到该空间首页。若本地记录的 ID 已失效，则回退到最近加入的空间。
- 空间名编辑（1—30 字）。
- 成员列表：昵称、邮箱、角色（创建者/成员）、加入时间。
- 邀请卡片：邀请码/链接、过期时间、复制按钮、重新生成（旧邀请立即失效）。
- 邀请明文只在生成时展示；刷新页面后不保留，重新生成会使旧链接立即失效。
- 危险区：普通成员离开空间；创建者删除空间（需要输入空间名确认，P1 可提供导出后再删除）。成员离开前需二次确认，并明确告知将失去访问权且本人在该空间的试吃记录会被删除；菜品、版本与烹饪历史保留给剩余成员。
- 只有创建者可以生成邀请和删除空间；普通成员可以查看成员、离开空间。

**账号设置 `/settings/account`**

- 昵称修改。
- 邮箱显示（MVP 不改邮箱，避免验证流程）。
- 修改密码（需输入当前密码）。
- 退出登录。

### 4.4 低保真结构

**移动端首页**

```text
┌──────────────────────────────┐
│ 半勺   我们的厨房       [A][B] │
│                              │
│ ┌──────────────────────────┐ │
│ │ 今晚吃什么？              │ │
│ │ 从我们的菜单里挑一道      │ │
│ │ [ 帮我们选一道 ]  看看菜单 │ │
│ └──────────────────────────┘ │
│                              │
│  [记一笔] [待复刻] [翻车博物馆]│
│                              │
│ 正在实验                查看全部│
│ ┌────────┐ ┌────────┐        │
│ │ 封面图  │ │ 封面图  │  →     │
│ │ 微波炉  │ │ 空气炸  │        │
│ │ 蛋糕 v3 │ │ 鸡翅 v2 │        │
│ │ A4 · B5 │ │ 等TA试吃│        │
│ └────────┘ └────────┘        │
│                              │
│ 待复刻                        │
│  · 番茄牛腩              →   │
│  · 抹茶微波蛋糕          →   │
│                              │
│ 最近做过                      │
│  · 蒜香鸡翅 v2 · 昨天 · A     │
│                              │
│ ┌────┐ ┌────┐ ┌────┐ ┌────┐  │
│ │首页│ │菜单│ │ ＋ │ │ 我们│  │
│ └────┘ └────┘ └────┘ └────┘  │
└──────────────────────────────┘
```

**移动端菜品详情**

```text
┌──────────────────────────────┐
│ ← 返回菜单            ···     │
│ ┌──────────────────────────┐ │
│ │        菜品封面图         │ │
│ └──────────────────────────┘ │
│ 微波炉巧克力蛋糕              │
│ [实验中]  #甜品 #微波炉        │
│ A ★★★★☆ 4   B ★★★★★ 5       │
│ [ 基于当前版本改良 ]           │
│                              │
│ ┌─ 当前版本 v3 ─────────────┐ │
│ │ 糖减到 25g，700W 2分30秒   │ │
│ │ 结果：还行 · 15 分钟 · 2人份│ │
│ │ 食材：鸡蛋 / 可可粉 / ...   │ │
│ │ 步骤：1. ... 2. ...        │ │
│ │ 下次想改：再加 10 秒        │ │
│ └──────────────────────────┘ │
│                              │
│ 版本时间线                    │
│ ● v3 当前 · 还行 · 糖减到25g  │
│ │  [查看] [设为当前] [基于此改良]│
│ ○ v2 · 成功 · 加可可粉        │
│ ○ v1 · 还行 · 初版            │
│                              │
│ 双人试吃                      │
│ ┌──────────┐ ┌──────────┐    │
│ │ 我的：4分 │ │ TA：5分  │    │
│ │ 愿意再做  │ │ 愿意再做 │    │
│ └──────────┘ └──────────┘    │
│                              │
│ [ 我做好了 ]                  │
└──────────────────────────────┘
```

### 4.5 状态矩阵

| 页面/模块 | 加载 | 空 | 错误 | 权限/边界 |
| --- | --- | --- | --- | --- |
| 首页 | 骨架屏卡片 | 新空间引导 + 记一笔 | 重试按钮 + 保留缓存数据 | 无空间重定向 onboarding |
| 菜单 | 卡片骨架 | 空菜单/筛选为空 | 列表错误不阻塞筛选 | 归档菜品默认不显示 |
| 菜品详情 | 封面与内容骨架 | 无版本显示待复刻空态 | 404 显示「这道菜可能已归档或不存在」 | 非空间成员返回 404，不泄露存在性 |
| 记一笔 | 上传进度、提交 loading | 初始空表单 | 字段错误内联；上传失败可重试 | 最大 6 张照片，单张 10MB |
| 今晚吃什么 | 结果卡片骨架 | 无符合条件菜品 | 重试不丢失筛选 | 不推荐 archived/失败当前版本 |
| 邀请 | 验证中 | — | 过期/已用/已满/无效分别提示 | 邀请一次性，最多 2 人 |

---

## 5. 核心用户流程

### 5.1 注册、创建/加入空间与邀请

1. 用户注册（邮箱、密码、昵称），服务端创建会话并设置 HttpOnly Cookie。
2. 若用户没有任何空间，进入 `/onboarding`：
   - 创建空间：默认名称「我们的厨房」，创建者为 `owner`；创建完成后直接进入首页，并展示邀请卡片。
   - 加入空间：输入邀请码；服务端校验后加入。
3. 创建者生成邀请：服务端返回明文 token 仅一次，数据库只存 token 的哈希；邀请默认 7 天过期、单次使用。
4. 被邀请人打开 `/invite/:token`：
   - 未登录：跳转登录/注册，成功后回到邀请页。
   - 已登录：显示空间名与邀请人昵称，确认加入。
   - 加入成功后切换到该空间首页。MVP 允许用户加入多个空间，并在首页空间名或「我们」中提供基础切换；完整空间管理仍可在 P1 增强。
5. 服务端规则：空间活跃成员达到 2 人时，邀请返回 `SPACE_FULL`；过期返回 `INVITE_EXPIRED`；已使用返回 `INVITE_USED`；无效返回 `INVITE_INVALID`。
6. 用户可以单独使用空间，不阻塞核心功能；伴侣加入后自动看到已有菜单。

### 5.2 30 秒记下第一道菜

1. 用户点击底部「记一笔」。
2. 选择照片（可跳过）；照片后台上传并显示进度。
3. 填菜名，来源默认「自创」。
4. 「这次改了什么/初版说明」默认填「初版」，用户可改成「第一次做，面糊偏干」等。
5. 结果默认「还没做」；如果已经做过，点成功/还行/翻车，并可选自己的 1—5 分。
6. 点「存进菜单」：前端校验通过后调用 `POST /spaces/{space_id}/dishes`。
7. 服务端在事务中创建 `dish`、`dish_versions(v1)`、`version_media`、可选 `tasting`，设置 `current_version_id`。
8. 成功后跳转菜品详情；页面顶部 Toast「已存进我们的菜单」；如果未上传照片，显示「补一张照片」轻提示。

**时间预算**：不展开高级字段时，操作步骤 ≤ 3 次点击 + 2 个必填文本，移动端目标 30 秒内完成。

### 5.3 基于当前版本改良出 v2

1. 在菜品详情点击「基于当前版本改良」（或时间线某个历史版本的「以此为起点改良」）。
2. 进入 `/dishes/:dishId/versions/new?from=:versionId`。
3. 表单完整预填基底版本内容，顶部显示「基于 v2 改良，不会覆盖原版本」。
4. 用户只改需要改的字段，并填写「这次想改什么」（必填）。例如「糖从 40g 减到 30g，微波炉改为 700W 3 分钟」。
5. 选择结果（可暂时「还没做」）；如果选「翻车」，默认打开「保留原版本为当前版本」。
6. 提交 `POST /dishes/{dishId}/versions`：
   - 事务内计算 `version_no = max + 1`；
   - 创建新版本，`based_on_version_id` 指向基底版本；
   - `set_as_current=true` 时更新 `dishes.current_version_id`；
   - 更新 `dishes.updated_at` 与 `revision`。
7. 成功后跳转菜品详情并定位新版本；旧版本仍在时间线中。

### 5.4 双人试吃与评分

1. 任意成员打开菜品详情，在「双人试吃」中点击自己的卡片。
2. 选择 1—5 分：`1 翻车 / 2 将就 / 3 还能吃 / 4 不错 / 5 招牌`；选择「愿不愿意再做」；可选填备注。
3. 提交 `PUT /versions/{versionId}/tastings/me`，按 `(version_id, user_id)` upsert。
4. 对方打开同一页面时，能看到我的评分，但不能替我修改。
5. 双方都评分后，卡片同时展示两套结果，不把两人分数合并成单一分数；如果只有一方评分，另一方显示「等 TA 试吃」。
6. 如果评分时版本发生更新，允许继续提交，但备注应带上当前版本号；页面以服务端最新版本为准。

### 5.5 今晚吃什么

1. 从首页主卡片进入 `/tonight`。
2. 默认筛选：设备不限、耗时不限、包含实验菜；用户可调整。
3. 点击「帮我们选」，请求 `GET /spaces/{spaceId}/tonight?count=3&exclude=...`。
4. 服务端从当前版本中筛选候选并加权抽样，返回 3 个菜品和推荐理由。
5. 用户点「换一批」时，前端带上本轮已展示的 `dish_id` 作为 `exclude`；服务端尽量避开，候选不足时允许重复并减少数量。
6. 用户点「就它了」跳转 `/dishes/:dishId?intent=cook`，详情页出现「今晚做这道」提示。
7. 做完后用户点「我做好了」，创建 cook log；之后「今晚吃什么」会降低这道菜的近期权重。

### 5.6 记录一次烹饪与翻车

1. 在菜品详情点「我做好了」，默认选中当前版本；如果当前版本不是刚做的版本，可改为时间线中的其他版本。
2. 提交 `cook_logs`，记录 `cooked_by`、`cooked_at`、`version_id`、可选备注。
3. 如果这次结果不理想，用户可在版本详情中更新 `outcome=failed` 并填写 `result_note`；如果失败版本正是当前版本，系统会从今晚推荐中排除它，并把原本为 `signature` 的菜品自动降为 `experiment`。
4. 如果用户希望保留旧版本为当前，应在新建版本时关闭「设为当前」，或在时间线点击旧版本的「设为当前」。
5. 翻车版本会出现在「翻车博物馆」，但不会删除菜品或旧版本。

### 5.7 异常与边界流程

| 场景 | 行为 |
| --- | --- |
| 会话过期 | 任何 API 返回 401 → 清除前端用户态 → 跳转登录并带 `returnTo` |
| 邀请无效/过期/已用/已满 | 邀请页显示对应解释；已登录用户可返回首页或输入新邀请码 |
| 空间已有 2 人 | 不允许再生成可用邀请；已生成的未使用邀请加入时返回 `SPACE_FULL` |
| 图片上传失败 | 保留表单草稿与已填内容；图片项显示重试；不影响保存无图版本 |
| 编辑冲突 409 | 弹窗说明对方刚更新，可刷新最新版本或取消；不要直接覆盖 |
| 今晚无候选 | 显示空状态和放宽筛选建议，不清空用户已选条件 |
| 网络离线 | 顶部显示离线提示；不提交写入；草稿仍保存在本地；恢复后提示重试 |
| 菜品归档 | 从普通列表与今晚推荐中隐藏；直接访问详情可显示归档状态；可恢复 |
| 用户离开空间 | 离开后该用户失去访问权并删除其本人在该空间的试吃记录；菜品、版本与烹饪历史保留给剩余成员；创建者离开前必须转让或删除空间（MVP 只允许创建者删除） |

---

## 6. 领域模型与数据设计

### 6.1 核心概念

| 概念 | 英文 | 说明 |
| --- | --- | --- |
| 用户 | `User` | 一个登录账号；昵称在空间内显示 |
| 空间 | `Space` | 一份私房菜单的边界；MVP 最多 2 名成员 |
| 成员 | `SpaceMember` | 用户与空间的关系，角色为 `owner` 或 `member` |
| 菜品 | `Dish` | 一个稳定的菜名/作品概念，例如「微波炉巧克力蛋糕」 |
| 版本 | `DishVersion` | 一次具体做法/实验；有 `v1、v2...` 版本号，不覆盖历史 |
| 试吃 | `Tasting` | 某个成员对某个版本的独立评分与备注 |
| 媒体 | `Media` | 上传到空间的图片文件及其缩略图 |
| 烹饪记录 | `CookLog` | 某次实际烹饪行为的记录，用于最近做过和今晚推荐权重 |
| 邀请 | `Invite` | 一次性邀请令牌的哈希与过期时间 |

### 6.2 关键关系

- 一个空间有 1—2 个成员；创建者是 `owner`，另一个人是 `member`。
- 一个空间有多道菜；一道菜属于且只属于一个空间。
- 一道菜有 0—N 个版本；每个版本属于且只属于一道菜。
- 一道菜最多有一个 `current_version_id`，指向该菜的一个版本。
- 一个版本最多被每个当前成员评分一次；成员离开时会删除其本人在该空间的试吃，因此同一版本最多保留 2 条有效 tasting。
- 一个版本可以关联 0—6 张媒体图片；一张媒体可被多个版本引用（MVP 通常只用一次）。
- 一道菜可以有多条烹饪记录；烹饪记录必须指向一个具体版本。
- 版本结果 `outcome=failed` 是**版本级**的，不是菜品级状态；一道菜可以同时拥有成功版本和翻车版本。

### 6.3 ER 图

```mermaid
erDiagram
    USERS ||--o{ SESSIONS : has
    USERS ||--o{ SPACE_MEMBERS : joins
    SPACES ||--o{ SPACE_MEMBERS : contains
    USERS ||--o{ SPACES : owns
    SPACES ||--o{ INVITES : generates
    SPACES ||--o{ DISHES : contains
    SPACES ||--o{ MEDIA : stores
    USERS ||--o{ MEDIA : uploads
    DISHES ||--o{ DISH_VERSIONS : has
    DISHES ||--o| DISH_VERSIONS : current
    DISH_VERSIONS ||--o{ TASTINGS : receives
    USERS ||--o{ TASTINGS : rates
    DISH_VERSIONS ||--o{ VERSION_MEDIA : includes
    MEDIA ||--o{ VERSION_MEDIA : attached
    DISHES ||--o{ COOK_LOGS : cooked
    DISH_VERSIONS ||--o{ COOK_LOGS : cooked_as
    USERS ||--o{ COOK_LOGS : cooks
```

### 6.4 通用字段约定

- **主键**：`TEXT`，UUID v4 小写字符串，如 `4f0c...`。SQLite 不使用自增主键暴露在 API。
- **时间**：统一使用 UTC；数据库用 `DATETIME`/ISO-8601 文本保存，API 输出带 `Z` 的 ISO-8601。展示时按浏览器本地时区转换。
- **枚举**：数据库用 `TEXT` + `CHECK` 约束；API 用固定字符串枚举，不使用数字魔法值。
- **布尔值**：SQLite 用 `INTEGER` 0/1，API 用 JSON boolean。
- **JSON 文本**：SQLite 用 `TEXT` 保存序列化数组/对象；Pydantic 负责校验，服务层负责读取/写回。
- **软删除**：菜品使用 `status=archived` + `archived_at`，不物理删除；版本与媒体默认不提供删除接口。
- **外键**：每个连接都执行 `PRAGMA foreign_keys=ON`。
- **并发**：`dishes` 与 `dish_versions` 带 `revision INTEGER NOT NULL DEFAULT 1`。`DishUpdate`、`VersionUpdate` 和 `current-version` 请求必须带当前 `revision`，不匹配返回 409。`dishes.revision` 在每次成功的 `DishUpdate`、写入 `current_version_id`，或自动降级改变 `status` 时递增；同一事务因多种原因写 dish 也只递增一次。版本内容 PATCH（未触发降级）、评分和烹饪记录只更新相关 `updated_at`，不递增 `dishes.revision`。`dish_versions.revision` 只在成功的内容 PATCH 时递增，试吃写入不递增。

### 6.5 表结构

#### 6.5.1 `users`

| 字段 | 类型 | 约束 | 说明 |
| --- | --- | --- | --- |
| `id` | TEXT | PK | UUID |
| `email` | TEXT | NOT NULL, UNIQUE | 登录邮箱，服务层统一转小写并 trim |
| `password_hash` | TEXT | NOT NULL | Argon2id 哈希，不保存明文 |
| `nickname` | TEXT | NOT NULL | 1—24 字 |
| `created_at` | DATETIME | NOT NULL | UTC |
| `updated_at` | DATETIME | NOT NULL | UTC |

索引：`UNIQUE(email)`。

#### 6.5.2 `sessions`

| 字段 | 类型 | 约束 | 说明 |
| --- | --- | --- | --- |
| `id` | TEXT | PK | `SHA-256(session_token)` 十六进制字符串，不保存明文 token |
| `user_id` | TEXT | NOT NULL, FK users.id ON DELETE CASCADE | 所属用户 |
| `expires_at` | DATETIME | NOT NULL | 默认 30 天 |
| `created_at` | DATETIME | NOT NULL | 登录时间 |
| `last_used_at` | DATETIME | NOT NULL | 最近一次请求时间，可低频更新 |

索引：`INDEX(user_id)`、`INDEX(expires_at)`。

#### 6.5.3 `spaces`

| 字段 | 类型 | 约束 | 说明 |
| --- | --- | --- | --- |
| `id` | TEXT | PK | UUID |
| `name` | TEXT | NOT NULL | 1—30 字，默认「我们的厨房」 |
| `owner_id` | TEXT | NOT NULL, FK users.id | 创建者 |
| `created_at` | DATETIME | NOT NULL | UTC |
| `updated_at` | DATETIME | NOT NULL | UTC |

索引：`INDEX(owner_id)`。

#### 6.5.4 `space_members`

| 字段 | 类型 | 约束 | 说明 |
| --- | --- | --- | --- |
| `space_id` | TEXT | NOT NULL, FK spaces.id ON DELETE CASCADE | 空间 |
| `user_id` | TEXT | NOT NULL, FK users.id ON DELETE CASCADE | 成员 |
| `role` | TEXT | NOT NULL, CHECK IN ('owner','member') | 角色 |
| `joined_at` | DATETIME | NOT NULL | 加入时间 |

主键：`PRIMARY KEY(space_id, user_id)`；索引：`INDEX(user_id)`。

> 成员数上限（2 人）由服务层在 `BEGIN IMMEDIATE` 事务内校验，不依赖数据库触发器，方便后续扩展多空间。

#### 6.5.5 `invites`

| 字段 | 类型 | 约束 | 说明 |
| --- | --- | --- | --- |
| `id` | TEXT | PK | UUID |
| `space_id` | TEXT | NOT NULL, FK spaces.id ON DELETE CASCADE | 邀请的空间 |
| `token_hash` | TEXT | NOT NULL, UNIQUE | `SHA-256(token)`，明文只在创建响应中出现一次 |
| `created_by` | TEXT | NOT NULL, FK users.id | 邀请人，必须是 owner |
| `expires_at` | DATETIME | NOT NULL | 默认 7 天 |
| `used_at` | DATETIME | NULL | 使用时间 |
| `used_by` | TEXT | NULL, FK users.id | 使用者 |
| `created_at` | DATETIME | NOT NULL | 创建时间 |

索引：`INDEX(space_id, used_at, expires_at)`、`UNIQUE(token_hash)`。

业务规则：创建新邀请时，在事务内物理删除该空间所有未使用的旧邀请，已使用的邀请保留用于幂等和审计；一个空间同时只保留一个未使用邀请。旧链接因记录已删除而返回 `INVITE_INVALID`。加入时在事务内检查：未过期、未使用、空间成员 < 2、操作者不是已有成员。

#### 6.5.6 `dishes`

| 字段 | 类型 | 约束 | 说明 |
| --- | --- | --- | --- |
| `id` | TEXT | PK | UUID |
| `space_id` | TEXT | NOT NULL, FK spaces.id ON DELETE CASCADE | 所属空间 |
| `name` | TEXT | NOT NULL | 菜名，1—60 字 |
| `status` | TEXT | NOT NULL, CHECK IN ('signature','experiment','remake','archived') | 菜品状态；翻车不是菜品状态 |
| `tags_json` | TEXT | NOT NULL DEFAULT '[]' | 标签字符串数组，最多 10 个 |
| `cover_media_id` | TEXT | NULL, FK media.id ON DELETE SET NULL | 封面图 |
| `current_version_id` | TEXT | NULL, FK dish_versions.id ON DELETE SET NULL | 当前版本；可为空（待复刻占位菜） |
| `created_by` | TEXT | NOT NULL, FK users.id | 创建者 |
| `created_at` | DATETIME | NOT NULL | UTC |
| `updated_at` | DATETIME | NOT NULL | UTC；任何版本/评分/烹饪写入也更新 |
| `archived_at` | DATETIME | NULL | 归档时间；恢复时置空 |
| `revision` | INTEGER | NOT NULL DEFAULT 1 | 乐观锁版本号 |

索引：`INDEX(space_id, status, updated_at)`、`INDEX(space_id, updated_at)`、`INDEX(space_id, current_version_id)`。

说明：

- `current_version_id` 必须属于同一道菜，服务层校验。
- 菜品状态为 `experiment` 时必须存在 current version，且 current 的 `outcome` 可以是任意值；`remake` 可以为空；`archived` 可从任意状态进入。
- `signature` 必须有 current version，且 current 的 `outcome` 只能是 `success` 或 `partial`。显式改为 `signature` 时，若无 current 返回 409 `VERSION_REQUIRED`，有 current 但结果为 `failed/untested` 返回 409 `CURRENT_VERSION_NOT_STABLE`；其他写操作若使已为 `signature` 的菜的 current 变成 `failed/untested`，必须在同一事务内将其自动降为 `experiment`，不能留下不一致状态。
- 翻车不是菜品状态：通过版本 `outcome=failed` 表达，因此「保持 v1 为招牌 + v2 翻车」可以同时成立。

#### 6.5.7 `dish_versions`

| 字段 | 类型 | 约束 | 说明 |
| --- | --- | --- | --- |
| `id` | TEXT | PK | UUID |
| `dish_id` | TEXT | NOT NULL, FK dishes.id ON DELETE CASCADE | 所属菜品 |
| `version_no` | INTEGER | NOT NULL, CHECK >= 1 | 同一菜品内递增：1, 2, 3... |
| `version_title` | TEXT | NULL | 可选版本名，如「微波炉版」「减糖版」；≤60 字 |
| `source_type` | TEXT | NOT NULL, CHECK IN ('original','adapted') | 自创 / 改良 |
| `source_name` | TEXT | NULL | 来源名，如博主名、教程名；≤80 字 |
| `source_url` | TEXT | NULL | 来源链接；仅允许 http/https，≤500 字 |
| `change_summary` | TEXT | NOT NULL | 「这次改了什么」；1—300 字；v1 可为「初版」 |
| `outcome` | TEXT | NOT NULL, CHECK IN ('untested','success','partial','failed') | 版本结果；未测试/成功/还行/翻车 |
| `result_note` | TEXT | NULL | 这次结果说明，≤1000 字 |
| `next_change` | TEXT | NULL | 下次想改什么，≤500 字 |
| `ingredients_json` | TEXT | NOT NULL DEFAULT '[]' | 食材数组，见 6.6 |
| `steps_json` | TEXT | NOT NULL DEFAULT '[]' | 步骤数组，见 6.6 |
| `equipment_json` | TEXT | NOT NULL DEFAULT '[]' | 设备枚举数组 |
| `equipment_params_json` | TEXT | NOT NULL DEFAULT '[]' | 设备参数数组，如微波炉功率/时间 |
| `time_minutes` | INTEGER | NULL, CHECK BETWEEN 1 AND 1440 | 预计耗时，分钟 |
| `servings` | INTEGER | NULL, CHECK BETWEEN 1 AND 20 | 份数/人数 |
| `created_by` | TEXT | NOT NULL, FK users.id | 创建者 |
| `based_on_version_id` | TEXT | NULL, FK dish_versions.id ON DELETE SET NULL | 基于哪个版本改良 |
| `created_at` | DATETIME | NOT NULL | UTC |
| `updated_at` | DATETIME | NOT NULL | UTC |
| `revision` | INTEGER | NOT NULL DEFAULT 1 | 乐观锁 |

约束/索引：

- `UNIQUE(dish_id, version_no)`。
- `INDEX(dish_id, version_no DESC)`，用于时间线。
- `INDEX(dish_id, outcome)`，用于翻车博物馆。
- `CHECK(outcome IN (...))`、`CHECK(source_type IN ('original','adapted'))`。
- `based_on_version_id` 必须属于同一 `dish_id`（服务层校验）。
- 版本创建后不物理删除；编辑只更新内容字段与 `revision`。

#### 6.5.8 `tastings`

| 字段 | 类型 | 约束 | 说明 |
| --- | --- | --- | --- |
| `id` | TEXT | PK | UUID |
| `version_id` | TEXT | NOT NULL, FK dish_versions.id ON DELETE CASCADE | 版本 |
| `user_id` | TEXT | NOT NULL, FK users.id ON DELETE CASCADE | 试吃人 |
| `score` | INTEGER | NOT NULL, CHECK BETWEEN 1 AND 5 | 1 翻车 / 2 将就 / 3 还能吃 / 4 不错 / 5 招牌 |
| `would_repeat` | INTEGER | NULL, CHECK IN (0,1) | 是否愿意再做；允许暂不选择 |
| `note` | TEXT | NULL | 备注，≤500 字 |
| `created_at` | DATETIME | NOT NULL | UTC |
| `updated_at` | DATETIME | NOT NULL | UTC |

约束：`UNIQUE(version_id, user_id)`；索引：`INDEX(version_id)`。

业务规则：只有空间成员可以写入自己的 tasting；一个成员不能修改另一个成员的 tasting；两人分数分开返回。成员离开空间时，在事务内删除其本人在该空间所有版本的 tasting，其他成员的历史内容不受影响。

#### 6.5.9 `media`

| 字段 | 类型 | 约束 | 说明 |
| --- | --- | --- | --- |
| `id` | TEXT | PK | UUID |
| `space_id` | TEXT | NOT NULL, FK spaces.id ON DELETE CASCADE | 所属空间；决定访问权限 |
| `uploader_id` | TEXT | NOT NULL, FK users.id | 上传者 |
| `storage_key` | TEXT | NOT NULL, UNIQUE | 原图 WebP 相对路径，如 `{space_id}/2026/12/{id}.webp` |
| `thumbnail_key` | TEXT | NOT NULL, UNIQUE | 缩略图 WebP 相对路径 |
| `mime_type` | TEXT | NOT NULL | MVP 统一存 `image/webp` |
| `width` | INTEGER | NOT NULL | 处理后宽度 |
| `height` | INTEGER | NOT NULL | 处理后高度 |
| `byte_size` | INTEGER | NOT NULL | 原图处理后字节数 |
| `original_name` | TEXT | NULL | 原始文件名，仅用于调试，不参与展示 |
| `created_at` | DATETIME | NOT NULL | UTC |

索引：`INDEX(space_id, created_at)`、`INDEX(uploader_id)`。

#### 6.5.10 `version_media`

| 字段 | 类型 | 约束 | 说明 |
| --- | --- | --- | --- |
| `version_id` | TEXT | NOT NULL, FK dish_versions.id ON DELETE CASCADE | 版本 |
| `media_id` | TEXT | NOT NULL, FK media.id ON DELETE CASCADE | 媒体 |
| `sort_order` | INTEGER | NOT NULL DEFAULT 0 | 展示顺序；0 为第一张 |
| `created_at` | DATETIME | NOT NULL | UTC |

主键：`PRIMARY KEY(version_id, media_id)`；索引：`INDEX(media_id)`。

业务规则：一个版本最多 6 张；服务层校验所有 media 的 `space_id` 与版本文案所属空间一致；`sort_order` 去重排序。

#### 6.5.11 `cook_logs`

| 字段 | 类型 | 约束 | 说明 |
| --- | --- | --- | --- |
| `id` | TEXT | PK | UUID |
| `space_id` | TEXT | NOT NULL, FK spaces.id ON DELETE CASCADE | 空间，冗余便于查询 |
| `dish_id` | TEXT | NOT NULL, FK dishes.id ON DELETE CASCADE | 菜品 |
| `version_id` | TEXT | NOT NULL, FK dish_versions.id ON DELETE CASCADE | 实际做的版本 |
| `cooked_by` | TEXT | NOT NULL, FK users.id | 谁做的 |
| `cooked_at` | DATETIME | NOT NULL | 实际烹饪时间；默认当前时间，可回填 |
| `note` | TEXT | NULL | 本次备注，≤500 字 |
| `created_at` | DATETIME | NOT NULL | 记录创建时间 |

索引：`INDEX(space_id, cooked_at DESC)`、`INDEX(dish_id, cooked_at DESC)`、`INDEX(version_id)`。

### 6.6 JSON 字段格式

#### tags_json

```json
["微波炉", "甜品", "低糖", "实验"]
```

规则：去除首尾空白、去重；每个标签 1—20 字；最多 10 个；大小写保留原样，前端按原样展示。

#### ingredients_json

```json
[
  {
    "name": "低筋面粉",
    "amount": "30",
    "unit": "g",
    "note": "过筛"
  },
  {
    "name": "鸡蛋",
    "amount": "2",
    "unit": "个",
    "note": null
  }
]
```

规则：`amount` 使用字符串，允许「适量」「半勺」「1/2」等非数值表达；`name` 必填 1—60 字；`amount` ≤30 字；`unit` ≤20 字；`note` ≤120 字；最多 40 项。未来生成买菜清单时，再对可数值化的 amount 做解析。

#### steps_json

```json
[
  {
    "text": "鸡蛋和牛奶搅匀，筛入面粉和可可粉。",
    "duration_min": 3,
    "tip": "不要过度搅拌。"
  },
  {
    "text": "微波炉 700W 加热 2 分 30 秒，中途搅拌一次。",
    "duration_min": 3,
    "tip": null
  }
]
```

规则：`text` 必填 1—1000 字；`duration_min` 可选整数 0—1440；`tip` 可选 ≤300 字；最多 50 步；数组顺序即步骤顺序。

#### equipment_json 与 equipment_params_json

```json
["microwave", "oven"]
```

```json
[
  {
    "equipment": "microwave",
    "setting": "700W，3 分钟，中途搅拌一次"
  }
]
```

设备枚举：`stove`（灶台）、`microwave`（微波炉）、`oven`（烤箱）、`air_fryer`（空气炸锅）、`no_cook`（免开火）、`other`（其他）。`equipment_json` 可为空数组，表示未填写；`equipment_params_json` 的 `setting` ≤300 字；每个设备最多一条参数记录。

### 6.7 关键业务规则

1. **空间隔离**：除认证接口外，所有资源查询都必须先确认当前用户是资源所属空间的成员；非成员统一返回 404，避免泄露资源存在性。
2. **两人上限**：邀请加入时在 `BEGIN IMMEDIATE` 事务中重新统计活跃成员数；>=2 返回 `SPACE_FULL`。
3. **创建菜品**：`first_version` 为空时只允许 `status=remake`；否则在事务中创建 dish → v1 → version_media → 可选 tasting，再回填 `current_version_id`。如果 `status=signature`，还必须满足 `first_version.outcome IN ('success','partial')`，否则返回 `CURRENT_VERSION_NOT_STABLE`。
4. **版本号**：新版本号必须在事务内取 `SELECT MAX(version_no) FROM dish_versions WHERE dish_id=?` + 1；唯一约束作为最后防线。
5. **当前版本与招牌状态**：`set_as_current=true` 时更新 `dishes.current_version_id` 并递增 `dishes.revision`；如果新版本 `outcome=failed`，前端默认建议不设为当前，但服务端允许用户显式选择。任何操作把 `signature` 菜品的 current 变为 `failed/untested` 时，必须在同一事务内把菜品降为 `experiment`；`set_as_current=false` 不影响原 current 与菜品状态。
6. **设为当前版本**：只允许把该菜品自己的版本设为当前；更新 `dishes.revision` 与 `updated_at`，并按上一条处理 `signature` 自动降级。归档菜品不允许切换当前版本。
7. **归档**：`status=archived` 时设置 `archived_at`；恢复时必须在同一次 `DishUpdate` 中显式指定非归档目标状态并清空 `archived_at`，目标状态仍须满足 `signature/experiment/remake` 各自约束。归档菜品不进入普通菜单与今晚推荐。
8. **今晚候选**：只从 `status IN ('signature','experiment')`、有 current version、且 current version 的 `outcome IN ('success','partial','untested')` 的菜品中选择；如果 current version 是 failed，不推荐。
9. **搜索/筛选**：MVP 的单空间数据量很小（目标 < 1000 道菜），列表搜索、标签/设备过滤和排序在服务层读取该空间数据后完成；避免在 SQLite JSON 上写复杂 SQL。数据量增长后再引入 FTS5 或规范化表。
10. **数据清理**：上传后 24 小时仍未被任何 version_media 或 dish.cover 引用的 media，视为孤儿文件。清理任务必须在 `BEGIN IMMEDIATE` 事务内重新检查引用并删除数据库记录，提交后再删除文件；数据库删除失败时不能先动文件，文件删除失败则记录日志并由下次文件对账重试。
11. **成员离开**：`DELETE /spaces/{space_id}/members/me` 在同一事务内移除成员关系并删除该用户在该空间的全部 tasting；其创建的菜品、版本、烹饪记录保留并继续显示原昵称。成员离开后，owner 可重新生成邀请让新成员加入。

### 6.8 迁移与演进

- 使用 Alembic 管理 schema；首个 migration 创建全部 P0 表、CHECK 与索引。
- P1 需要购物清单时，新增 `shopping_items` 与 `shopping_item_sources`，从版本 `ingredients_json` 复制而来，不直接反向修改版本。
- P1 需要 Web Push 时，新增 `push_subscriptions`。
- P1 若需要「今晚双人否决」，新增 `tonight_sessions` / `tonight_votes`，不改动现有 dishes/versions 模型。
- 若未来从 SQLite 迁移到 PostgreSQL，保持服务层与仓储层边界，优先迁移 `DATETIME`、JSON 和事务语义；API 契约不变。

---

## 7. API 设计

### 7.1 通用约定

- **Base URL**：`/api/v1`。
- **格式**：请求/响应均为 `application/json; charset=utf-8`，上传接口为 `multipart/form-data`。
- **命名**：JSON 字段统一 `snake_case`，与 FastAPI/Pydantic 保持一致；前端通过 OpenAPI 生成 TypeScript 类型，减少手工维护。
- **认证**：除注册、登录、健康检查外，全部需要会话 Cookie。前端与 API 生产环境同源，Cookie 使用 `HttpOnly; Secure; SameSite=Lax; Path=/; Max-Age={SESSION_TTL_DAYS * 86400}`，名称为 `banshao_session`。
- **CSRF**：依靠同源部署 + `SameSite=Lax` + 服务端校验 `Origin`/`Referer` 白名单；不采用 localStorage 存 token。
- **时间**：ISO-8601 UTC，如 `2026-12-20T10:30:00Z`。
- **分页**：`page`（从 1 开始）+ `page_size`（默认 20，最大 100）；响应为 `{ "items": [], "total": 0, "page": 1, "page_size": 20 }`。
- **成功状态码**：创建 201，删除/退出 204，其余 200。
- **错误格式**：`application/problem+json`，统一为：

```json
{
  "code": "REVISION_CONFLICT",
  "message": "这道菜刚刚被另一位成员更新，请刷新后再试。",
  "details": {
    "current_revision": 8
  },
  "request_id": "req_01..."
}
```

### 7.2 公共响应对象

> 以下 JSON 示例为便于阅读省略了部分 `null`/可选字段；完整字段、必填性和默认值以 Pydantic schema 与生成的 OpenAPI 类型为准。

#### UserPublic

```json
{
  "id": "uuid",
  "nickname": "小半",
  "email": "user@example.com"
}
```

`email` 只对同空间成员或本人可见；非成员接口不返回用户对象。

#### MediaAsset

```json
{
  "id": "uuid",
  "url": "/api/v1/media/uuid?variant=full",
  "thumb_url": "/api/v1/media/uuid?variant=thumb",
  "width": 1600,
  "height": 1200,
  "mime_type": "image/webp",
  "byte_size": 184000,
  "created_at": "2026-12-20T10:30:00Z"
}
```

#### TastingView

```json
{
  "id": "uuid",
  "version_id": "uuid",
  "user_id": "uuid",
  "nickname": "小半",
  "score": 4,
  "would_repeat": true,
  "note": "甜度刚好，下次可以再加一点可可粉。",
  "is_me": true,
  "updated_at": "2026-12-20T10:30:00Z"
}
```

#### VersionSummary

包含时间线与菜品卡片所需的轻量信息：

```json
{
  "id": "uuid",
  "dish_id": "uuid",
  "version_no": 2,
  "version_title": "减糖版",
  "source_type": "adapted",
  "source_name": "某个微波炉蛋糕教程",
  "change_summary": "糖从 40g 减到 30g，700W 加热 3 分钟。",
  "outcome": "partial",
  "equipment": ["microwave"],
  "time_minutes": 15,
  "servings": 2,
  "cover_url": "/api/v1/media/uuid?variant=thumb",
  "created_by": {
    "id": "uuid",
    "nickname": "小半"
  },
  "based_on_version_id": "uuid",
  "tastings": [],
  "created_at": "2026-12-20T10:30:00Z",
  "updated_at": "2026-12-20T10:30:00Z",
  "revision": 1
}
```

#### VersionDetail

在 `VersionSummary` 基础上增加：

- `result_note`
- `next_change`
- `ingredients`：对象数组，见 6.6
- `steps`：对象数组，见 6.6
- `equipment_params`
- `media`：`MediaAsset[]`
- `tastings`：完整 `TastingView[]`

#### DishCard

```json
{
  "id": "uuid",
  "name": "微波炉巧克力蛋糕",
  "status": "experiment",
  "tags": ["微波炉", "甜品"],
  "cover_url": "/api/v1/media/uuid?variant=thumb",
  "current_version": {
    "id": "uuid",
    "version_no": 3,
    "outcome": "partial",
    "change_summary": "糖减到 25g，700W 2 分 30 秒。",
    "time_minutes": 15,
    "equipment": ["microwave"],
    "tastings": []
  },
  "last_cooked_at": "2026-12-18T12:00:00Z",
  "cook_count": 4,
  "created_at": "2026-12-01T10:00:00Z",
  "updated_at": "2026-12-20T10:30:00Z",
  "revision": 5
}
```

`current_version` 为 `null` 表示「待复刻」占位菜。

#### DishDetail

在 `DishCard` 基础上增加：

- `archived_at`
- `versions`：`VersionSummary[]`，按 `version_no DESC`
- `selected_version`：`VersionDetail | null`
- `cook_logs`：最近 10 条 `CookLog`

请求参数 `?version_id=:versionId` 可以切换 `selected_version`；不传时默认 current version；若没有 current version，则返回最新版本或 `null`（服务端统一：优先 current，其次最新，最后 null）。

#### CookLog

```json
{
  "id": "uuid",
  "dish_id": "uuid",
  "dish_name": "微波炉巧克力蛋糕",
  "version_id": "uuid",
  "version_no": 3,
  "cooked_by": {
    "id": "uuid",
    "nickname": "小半"
  },
  "cooked_at": "2026-12-18T12:00:00Z",
  "note": "这次多转了 10 秒，有点干。",
  "created_at": "2026-12-18T12:01:00Z"
}
```

### 7.3 认证接口

| 方法 | 路径 | 说明 | 请求体/参数 | 响应 |
| --- | --- | --- | --- | --- |
| POST | `/auth/register` | 注册并自动登录 | `email`, `password`, `nickname` | 201 `{user, spaces}` + Set-Cookie |
| POST | `/auth/login` | 登录 | `email`, `password` | 200 `{user, spaces}` + Set-Cookie |
| POST | `/auth/logout` | 退出当前会话 | — | 204，清除 Cookie |
| GET | `/auth/me` | 当前用户及空间摘要 | — | 200 `{user, spaces}` |
| PATCH | `/auth/me` | 修改昵称 | `nickname` | 200 `{user}` |
| POST | `/auth/change-password` | 修改密码 | `current_password`, `new_password` | 204；撤销其他会话，保留当前会话 |

规则：

- 邮箱 trim + 小写；格式校验；密码 8—128 字符；昵称 1—24 字。
- 注册邮箱冲突返回 409 `EMAIL_TAKEN`；登录失败统一返回 401 `INVALID_CREDENTIALS`，不区分邮箱不存在/密码错误。
- 登录和注册按 `IP + email` 限流：MVP 建议 10 次/分钟，超限 429 `RATE_LIMITED`。
- `spaces` 摘要包含：`id`, `name`, `role`, `joined_at`, `member_count`, `updated_at`，默认按 `joined_at DESC` 返回，供前端确定性回退到最近加入的空间。

### 7.4 空间与邀请接口

| 方法 | 路径 | 权限 | 说明 | 请求体/参数 | 响应 |
| --- | --- | --- | --- | --- | --- |
| GET | `/spaces` | 登录 | 当前用户加入的空间摘要列表，按 `joined_at DESC` | — | 200 `SpaceSummary[]` |
| POST | `/spaces` | 登录 | 创建空间并为 owner | `name`（1—30 字，可选，默认「我们的厨房」） | 201 `SpaceDetail` |
| GET | `/spaces/{space_id}` | 成员 | 空间详情、成员列表 | — | 200 `SpaceDetail` |
| PATCH | `/spaces/{space_id}` | owner | 重命名空间 | `name` | 200 `SpaceDetail` |
| POST | `/spaces/{space_id}/invites` | owner | 生成一次性邀请并替换旧未使用邀请 | — | 201 `{token, invite_url, expires_at}` |
| POST | `/invites/accept` | 登录 | 接受邀请加入空间 | `token` | 200 `SpaceDetail` |
| DELETE | `/spaces/{space_id}/members/me` | member | 离开空间并删除本人试吃 | — | 204；owner 调用返回 409 `OWNER_CANNOT_LEAVE` |
| DELETE | `/spaces/{space_id}` | owner | 删除空间 | `{ "confirm_name": "空间名" }` | 204；级联删除数据库记录并清理媒体文件 |

**SpaceDetail 示例**

```json
{
  "id": "uuid",
  "name": "我们的厨房",
  "owner_id": "uuid",
  "members": [
    {
      "user_id": "uuid",
      "nickname": "小半",
      "email": "a@example.com",
      "role": "owner",
      "joined_at": "2026-12-01T10:00:00Z"
    }
  ],
  "member_count": 1,
  "created_at": "2026-12-01T10:00:00Z",
  "updated_at": "2026-12-01T10:00:00Z"
}
```

邀请规则：

- 创建空间或接受一个尚未加入的空间邀请时，若用户当前成员关系已达 10 个，返回 409 `SPACE_LIMIT_REACHED`；已是成员的幂等接受不受影响。
- `token` 使用 `secrets.token_urlsafe(32)`；只在生成响应中返回明文一次。
- `invite_url = APP_BASE_URL.rstrip('/') + '/invite/' + token`。
- 空间已有 2 名成员时，生成邀请返回 409 `SPACE_FULL`。
- 生成新邀请时，在 `BEGIN IMMEDIATE` 事务内物理删除旧未使用邀请并插入新邀请；已被使用的邀请不变，因此旧未使用链接返回 `INVITE_INVALID`。
- 接受邀请时如果用户已经是该空间成员，幂等返回 200 空间详情；成员离开后再次使用旧邀请不会成功，owner 必须生成新邀请。
- 非 owner 成员离开时，在同一事务内删除成员关系及其在该空间所有版本的 tasting；其创建的菜品、版本和烹饪记录保留。

### 7.5 菜品、版本、试吃与烹饪接口

#### 7.5.1 菜品列表与搜索

`GET /api/v1/spaces/{space_id}/dishes`

| 参数 | 类型 | 默认 | 说明 |
| --- | --- | --- | --- |
| `status` | string | 不传时排除 archived | 逗号分隔：`signature,experiment,remake,archived` |
| `equipment` | string | — | `stove,microwave,oven,air_fryer,no_cook,other`，匹配当前版本设备 |
| `max_minutes` | int | — | 仅返回当前版本 `time_minutes <= max_minutes`；未填耗时的菜不匹配该筛选 |
| `q` | string | — | 搜索菜名、标签、来源名、食材名；trim 后 1—60 字 |
| `sort` | enum | `recent` | `recent` / `rating` / `most_cooked` / `name` |
| `page` | int | 1 | 页码 |
| `page_size` | int | 20 | 最大 100 |

响应：`Page<DishCard>`。默认按 `updated_at DESC`。`rating` 排序按已有试吃的平均分降序，同分按 `updated_at DESC`；不改变响应中的双人原始评分。

#### 7.5.2 翻车博物馆

`GET /api/v1/spaces/{space_id}/failed-versions?page=1&page_size=20`

返回 `Page<FailedVersionItem>`：

```json
{
  "id": "version_id",
  "dish_id": "uuid",
  "dish_name": "微波炉巧克力蛋糕",
  "version_no": 2,
  "outcome": "failed",
  "change_summary": "加了可可粉，微波 4 分钟。",
  "result_note": "太干，边缘焦了。下次减 30 秒。",
  "cover_url": "/api/v1/media/uuid?variant=thumb",
  "tastings": [],
  "created_at": "2026-12-10T10:00:00Z",
  "created_by": {
    "id": "uuid",
    "nickname": "小半"
  }
}
```

按创建/更新时间倒序；只查询版本 `outcome=failed`，包含已归档菜品下的失败版本（仍显示归档标记由前端决定）。

#### 7.5.3 菜品创建与详情

| 方法 | 路径 | 说明 | 请求体/参数 | 响应 |
| --- | --- | --- | --- | --- |
| POST | `/spaces/{space_id}/dishes` | 创建菜品，可同时创建 v1 | `DishCreate` | 201 `DishDetail` |
| GET | `/dishes/{dish_id}` | 菜品详情 | `?version_id=:versionId` 可选 | 200 `DishDetail` |
| PATCH | `/dishes/{dish_id}` | 修改菜名/状态/标签/封面；归档/恢复 | `DishUpdate`（必须含 `revision`） | 200 `DishCard` |

**DishCreate（快速记录）**

```json
{
  "name": "微波炉巧克力蛋糕",
  "status": "experiment",
  "tags": ["微波炉", "甜品"],
  "cover_media_id": null,
  "first_version": {
    "version_title": null,
    "source_type": "adapted",
    "source_name": "某个微波炉蛋糕教程",
    "source_url": "https://example.com/recipe",
    "change_summary": "糖减到 30g，微波炉 700W 3 分钟。",
    "outcome": "partial",
    "result_note": "中间有点湿，下次多转 20 秒。",
    "next_change": "加 10g 可可粉，700W 3 分 20 秒。",
    "ingredients": [
      { "name": "鸡蛋", "amount": "2", "unit": "个", "note": null },
      { "name": "可可粉", "amount": "20", "unit": "g", "note": "过筛" }
    ],
    "steps": [
      { "text": "鸡蛋打散，加入可可粉拌匀。", "duration_min": 2, "tip": null },
      { "text": "微波炉 700W 加热 3 分钟。", "duration_min": 3, "tip": "中途搅拌一次。" }
    ],
    "equipment": ["microwave"],
    "equipment_params": [
      { "equipment": "microwave", "setting": "700W，3 分钟，中途搅拌一次" }
    ],
    "time_minutes": 15,
    "servings": 2,
    "media_ids": ["uuid"],
    "tasting": {
      "score": 4,
      "would_repeat": true,
      "note": "偏湿润，但味道不错。"
    }
  }
}
```

**DishCreate 规则**

- `first_version` 为空/`null` 时，`status` 必须是 `remake`，用于「待复刻」占位菜；其他状态返回 422 `VALIDATION_ERROR`。
- 有 `first_version` 时：默认 `status=experiment`；创建 v1；`current_version_id=v1`；如果 `cover_media_id` 为空且 `media_ids` 非空，自动取第一张作为封面。
- 若 `status=signature`，`first_version.outcome` 必须是 `success` 或 `partial`，否则返回 409 `CURRENT_VERSION_NOT_STABLE`。
- `tasting` 只写入当前登录用户；`score` 1—5；`would_repeat` 可为 null。
- `cover_media_id` 非空时必须属于当前空间；不能引用其他空间的媒体。
- 所有 `media_ids` 必须属于该空间；最多 6 张；同一 media 只能出现一次。
- 所有字符串 trim；空字符串转为 null（`change_summary` 除外，必填）。

**DishUpdate 规则**

- 允许字段：`name`、`status`、`tags`、`cover_media_id`、`revision`。
- `cover_media_id` 非空时必须属于该菜品所在空间；改为 `null` 表示取消封面。
- `status=archived` 时设置 `archived_at`；从 archived 恢复时必须在同一请求中传目标状态 `experiment`、`signature` 或 `remake`，并清空 `archived_at`。
- `status=experiment` 或 `signature` 都要求存在 current version，缺失时返回 409 `VERSION_REQUIRED`；`remake` 允许无版本。
- 在存在 current version 的前提下，设置 `signature` 还要求其 `outcome` 为 `success` 或 `partial`，否则返回 409 `CURRENT_VERSION_NOT_STABLE`。
- 成功更新后 `revision += 1`、`updated_at = now`。

#### 7.5.4 版本接口

| 方法 | 路径 | 说明 | 请求体/参数 | 响应 |
| --- | --- | --- | --- | --- |
| POST | `/dishes/{dish_id}/versions` | 基于某版本或另起一版创建新版本 | `VersionCreate` | 201 `VersionDetail` |
| PATCH | `/versions/{version_id}` | 编辑版本；可替换照片/食材/步骤 | `VersionUpdate`（必须含 `revision`） | 200 `VersionDetail` |
| POST | `/dishes/{dish_id}/current-version` | 设置当前版本 | `{version_id, revision}`（dish revision） | 200 `DishCard` |

**VersionCreate**

字段与 `dish_versions` 对应；另外接受：

- `based_on_version_id`：可选，必须属于同一 dish；用于时间线和后续 diff。
- `set_as_current`：boolean，默认 `true`。如果 `outcome=failed`，前端建议默认传 `false`，但 API 允许 `true`。
- `set_as_current=true` 时原子更新 `dishes.current_version_id` 并递增 `dishes.revision`；若 dish 原为 `signature` 且新版本 `outcome IN ('failed','untested')`，同时把 dish 降为 `experiment`，只递增一次 revision。`set_as_current=false` 时只更新 `dishes.updated_at`。
- `media_ids`：最多 6 个，必须属于同一空间；传空数组表示无图。
- `tasting`：可选，创建后同时 upsert 当前用户对此新版本的试吃。

**VersionUpdate**

- 允许：`version_title`, `source_type`, `source_name`, `source_url`, `change_summary`, `outcome`, `result_note`, `next_change`, `ingredients`, `steps`, `equipment`, `equipment_params`, `time_minutes`, `servings`, `media_ids`, `revision`。
- 不允许改 `dish_id`, `version_no`, `based_on_version_id`, `created_by`。
- 若传 `media_ids`，必须是同空间、去重且最多 6 个；完整替换该版本的媒体关联。
- 修改成功后递增版本 `revision`、更新 `dish.updated_at = now`；如果 `media_ids` 变化，重写 `version_media`。
- 如果被编辑的是当前版本，且新 `outcome IN ('failed','untested')`，同时把原本为 `signature` 的 dish 降为 `experiment`，并递增一次 `dishes.revision`；否则不递增 `dishes.revision`。
- 版本属于归档菜品时返回 409 `ARCHIVED_DISH`；需要先恢复菜品。

**切换当前版本**

- `POST /dishes/{dish_id}/current-version` 校验 dish revision 与目标版本归属，只允许同一菜品的版本。
- 归档菜品返回 409 `ARCHIVED_DISH`；revision 过期返回 409 `REVISION_CONFLICT`。
- 成功时更新 `current_version_id`、`updated_at` 并递增 `dishes.revision`；若目标版本为 `failed/untested` 且菜品原为 `signature`，同时降为 `experiment`，只递增一次 revision。
- 显式把失败版本设为当前是允许的：菜品保留在菜单中用于复盘，但不会进入今晚候选。

**版本创建事务**

1. 锁定/开启 `BEGIN IMMEDIATE` 事务。
2. 校验 dish 存在、属于当前空间、未归档。
3. 校验 `based_on_version_id`（如提供）属于同一 dish。
4. 计算新 `version_no` 并插入 `dish_versions`。
5. 写 `version_media`（如有）。
6. 如同时传入 `tasting`，写当前用户的 tasting。
7. 如果 `set_as_current=true`，更新 `dishes.current_version_id`、按规则自动降级并递增 `dishes.revision`；无论是否设置当前，都更新 `dishes.updated_at`。
8. 提交事务。

#### 7.5.5 试吃接口

| 方法 | 路径 | 说明 | 请求体 | 响应 |
| --- | --- | --- | --- | --- |
| PUT | `/versions/{version_id}/tastings/me` | 创建或更新当前用户试吃 | `{score, would_repeat, note}` | 200 `TastingView` |
| DELETE | `/versions/{version_id}/tastings/me` | 删除当前用户试吃 | — | 204 |

规则：

- `score` 必填 1—5；`would_repeat` 可空；`note` ≤500 字。
- 当前用户必须是版本所属空间的成员；否则 404。
- 写入成功后更新该版本 `updated_at`、所属 dish `updated_at`（不强制递增 dish.revision，避免无关评分导致编辑冲突）。
- 同一 `(version_id, user_id)` 唯一；重复 PUT 是幂等 upsert。

#### 7.5.6 烹饪记录接口

`POST /api/v1/versions/{version_id}/cook-logs`

```json
{
  "cooked_at": "2026-12-20T11:30:00Z",
  "note": "这次两个人一起做，微波炉 700W 3 分钟。"
}
```

- `cooked_at` 可选，默认当前 UTC；不允许超过当前时间 + 5 分钟；允许回填过去时间。
- 服务端自动从版本推导 `dish_id`、`space_id`，写入 `cooked_by=当前用户`。
- 返回 201 `CookLog`；同时更新 dish.updated_at。

#### 7.5.7 媒体接口

| 方法 | 路径 | 说明 | 请求/响应 |
| --- | --- | --- | --- |
| POST | `/spaces/{space_id}/media` | 上传图片 | `multipart/form-data`，字段 `file`；返回 201 `MediaAsset` |
| GET | `/media/{media_id}` | 访问图片 | `?variant=full\|thumb`；必须为所属空间成员；返回图片字节流 |

上传限制：

- 支持 JPEG/PNG/WebP；上限 10MB；单张图片在服务端解码后转为 WebP。
- 原图最长边限制 2000px；缩略图最长边 640px；保留 EXIF 方向后移除 EXIF。
- 防止解压炸弹：Pillow 设置 `MAX_IMAGE_PIXELS`，超限拒绝；损坏文件返回 422 `INVALID_IMAGE`。
- MVP 媒体存储为本地文件系统，路径 `{UPLOAD_DIR}/{space_id}/{yyyy}/{mm}/{media_id}.webp` 与 `{media_id}_thumb.webp`；`storage_key` 只存相对路径，绝不把用户输入拼进路径。
- 访问媒体必须通过鉴权接口；生产环境可由 Nginx 使用 `X-Accel-Redirect` 交给内部文件服务，但业务鉴权逻辑不变。
- 响应头：`Cache-Control: private, no-store`。媒体虽创建后不变，但访问权可能随成员离开或空间删除立即撤销，因此不写入浏览器持久 HTTP 缓存。

### 7.6 首页与今晚接口

#### 7.6.1 首页概览

`GET /api/v1/spaces/{space_id}/overview`

```json
{
  "space": {
    "id": "uuid",
    "name": "我们的厨房",
    "member_count": 2
  },
  "counts": {
    "dishes": 18,
    "versions": 31,
    "failed_versions": 4,
    "cooked_this_month": 7
  },
  "recent_experiments": [],
  "want_to_remake": [],
  "recent_cook_logs": [],
  "recent_updates": []
}
```

各列表最多 5 条，结构与 `DishCard` / `CookLog` 对应；首页不返回全量版本内容。

#### 7.6.2 今晚吃什么

`GET /api/v1/spaces/{space_id}/tonight`

| 参数 | 类型 | 默认 | 说明 |
| --- | --- | --- | --- |
| `count` | int | 3 | 1—5 |
| `equipment` | string | — | 单个设备枚举；不传为不限 |
| `max_minutes` | int | — | 最大耗时 |
| `include_experiment` | bool | true | 是否包含 `status=experiment` 的菜 |
| `exclude` | string | — | 逗号分隔的 dish_id，本轮已展示过的菜品；服务层尽量排除 |

候选规则：

1. 属于该空间、未归档、有 current version。
2. `status=signature` 始终可候选；`status=experiment` 仅在 `include_experiment=true` 时候选；`remake/archived` 不候选。
3. current version 的 `outcome` 必须为 `success`/`partial`/`untested`；`failed` 不候选。
4. 如果传了 `equipment`，current version 的 `equipment` 必须包含它；如果传了 `max_minutes`，current version 的 `time_minutes` 必须非空且 <= 该值。
5. 排除 `exclude` 中的 dish；若排除后不足 `count`，再从不排除的候选中补足；仍不足时返回实际数量。

加权抽样建议（服务层实现，便于测试和调参）：

```text
base =
  success/partial 的当前版本：3.0
  untested 的当前版本：2.0

rating_bonus =
  有试吃记录：平均分（1—5）的 0.8 倍
  无试吃记录：0

status_bonus =
  signature：+1.2
  experiment：+0.3

freshness_bonus =
  从未做过：+0.8
  最近一次烹饪 <= 3 天：-1.2
  4—7 天：-0.5
  8—14 天：0
  > 14 天：+0.6

weight = max(0.2, base + rating_bonus + status_bonus + freshness_bonus)
```

使用无放回加权抽样选出最多 `count` 个候选；排除集合只在还有剩余候选时生效。响应示例（`dish` 为 `DishCard` 的精简摘要）：

```json
{
  "items": [
    {
      "dish": {
        "id": "uuid",
        "name": "微波炉巧克力蛋糕",
        "status": "experiment",
        "cover_url": "/api/v1/media/uuid?variant=thumb",
        "current_version_id": "uuid"
      },
      "version_id": "uuid",
      "version_no": 3,
      "outcome": "partial",
      "reason": "微波炉 · 15 分钟 · 你们上次一个给 4 分、一个给 5 分",
      "reason_codes": ["equipment_match", "time_match", "both_liked"]
    }
  ],
  "applied_filters": {
    "equipment": "microwave",
    "max_minutes": 30,
    "include_experiment": true,
    "exclude_count": 1
  }
}
```

### 7.7 错误码

| HTTP | code | 触发场景 | 前端处理 |
| --- | --- | --- | --- |
| 400 | `INVITE_INVALID` | 邀请 token 不存在/格式错误 | 显示邀请无效，可返回首页/输入新码 |
| 400 | `BAD_REQUEST` | 通用参数错误 | 显示 message |
| 401 | `UNAUTHENTICATED` | 未登录/会话过期 | 跳转登录并带 returnTo |
| 401 | `INVALID_CREDENTIALS` | 登录邮箱或密码错误 | 表单内联提示，不区分具体原因 |
| 403 | `FORBIDDEN` | 已登录但角色不允许（如非 owner 生成邀请） | 显示无权限说明 |
| 404 | `NOT_FOUND` | 资源不存在或用户不是空间成员 | 显示不存在；不要暴露真实原因 |
| 409 | `EMAIL_TAKEN` | 注册邮箱已存在 | 提示去登录 |
| 409 | `INVITE_USED` | 邀请已被使用 | 提示邀请已失效 |
| 409 | `SPACE_FULL` | 空间已有 2 名成员 | 提示空间已满 |
| 409 | `SPACE_LIMIT_REACHED` | 用户已加入 10 个空间仍尝试创建或接受新空间 | 提示删除或退出不用的空间 |
| 409 | `OWNER_CANNOT_LEAVE` | owner 尝试直接离开 | 引导删除空间或后续转让 |
| 409 | `REVISION_CONFLICT` | DishUpdate、VersionUpdate 或 current-version 的 revision 落后 | 弹出刷新确认，不静默覆盖 |
| 409 | `VERSION_REQUIRED` | 试图把无版本菜品设为 signature/experiment | 引导先添加版本 |
| 409 | `CURRENT_VERSION_NOT_STABLE` | 当前版本为 `failed/untested` 时显式把菜品设为招牌 | 显示原因，建议保留或选择一个成功/还行的版本 |
| 409 | `ARCHIVED_DISH` | 对归档菜品创建/编辑/切换版本 | 引导先恢复菜品 |
| 410 | `INVITE_EXPIRED` | 邀请过期 | 提示重新生成邀请 |
| 413 | `MEDIA_TOO_LARGE` | 单张图片超过 10MB | 提示压缩/换图 |
| 415 | `UNSUPPORTED_MEDIA_TYPE` | 不支持的图片类型 | 提示支持格式 |
| 422 | `VALIDATION_ERROR` | Pydantic/业务字段校验失败 | 按字段 errors 内联展示 |
| 422 | `INVALID_VERSION_BASE` | `based_on_version_id` 不属于该菜品 | 提示刷新页面 |
| 422 | `INVALID_IMAGE` | 图片解码失败/损坏 | 提示换一张 |
| 429 | `RATE_LIMITED` | 登录/接口过于频繁 | 显示稍后再试，读取 `Retry-After` |
| 500 | `INTERNAL_ERROR` | 未捕获异常 | 通用错误页 + request_id，不返回堆栈 |

FastAPI 应统一注册异常处理器，将 `RequestValidationError`、`HTTPException`、业务异常 `AppError` 转换为以上 problem+json 结构；生产环境关闭 debug 和交互式文档（或仅内网开启 `/docs`）。

---

## 8. 前端架构

### 8.1 技术选型

| 类别 | 选型 | 说明 |
| --- | --- | --- |
| 框架 | React 19（或团队当前稳定版） | 函数组件 + Hooks，不引入 Class 组件 |
| 语言 | TypeScript 5.x，`strict: true` | 不使用 `any` 绕过业务类型；API 类型由 OpenAPI 生成 |
| 构建 | Vite | 快速开发、按路由懒加载、生产构建输出静态文件 |
| 样式 | Tailwind CSS 4.x | CSS-first token + 工具类；禁止在组件中散落大量十六进制色值 |
| 路由 | React Router（data router） | 嵌套路由、懒加载、错误边界、loader 可用于关键页面 |
| 服务端状态 | TanStack Query | 缓存、失效、重试、乐观更新；不把服务端数据放进全局 store |
| 表单 | React Hook Form + Zod | 食材/步骤使用 `useFieldArray`；前后端校验规则保持一致 |
| API 类型 | `openapi-typescript` + `openapi-fetch` | 从 FastAPI `/api/v1/openapi.json` 生成类型，减少手写 DTO |
| 轻量 UI 状态 | React Context 或 Zustand（可选） | 仅放侧栏/Sheet/草稿提示等本地 UI 状态 |
| 无障碍原语 | Radix UI 或 Headless UI（二选一） | Dialog/Sheet/Select 等需要焦点管理的组件优先使用无样式原语 |
| 图标 | lucide-react | 统一线性图标，不引入多套图标库 |
| 日期 | date-fns | 仅用于本地化展示，服务端时间始终 UTC |
| PWA | vite-plugin-pwa / Workbox | 预缓存应用壳；API 不做离线写入 |
| 测试 | Vitest + React Testing Library + Playwright + MSW | 具体范围见第 11 节 |

包管理器建议使用 `pnpm`，Node 使用当前 LTS；版本通过 lockfile 锁定。

### 8.2 目录结构

```text
frontend/
  src/
    app/
      router.tsx
      providers.tsx
      layouts/
        AppLayout.tsx
        AuthLayout.tsx
    pages/
      LoginPage.tsx
      RegisterPage.tsx
      OnboardingPage.tsx
      InvitePage.tsx
      HomePage.tsx
      MenuPage.tsx
      TonightPage.tsx
      DishDetailPage.tsx
      DishCreatePage.tsx
      VersionEditorPage.tsx
      SpaceSettingsPage.tsx
      AccountSettingsPage.tsx
      NotFoundPage.tsx
    features/
      auth/
      spaces/
      dishes/
      versions/
      tasting/
      tonight/
      media/
    components/
      ui/           # Button, Input, Sheet, Dialog, Toast, Skeleton...
      brand/        # Logo, HalfSpoonMark, EmptyIllustration
    lib/
      api/          # client, generated types, error mapping
      query/        # query keys, invalidate helpers
      storage/      # draft localStorage helpers
      utils/        # cn, date, text, image validation
    stores/
      uiStore.ts
    styles/
      index.css     # @import tailwindcss + @theme tokens
  public/
    icons/
    manifest.webmanifest
  tests/
    e2e/
  vite.config.ts
  tsconfig.json
```

### 8.3 路由与访问控制

1. 应用启动请求 `GET /auth/me`。
2. 未登录访问受保护路由 → 重定向 `/login?returnTo=...`。
3. 已登录但没有空间 → 重定向 `/onboarding`；`/invite/:token` 是例外，允许先加入空间。
4. 已登录且有空间访问 `/login`、`/register` → 重定向 `/`。
5. `activeSpaceId` 存在本机 `localStorage`，启动时只接受 `/auth/me` 的 `spaces` 摘要中仍然存在的 ID；缺失或失效时回退到最近加入的空间。真正权限始终以后端 membership 校验为准。
6. 切换空间时更新 `activeSpaceId`、清除依赖旧空间的选择状态并回到新空间首页；Query Key 均包含 `spaceId`，避免跨空间串缓存。
7. 404 与 403 统一走路由错误边界；非空间成员由后端返回 404，前端展示「找不到这道菜」。
8. `returnTo` 只接受本站相对路径（以单个 `/` 开头，且不能是 `//`、带 scheme 或反斜杠），否则回退到 `/`。

### 8.4 服务端状态与 Query Key

```text
['me']
['spaces']
['space', spaceId]
['overview', spaceId]
['dishes', spaceId, filters]
['failed-versions', spaceId, page]
['dish', spaceId, dishId, versionId?]
['tonight', spaceId, filters, excludeIds]
```

约定：

- `staleTime`：用户/空间 5 分钟；菜品详情 30 秒；首页概览 30 秒；今晚结果 0（每次点选都重新请求）。
- 创建/编辑菜品、创建/编辑版本、设为当前、归档后：失效 `dishes`、`dish`、`overview`、`tonight` 相关查询。
- 评分成功：先乐观更新当前 `dish` 查询里的 `tastings`，失败回滚并 Toast；同时失效 `overview` 与 `tonight`。
- 记录烹饪成功：乐观插入当前详情页的 `cook_logs` 顶部并更新 `last_cooked_at`，失败回滚；失效 `overview` 与 `tonight`。
- 写操作 mutation 默认不自动重试，避免重复创建版本/烹饪记录；GET 仅对网络错误和 5xx 重试最多 2 次。
- 所有 401 由 API client 统一捕获并跳转登录；不要在每个组件重复写跳转。
- 登录、退出、401 或切换账号时清空 QueryClient 与内存中的当前空间状态，避免把上一账号的数据留在共享设备缓存中；用户草稿继续按 `userId` 隔离。

### 8.5 表单与草稿

**版本编辑器**

- 使用 `useForm<VersionFormValues>` + `useFieldArray` 管理 ingredients/steps/equipment_params。
- Zod schema 与后端 `VersionCreate`/`VersionUpdate` 字段约束一致：`change_summary` 必填 1—300 字；`source_url` 可空但必须是 http/https；数组长度上限与后端一致。
- 食材/步骤支持上移、下移、删除、添加；移动端使用大按钮而不是只支持拖拽。
- 草稿 key：`banshao:draft:version:{dishId}:{baseVersionId ?? 'new'}:{userId}`；值包含表单值、更新时间、版本号；默认 7 天过期。保存成功或用户确认放弃后清除；退出登录时清理当前用户的草稿。
- 离开有未保存修改的页面时使用 `useBlocker` 或路由 blocker 弹出确认；保存中禁止重复提交。
- 新建版本时，基底版本字段只读提示与可编辑字段并存；提交只发送完整新版本内容，不发送“diff patch”，由 `based_on_version_id` 保留关系。

**图片上传**

- 选择文件后立即校验：数量 ≤ 6、MIME 属于 JPEG/PNG/WebP、大小 ≤ 10MB；不合法直接内联提示。
- 使用 `URL.createObjectURL` 做本地预览，组件卸载/移除时 `revokeObjectURL`。
- 单文件调用 `POST /spaces/{spaceId}/media`；并发最多 2 个；显示每个文件的进度/成功/失败态；失败可重试或移除。
- 只有上传成功的 `media_id` 才能被提交；有图片正在上传时主按钮禁用并显示「图片上传中」。
- 表单取消/离开导致已上传但未关联的媒体，由后端 24 小时孤儿清理任务处理。

### 8.6 错误、离线与 Toast

- `ApiError` 统一承接 `problem+json`：`code`、`message`、`details`、`request_id`。
- 表单字段错误映射到对应输入框；非字段错误用 Toast 或页面级错误说明。
- `409 REVISION_CONFLICT`：弹窗显示「TA 刚刚更新了这份内容」，提供「刷新查看」与「取消」；不自动覆盖。
- 离线：监听 `online/offline` 事件显示顶部细条；不提交写操作；草稿仍保存在本机；恢复在线后不自动重放写操作，避免重复请求。
- Toast 最多同时 1—2 条，自动消失 3 秒；错误 Toast 可手动关闭。

### 8.7 Tailwind 设计实现

`src/styles/index.css` 中集中声明设计 token，组件只使用语义化类名。示意：

```css
@import "tailwindcss";

@theme {
  --color-bg: #FAF6EE;
  --color-surface: #FFFDF8;
  --color-surface-muted: #F3EBDD;
  --color-ink: #2A2118;
  --color-ink-muted: #7D6F60;
  --color-line: #E8DDCE;
  --color-control-border: #8F8172;
  --color-primary: #B44325;
  --color-primary-hover: #9D351D;
  --color-primary-soft: #FCE7DD;
  --color-accent: #E4AE4B;
  --color-herb: #587448;
  --color-berry: #AD5263;
  --color-danger: #BF4032;
  --radius-sm: 10px;
  --radius-md: 16px;
  --radius-lg: 24px;
  --font-sans: system-ui, -apple-system, "PingFang SC", "Microsoft YaHei", sans-serif;
}
```

约定：

- 组件中使用 `bg-bg`、`bg-surface`、`text-ink`、`text-ink-muted`、`border-line`、`bg-primary`、`text-primary` 等语义类。
- 状态徽章集中封装 `StatusBadge`，不要在页面里分别拼接 5 套颜色。
- 使用 `clsx` + `tailwind-merge` 封装 `cn()`；不引入运行时 CSS-in-JS。
- 禁止使用大面积渐变、玻璃拟态和重阴影；视觉重点放在菜品照片、版本号和双人评分。
- 中文长文本必须测试 320px 宽度；按钮和标签不允许出现不可控的横向溢出。

### 8.8 PWA、性能与无障碍

**PWA**

- `manifest.webmanifest`：`name=半勺`，`short_name=半勺`，`display=standalone`，`theme_color=#FAF6EE`，`background_color=#FAF6EE`，192/512 图标及 maskable 图标。
- Service Worker 预缓存应用壳与静态资源；导航请求采用网络优先、失败回退缓存的 app shell；不缓存 API JSON、不缓存带隐私数据的 HTML。
- 媒体始终经鉴权接口读取并使用 `private, no-store`；浏览器仅可做当前页面内内存复用，Service Worker 不把媒体写入 CacheStorage。
- P1 再接入 Web Push；MVP 不请求通知权限。

**性能预算**

- 首屏 JS（gzip）目标 ≤ 300KB；路由级懒加载；不引入完整日期/图表/动画库。
- 移动端 4G 模拟下 LCP ≤ 2.5s，CLS ≤ 0.1；菜品图片使用缩略图并设置宽高占位。
- 列表分页每页 20；长列表不做无限滚动，优先「加载更多」按钮，避免误触。
- 图片 `loading="lazy"`（首屏主图除外）、`decoding="async"`。

**无障碍**

- 目标 WCAG 2.1 AA；正文对比度 ≥ 4.5:1，大文字 ≥ 3:1。
- 所有输入有可见 label；错误信息用 `aria-describedby` 关联；Toast 使用 `role="status"`。
- Sheet/Dialog 使用焦点陷阱、Esc 关闭、关闭后焦点归还触发按钮。
- 图标按钮必须有 `aria-label`；不仅靠颜色表达状态，同时配文字或图形。
- 支持键盘完成核心流程；`prefers-reduced-motion` 下关闭非必要动效。

**浏览器支持**

- iOS Safari 16+（含添加到主屏幕）
- Android Chrome 最近两个大版本
- 桌面 Chrome / Edge / Safari / Firefox 最近两个大版本

---

## 9. 后端架构

### 9.1 技术选型

| 类别 | 选型 | 说明 |
| --- | --- | --- |
| 语言 | Python 3.12+ | 类型标注完整，使用 `from __future__ import annotations` 可选 |
| Web | FastAPI | 自动 OpenAPI、Pydantic 校验、依赖注入 |
| ASGI | Uvicorn，单 worker | SQLite 写入串行化；不要用多 worker 共享同一 SQLite 文件 |
| 校验 | Pydantic v2 | 请求/响应 schema 与 SQLAlchemy model 分离 |
| ORM | SQLAlchemy 2.x（同步） | 使用 `Session`、`select()`、`Mapped[]`；数据库路由使用同步 `def` 端点由 FastAPI 放入线程池 |
| 迁移 | Alembic | 所有 schema 变化必须生成 migration |
| 数据库 | SQLite 3.40+ | WAL、foreign_keys、busy_timeout；JSON1 可用但业务层不依赖复杂 JSON SQL |
| 密码 | argon2-cffi（Argon2id） | 参数写入配置，便于未来升级 |
| 图片 | Pillow | 解码、EXIF 转正、缩放、WebP 编码；设置像素上限 |
| 上传 | python-multipart | 与 Nginx `client_max_body_size` 配合 |
| 测试 | pytest + httpx/TestClient | 使用临时 SQLite 文件；每个测试独立事务/清理 |
| 质量 | Ruff + mypy | 提交前格式化/lint；核心 service 与 schema 尽量全类型 |
| 配置 | pydantic-settings | 从环境变量加载；敏感配置不进仓库 |

同步 SQLAlchemy 的原因：MVP 数据量小、SQLite 写入需要谨慎串行化；同步事务语义更直接，避免异步 SQLite/线程池的复杂度。FastAPI 的同步 `def` 端点会在线程池执行，不阻塞事件循环。

### 9.2 目录结构

```text
backend/
  app/
    main.py
    core/
      config.py
      security.py
      errors.py
      rate_limit.py
    db/
      session.py
      base.py
    models/
      user.py
      space.py
      dish.py
      media.py
      cook.py
    schemas/
      auth.py
      space.py
      dish.py
      version.py
      tasting.py
      media.py
      tonight.py
      common.py
    api/
      deps.py
      v1/
        router.py
        auth.py
        spaces.py
        dishes.py
        versions.py
        media.py
        tonight.py
    services/
      auth_service.py
      space_service.py
      dish_service.py
      version_service.py
      tasting_service.py
      media_service.py
      tonight_service.py
      overview_service.py
    jobs/
      cleanup_media.py
      cleanup_sessions.py
    storage/
      base.py
      local.py
  alembic/
  tests/
    conftest.py
    test_auth.py
    test_spaces.py
    test_dishes.py
    test_versions.py
    test_tastings.py
    test_media.py
    test_tonight.py
```

### 9.3 分层职责

- **Router**：HTTP 方法/路径、参数解析、认证依赖、调用 service、返回响应模型；不写跨表事务和业务判断。
- **Service**：权限检查之后的业务规则、事务边界、版本号、状态迁移、排序/筛选/推荐、错误抛出。
- **SQLAlchemy Session/Repository**：查询与持久化；模型不直接返回给 FastAPI，统一通过 Pydantic schema 序列化。
- **Schemas**：请求/响应校验与字段限制；Pydantic v2 `ConfigDict(from_attributes=True)` 用于 ORM 读取。
- **Core**：配置、密码/会话、统一异常、限流、依赖。
- **Jobs**：通过独立 CLI 调用，不在 Web 进程里起后台线程；由 cron 或容器定时任务执行。

### 9.4 数据库连接与 SQLite 设置

每个连接建立后执行：

```sql
PRAGMA journal_mode = WAL;
PRAGMA foreign_keys = ON;
PRAGMA busy_timeout = 5000;
PRAGMA synchronous = NORMAL;
```

- 数据库路径默认 `/data/banshao.db`，上传目录 `/data/uploads`，两者都在持久化 volume。
- 使用单 Uvicorn worker；如需水平扩展，必须先将 SQLite 替换为 PostgreSQL，不属于 MVP。
- 事务：普通写入使用 `Session` 事务；创建空间首成员、加入空间、创建版本号、设置当前版本等临界操作使用 `BEGIN IMMEDIATE`（SQLAlchemy 连接事件或显式 `text("BEGIN IMMEDIATE")` 管理，封装在 service 中）。
- 不在事务中进行图片解码/网络 IO；图片处理在事务外完成，数据库只保存结果。
- 每个请求的 Session 由依赖创建并在结束后关闭；异常时自动 rollback。

### 9.5 认证与安全

**密码**

- 注册时校验密码 8—128 字符，不强制复杂字符组合，但拒绝常见弱密码（可选 top 10k 列表）。
- Argon2id 参数使用 `argon2-cffi` 默认推荐值或更高；哈希字符串直接存 `password_hash`。
- 登录失败统一 `INVALID_CREDENTIALS`，避免账号枚举；登录响应时间尽量一致。

**会话**

- 登录/注册生成 `secrets.token_urlsafe(32)` 明文 token，仅通过 `Set-Cookie` 发送；数据库保存 `SHA-256(token)`。
- 默认有效期 30 天；`last_used_at` 最多每 5 分钟更新一次，避免频繁写 SQLite。
- 退出删除当前 session；修改密码删除该用户其他 session；会话过期由请求依赖统一清理并返回 401。
- Cookie：`HttpOnly`、生产 `Secure`、`SameSite=Lax`、`Path=/`、`Max-Age` 与 `SESSION_TTL_DAYS` 一致；生产只通过 HTTPS。

**授权**

依赖链建议：

```text
get_current_user(request, session) -> User
get_space_member(space_id, user, session) -> SpaceMember
require_space_owner(space_id, user, session) -> SpaceMember
get_dish_for_member(dish_id, user, session) -> (Dish, SpaceMember)
```

所有嵌套资源（version、tasting、media、cook log）都通过 join 回所属 space 校验 membership；非成员统一 404，不返回 403 泄露资源存在。

**其他安全项**

- 生产关闭 CORS（同源）；开发环境只允许 `http://localhost:5173` 等显式 origin。
- 修改类请求校验 `Origin`/`Referer` 与 `APP_BASE_URL` 一致；反向代理只信任自身设置的 `X-Forwarded-*`。
- 登录/注册/邀请接受按 IP + 邮箱/令牌做内存令牌桶限流（单进程）；或使用 slowapi；超限 429。
- 上传只接受栅格图，拒绝 SVG/HTML；文件扩展名不可信，完全由 Pillow 解码和重新编码；生成随机文件名；限制 `MAX_IMAGE_PIXELS`。
- 媒体访问也必须鉴权；不能把上传目录直接暴露为 Nginx 公共静态目录。
- 日志不记录密码、Cookie、邀请明文、完整邮箱；仅记录 user_id、space_id、request_id、状态码和耗时。
- 生产设置安全响应头：HSTS、CSP、`X-Content-Type-Options: nosniff`、`X-Frame-Options: DENY`、`Referrer-Policy: strict-origin-when-cross-origin`、`Permissions-Policy` 最小化。
- 依赖定期更新；`.env`、数据库、上传目录、备份不进 Git。

### 9.6 媒体处理流水线

1. 接收 `file`，先检查 Content-Length/字节数 ≤ 10MB。
2. 读取到临时文件（不要整体无上限读入内存）。
3. Pillow 打开，验证格式属于 JPEG/PNG/WebP，设置 `Image.MAX_IMAGE_PIXELS`，超限拒绝。
4. `ImageOps.exif_transpose` 处理方向；转换为 RGB（透明 PNG 可合成奶油底色或保留 RGBA 后转 WebP，MVP 统一白底/奶油底）。
5. 原图最长边缩到 2000px，保存为 WebP（质量约 82）；生成最长边 640px 的缩略图（质量约 75）。
6. 写入临时文件 → 原子 rename 到最终存储路径；如之后数据库写入失败，清理已写文件；孤儿清理兜底。
7. 插入 `media` 记录（space_id、uploader_id、storage_key、thumbnail_key、width、height、byte_size）。
8. 返回 `MediaAsset`。

文件存储通过 `StorageBackend` 接口抽象：`save`、`open`、`delete_space`；MVP 实现 `LocalStorage`，未来可替换 S3 兼容存储而不改 service。

### 9.7 任务与后台清理

以 CLI 方式提供，由宿主机 cron 或 Compose 的定时容器每天执行：

```text
python -m app.jobs.cleanup_media
python -m app.jobs.cleanup_sessions
```

- `cleanup_media` 分两步执行。第一步在 `BEGIN IMMEDIATE` 事务内重新查询创建超过 24 小时、且未被 `version_media` 或 `dishes.cover_media_id` 引用的 media，记录 `storage_key`/`thumbnail_key` 后删除数据库记录并提交；SQLite 写锁保证并发关联操作只能发生在检查之前或提交之后。第二步在提交后删除对应文件，文件删除失败只记录告警，不影响数据库结果。
- 每日清理还会扫描上传目录：对不存在于 `media.storage_key`/`thumbnail_key`、且文件修改时间超过 24 小时的文件执行对账删除，用于补偿提交后文件删除失败或进程中断。若数据库删除失败则绝不先删文件。
- `cleanup_sessions`：删除过期 session。
- MVP 不使用 APScheduler 在 Web 进程内跑定时任务，避免多进程/重启造成重复执行和调试困难。

### 9.8 日志、健康检查与可观测性

- 生产日志使用 JSON 行格式：`timestamp`, `level`, `request_id`, `method`, `path`, `status`, `duration_ms`, `user_id`（可空）。
- 每个请求生成/透传 `X-Request-ID`，错误响应和日志都带 `request_id`。
- 反向代理与静态服务器访问日志必须对 `/invite/{token}` 路径脱敏或关闭该路径记录；应用日志同样不得写入邀请明文。保留 `Referrer-Policy: strict-origin-when-cross-origin`，避免令牌通过跨站 Referer 泄露。
- `GET /api/v1/health` 检查应用启动、数据库 `SELECT 1` 和上传目录可写；健康返回 200 `{ "status": "ok" }`，失败返回 503 `{ "status": "unavailable" }`。具体失败项只写服务日志，不在公网响应中返回数据库/存储状态或版本号。
- 监控项：接口 5xx 比例、p95 延迟、SQLite 文件与 WAL 大小、上传目录磁盘占用、备份成功时间。
- 错误上报（Sentry 等）为可选；若启用需关闭请求体和 Cookie 采集。

---

## 10. 非功能需求

### 10.1 性能目标

| 项目 | 目标 |
| --- | --- |
| 常规 API（列表/详情/评分） | 单空间 ≤ 1000 道菜、≤ 100 个版本时，p95 ≤ 300ms（不含上传） |
| 图片上传处理 | 单张 10MB 内 JPEG 在目标 ECS 上 p95 ≤ 2s |
| 首屏 LCP | 移动端 4G 模拟 p75 ≤ 2.5s |
| 交互响应 | 按钮点击 100ms 内有 loading/状态反馈 |
| 列表渲染 | 不一次性渲染超过 50 张重卡片；图片懒加载 |

若后续数据规模超过上述量级，优先优化列表查询（FTS5/规范化），不提前为 MVP 引入复杂基础设施。

### 10.2 可用性与备份

- MVP 单 ECS、单实例部署，不承诺高可用；通过备份和可恢复性降低风险。
- **备份范围**：SQLite 数据库 + 上传目录 + `.env` 中的非密钥配置（密钥单独安全保管）。
- **频率**：每日一次自动备份，保留最近 30 天；重要变更（升级/迁移）前额外手动备份。
- **SQLite 备份方式**：使用 SQLite Online Backup API 或 `VACUUM INTO`/`.backup` 生成一致性快照，不在写入时直接复制数据库文件；WAL 文件不作为独立备份对象。
- **目标**：RPO ≤ 24 小时，RTO ≤ 1 小时；每月至少做一次恢复演练并记录结果。
- **异地备份**：至少复制到 ECS 之外的对象存储/另一台机器；备份文件加密或存放在受控私有存储。
- **空间删除**：数据库级联删除成功后清理对应上传目录；备份中的历史数据按备份保留期自然过期。

### 10.3 安全与隐私

- 全站 HTTPS（Caddy/Nginx + 证书）；HTTP 301 到 HTTPS。
- 私密默认：未登录用户无法访问任何空间、菜品、媒体；媒体接口也必须鉴权。
- 数据最小化：不采集位置、通讯录、设备标识、广告 ID；不做第三方统计脚本；如需 PWA 分析只用自托管且匿名聚合。
- 所有用户输入在展示时按 React 默认转义；不使用 `dangerouslySetInnerHTML` 渲染用户内容。
- 导出/删除：P0 仅提供空间删除（owner）；P1 补充完整 JSON/ZIP 导出与账号注销流程。
- 密钥与凭证：数据库、备份凭证、P1 的 VAPID 私钥及外部服务令牌只存服务器或密钥管理；不写入文档/仓库。当前 P0 使用随机会话令牌与哈希，不需要额外的应用签名 `SECRET_KEY`；若后续引入签名/加密能力，再新增独立密钥并支持轮换。
- 上线前检查依赖漏洞与默认密码；ECS 安全组只开放 80/443（SSH 仅限管理 IP 或密钥登录）。

### 10.4 隐私与内容边界

- 空间内容属于创建者与成员；产品不将用户菜单用于训练、公开推荐或广告。
- 翻车记录是私密内容，不做公开嘲讽或社区展示。
- 删除空间需要显式确认；P1 可增加 7 天冷静期或导出后再删除，MVP 采用即时删除 + 确认弹窗。

### 10.5 可用性与无障碍

- 目标 WCAG 2.1 AA。
- 移动端单手可完成：记一笔、查看菜单、今晚吃什么、试吃评分、我做好了。
- 核心流程在 320px 宽度不横向滚动；横屏和小平板布局不崩。
- 颜色不是唯一信息通道；状态、评分、错误均配文字。
- 支持键盘操作和 `prefers-reduced-motion`。

### 10.6 兼容性

- 移动端：iOS Safari 16+ / Android Chrome 最近两个大版本。
- 桌面端：Chrome / Edge / Firefox / Safari 最近两个大版本。
- PWA 安装：Android/桌面 Chrome、iOS Safari「添加到主屏幕」。
- 不承诺 IE 或老旧 WebView。

### 10.7 配额与边界

| 项目 | 上限 |
| --- | --- |
| 空间成员 | 2 人 |
| 每个用户可加入空间 | MVP 上限 10 个，可在首页空间名或「我们」中切换 |
| 每空间菜品 | 2000 道（软上限，超出提示） |
| 每菜品版本 | 200 个 |
| 每版本照片 | 6 张 |
| 单张图片 | 10MB；原图最长边 2000px；缩略图 640px |
| 菜品标签 | 10 个，每个 1—20 字 |
| 食材条目 | 40 条 |
| 步骤条目 | 50 条 |
| 菜名 / 空间名 / 昵称 | 60 / 30 / 24 字 |
| 版本改动摘要 | 1—300 字 |
| 结果备注 / 下次改动 | 1000 / 500 字 |

---

## 11. 测试与验收

### 11.1 测试策略

采用「服务层测试为主、少量关键 E2E」的策略，避免为了覆盖率写大量脆弱 UI 快照。

| 层级 | 工具 | 重点 |
| --- | --- | --- |
| 后端服务/接口测试 | pytest + FastAPI TestClient + 临时 SQLite | 权限、事务、状态迁移、邀请、版本号、试吃、今晚筛选、上传校验 |
| 前端组件测试 | Vitest + React Testing Library + MSW | 表单校验、版本时间线、双人评分、错误/空状态、草稿恢复 |
| E2E | Playwright（Chromium + Mobile Safari/WebKit 关键用例） | 双人完整闭环、媒体上传、PATCH 冲突、今晚决策 |
| 手工探索 | 真机 iOS/Android + 桌面浏览器 | 相机/相册、PWA 安装、弱网、中文长文本、手势与键盘 |
| 可访问性 | axe-core（Playwright/组件测试）+ 手工键盘走查 | 表单 label、焦点、对比度、弹窗关闭 |

后端测试必须使用真实 SQLite 文件（放 `tmp_path`），并在每个测试前执行 Alembic migration 或等价 metadata 创建，确保 CHECK/UNIQUE/FK 行为与生产一致；不要只用 mock session 测试业务规则。

### 11.2 后端重点用例

**认证与会话**

- 注册成功返回带 `HttpOnly`、生产 `Secure`、`SameSite=Lax` 且 `Max-Age` 与 TTL 一致的 Cookie，数据库只存 session 哈希；重复邮箱 409 `EMAIL_TAKEN`。
- 登录错误统一 401，不区分邮箱/密码；连续失败触发 429（可在测试中调低阈值）。
- 退出后旧 Cookie 失效；过期 session 返回 401；修改密码后其他 session 失效、当前 session 保留。
- 访问其他用户空间/菜品/媒体返回 404。

**空间与邀请**

- 创建空间后创建者为 owner，成员数 1。
- owner 生成邀请：明文 token 只返回一次，数据库只存哈希；再次生成会删除旧未使用邀请，旧 token 返回 `INVITE_INVALID`，已使用邀请保留。
- 第二人接受邀请成功；第三人（或同一空间第 3 个账号）返回 `SPACE_FULL`。
- 同一用户第 11 次创建/加入空间返回 `SPACE_LIMIT_REACHED`；已是成员的幂等接受不占新名额。
- 已使用/过期/不存在 token 分别返回 `INVITE_USED` / `INVITE_EXPIRED` / `INVITE_INVALID`。
- 同一用户重复接受同一空间邀请幂等成功。
- member 生成邀请/删除空间返回 403；owner 直接离开返回 `OWNER_CANNOT_LEAVE`。
- member 离开时删除其在该空间的 tasting，但保留其创建的菜品、版本和 cook log；owner 可生成新邀请让第三人加入，且任一版本最多只有 2 条有效 tasting。
- 删除空间需要正确 confirm_name；数据库级联删除，上传目录被清理。

**菜品与版本**

- 带 `first_version` 创建菜品：dish、v1、version_media、tasting 在同一事务；`current_version_id=v1`；首图自动成为封面。
- 不带 `first_version` 且 `status != remake` → 422；`status=remake` 可保存占位菜。
- 新版本号在同一菜品内严格递增；并发创建两个版本时不会产生重复 `(dish_id, version_no)`。
- `based_on_version_id` 不属于同一菜品 → 422 `INVALID_VERSION_BASE`。
- `set_as_current=true` 更新 current 并递增 dish revision；`set_as_current=false` 保留旧 current 且不递增 dish revision；把失败版本设为当前后，该菜不再出现在今晚候选。
- 通过 current-version 接口切换版本；不能把其他菜品或已归档菜品的版本设为本菜 current；切到 `failed/untested` 时 `signature` 自动降为 `experiment`，revision 只递增一次。
- 创建时 `signature` + `untested/failed` 返回 `CURRENT_VERSION_NOT_STABLE`；通过 DishUpdate 设置 `signature` 时若 current 存在但不是 `success/partial`，也返回同一错误码。
- 创建、编辑或切换后使 `signature` 的 current 成为 `failed/untested`，status 与 revision 必须在同一事务内一致更新；`set_as_current=false` 不触发降级。
- 归档后列表与今晚不返回；对归档菜品创建/编辑/切换版本返回 `ARCHIVED_DISH`；恢复必须显式传合法目标状态，且 target 校验失败时保持归档状态与 revision 不变。
- 将无版本菜品设为 `experiment`/`signature` 返回 `VERSION_REQUIRED`。
- DishUpdate、VersionUpdate、current-version 使用过期 revision → 409，数据库内容与 revision 不被覆盖；评分和 cook log 不递增 dish revision。

**试吃、烹饪与今晚**

- 同一用户同一版本重复 PUT 是 upsert；两个用户各自保存；成员 A 不能删除/修改 B 的试吃。
- 评分范围 1—5；备注长度校验；删除自己的试吃后返回 204。
- 成员离开空间后其原 tasting 被删除，新成员加入后可正常评分，原成员 Cookie 无法再读取该空间。
- cook log 可回填过去时间；未来时间超过 5 分钟被拒绝；推导出正确 dish_id/space_id。
- 今晚默认排除 `remake`、`archived`、current=failed；`include_experiment=false` 排除实验菜。
- 设备/耗时筛选准确；`exclude` 优先排除，数量不足时可补足；无候选返回空数组。
- 加权抽样在固定随机种子下可重复；权重不会为负；从未做过/很久没做的菜权重更高。

**媒体与清理**

- 超过 10MB → 413；非 JPEG/PNG/WebP → 415；损坏图片/伪造扩展名 → 422 `INVALID_IMAGE`。
- 上传后生成原图与缩略图，EXIF 方向正确；文件名与路径不可被原始文件名注入。
- 非空间成员访问 `/media/{id}` 返回 404；同空间成员可访问。
- 媒体响应使用 `Cache-Control: private, no-store`；成员被移出或空间删除后再次请求立即返回 404，不依赖清理浏览器长期缓存。
- 24 小时前无引用媒体被清理；被 version_media 或 dish.cover 引用的媒体不被清理；并发关联与清理不会删掉已引用媒体。
- 数据库清理提交后模拟文件删除失败：记录仍被删除、任务记录告警，下一次目录对账会删除残留文件；数据库删除失败时文件保持不变。
- `/api/v1/health` 成功/失败响应只包含 `status`，不暴露数据库、存储细节或版本号。

### 11.3 前端重点用例

- 记一笔：必填校验、来源切换、结果切换、评分可跳过、图片上传中禁用提交、上传失败可重试、成功跳转。
- 草稿：输入后刷新可恢复；成功保存后草稿清除；取消并确认放弃后清除。
- 版本编辑器：从 v2 预填；只改「这次改了什么」即可保存；选择失败时显示「保留原版本为当前」开关；离开未保存提示。
- 菜品详情：无版本显示待复刻空态；时间线切换 `?version=`；当前版本徽章；双人评分分别显示；未评分显示「等 TA 试吃」。
- 评分乐观更新：提交时立即变化，失败回滚并显示 Toast。
- 今晚：筛选、候选充足时换一批不重复展示、候选不足时允许补足、无候选空状态、就它了跳转后显示 intent 提示。
- 空间切换：选择其他已加入空间后刷新仍保持；本地残留的无效 `activeSpaceId` 自动回退到最近加入的空间，不串用旧空间缓存。
- 错误与跳转：401 跳转并保留经校验的本站 returnTo，外部 URL/协议相对路径回退 `/`；409 弹出冲突弹窗；403/404 使用统一错误页。
- 可访问性：表单 label 与错误关联；Sheet Esc 关闭并归还焦点；移动端 320px 不横向溢出。

### 11.4 E2E 必跑场景

1. **双人闭环**：注册 A → 创建空间 → 生成邀请 → 注册 B → 接受邀请 → A 记一道带图菜 → B 看到同一道菜 → B 评分 → A 也评分 → 两个分数分别显示。
2. **版本演化**：A 基于 v1 创建 v2，只改糖量 → 时间线出现 v2 且为当前 → v1 仍可查看 → A 将 v1 设为当前 → v2 仍保留。
3. **翻车不推荐**：创建 v2 结果 failed，保留 v1 为当前 → 翻车博物馆出现 v2 → 今晚候选不出现当前为 failed 的菜。
4. **今晚决策**：设置微波炉 + ≤30 分钟 → 返回候选 → 候选充足时换一批不重复 → 就它了 → 我做好了 → 首页最近做过出现记录。
5. **上传与冲突**：上传图片保存；模拟另一端先 PATCH，当前页面用旧 revision 保存 → 出现冲突弹窗且不覆盖。

### 11.5 MVP 验收标准

满足以下条件才视为 MVP 可交付：

- [ ] 两个账号可以通过邀请加入同一空间，第三人无法加入；非成员无法访问任何空间数据或媒体。
- [ ] 新用户能在不展开高级字段的情况下，用不超过 4 个输入步骤保存一道带 v1 的菜；所有高级字段可稍后补。
- [ ] 菜品支持 v1…vN 版本时间线；新版本不覆盖旧版本；可切换当前版本；失败版本不会让旧的好版本丢失。
- [ ] 两位成员可以分别对同一版本评分且互不覆盖；页面同时显示双方评分。
- [ ] 「今晚吃什么」可按设备/耗时筛选，排除归档与失败当前版本，支持换一批并跳转到菜品。
- [ ] 图片上传、压缩、缩略图、鉴权访问和 24 小时孤儿清理均可用。
- [ ] 归档/恢复、PATCH 冲突 409、邀请过期/已用/已满等错误路径有明确 UI 和 API 行为。
- [ ] 生产环境通过 HTTPS 访问，Cookie 安全属性正确，关键安全响应头存在。
- [ ] 自动备份可执行且至少完成一次从备份恢复的演练，RPO/RTO 达标。
- [ ] 核心 E2E 通过，后端服务测试覆盖所有业务规则；CI 中 lint/typecheck/test 通过。
- [ ] 移动端 320px—430px 与桌面端 1280px 核心页面无布局破坏；可安装 PWA。

### 11.6 Definition of Done

每个功能合并前应满足：

1. 有明确的 API/schema 变更与 Alembic migration（若有）。
2. 后端 service 测试覆盖正常路径、权限失败和关键边界；前端有组件或 E2E 覆盖关键交互。
3. Ruff / mypy / TypeScript / ESLint / 格式化通过。
4. 新错误码、文案、空状态、loading、disabled 状态齐全。
5. 更新 OpenAPI 生成类型与必要的设计文档；不提交密钥、数据库或上传文件。

---

## 12. 部署与运维

### 12.1 仓库结构

```text
Banshao/
  frontend/
  backend/
  deploy/
    compose.yaml
    Caddyfile
    api.Dockerfile
    web.Dockerfile
    backup.py
    restore.md
  docs/
    design/
      banshao-design.md
  .env.example
  README.md
```

### 12.2 部署拓扑

```mermaid
flowchart LR
    U[浏览器 / PWA] -->|HTTPS 443| C[Caddy\n静态文件 + 反向代理]
    C -->|/api/*| A[FastAPI / Uvicorn\n单 worker]
    A --> D[(SQLite\n/data/banshao.db)]
    A --> F[(媒体文件\n/data/uploads)]
    B[每日备份任务] -->|SQLite backup + 打包上传目录| O[异地私有存储]
    B --> D
    B --> F
```

MVP 推荐 **Caddy** 作为反向代理和静态文件服务器：自动申请/续期 HTTPS 证书、配置简单。团队若更熟悉 Nginx，可替换为 Nginx + certbot，但必须保持：上传体积限制、媒体不直接公开、安全响应头、SPA history fallback。

### 12.3 Docker Compose 服务

| 服务 | 镜像/构建 | 职责 | 持久化 |
| --- | --- | --- | --- |
| `web` | 多阶段构建前端为静态文件，运行在 Caddy 镜像 | TLS、静态资源、`/api/*` 反向代理 | 不挂载业务数据卷 |
| `api` | Python slim + FastAPI/Uvicorn | API、鉴权、图片处理、SQLite 写入 | `banshao_data:/data`、`banshao_lock:/locks` |
| `backup`（部署方式可选） | 小型 Python 镜像或宿主机 cron | SQLite 一致性备份、上传目录打包、清理旧备份；可由宿主机 cron 替代，但备份能力是 MVP 必需项 | `banshao_data` 只读、`banshao_lock:/locks`、备份目录/远端 |

关键配置：

- `api` 只暴露给内部 Docker 网络，不直接映射到公网；`web` 暴露 80/443。
- `api` healthcheck 调用 `GET http://127.0.0.1:8000/api/v1/health`；`web` `depends_on` api healthy。
- Caddy 将未知路径 fallback 到 `/index.html`，但 `/api/*` 永远代理到 FastAPI，不 fallback。
- 反向代理上传上限设为 12MB（略高于应用 10MB 限制），并将超限错误映射为 413。
- 设置 `X-Forwarded-For/Proto` 由代理覆盖，不让客户端伪造；FastAPI 只信任代理来源。
- `banshao_lock` 只保存 `/locks/backup.lock`：普通写/删除持共享锁，备份持独占锁，避免备份与文件删除交错；该卷不保存业务数据。
- 生产日志输出到 stdout，由 Docker logging driver 或宿主机 logrotate 管理。

### 12.4 环境变量

`.env.example` 至少包含：

```dotenv
APP_ENV=production
APP_BASE_URL=https://banshao.example.com

DATABASE_URL=sqlite:////data/banshao.db
UPLOAD_DIR=/data/uploads
BACKUP_DIR=/backups

SESSION_TTL_DAYS=30
SESSION_COOKIE_NAME=banshao_session
COOKIE_SECURE=true
MAX_UPLOAD_MB=10
MAX_IMAGE_PIXELS=40000000

# 仅开发环境使用；生产同源部署留空
ALLOWED_ORIGINS=

# 可选：错误上报 / P1 Web Push
SENTRY_DSN=
VAPID_PUBLIC_KEY=
VAPID_PRIVATE_KEY=
VAPID_SUBJECT=mailto:you@example.com
```

注意：

- `APP_BASE_URL` 必须与实际访问域名一致，用于邀请链接、Origin 校验和安全 Cookie。
- 生产 `.env` 文件权限最小化；不要提交到 Git。
- 本设计不依赖签名 JWT，因此没有必须的 JWT secret；如果后续引入加密/签名配置，新增独立随机密钥并支持轮换。

### 12.5 首次部署步骤

1. 准备 ECS：安装 Docker/Compose；安全组只放行 80/443（SSH 仅管理 IP 或密钥登录）；域名 A 记录指向 ECS。
2. 克隆仓库，复制 `.env.example` 为 `.env` 并填写 `APP_BASE_URL` 等。
3. 构建镜像：前端生产构建 + 后端镜像。
4. 执行数据库迁移：`docker compose run --rm api alembic upgrade head`。
5. 启动 `api` 与 `web`；等待 healthcheck 通过。
6. 访问域名完成注册/创建空间冒烟测试；确认 HTTPS、Cookie `Secure/HttpOnly`、上传与媒体访问正常。
7. 配置每日备份并手动触发一次；在另一目录做一次恢复演练。
8. 配置外部 uptime 监控访问 `/api/v1/health`（只检查状态码/JSON，不暴露内部细节）。

### 12.6 升级与迁移流程

```text
1. 备份（数据库 + 上传目录）并确认备份文件可读
2. 拉取新镜像 / 构建
3. 执行 alembic upgrade head
4. 重启 api 与 web
5. 等待 healthcheck + 冒烟测试
6. 观察日志、5xx、磁盘与备份任务
```

迁移要求：

- 优先写向前兼容的迁移（先加列/表，再切换应用逻辑，最后清理），避免必须回滚数据库。
- 涉及数据转换的迁移必须先在备份副本上演练，并记录耗时。
- 回滚应用镜像前确认迁移是否向后兼容；若不兼容，使用升级前备份恢复，而不是假设 downgrade 一定可靠。

### 12.7 备份脚本设计

`deploy/backup.py` 或等价 shell/Python 脚本负责：

1. 备份、孤儿媒体清理与空间删除共用 `/locks/backup.lock`：API 普通写/删除和清理持共享锁，备份在低流量窗口取得独占锁后暂停新写入、清理和物理删除，只读请求仍可继续；锁一直持有到上传目录打包完成，避免数据库快照引用的文件在归档期间被删除。
2. 持锁期间使用 Python `sqlite3.Connection.backup()` 将 `/data/banshao.db` 备份到临时文件（不要在写入时直接 `cp`）。
3. 将 `/data/uploads` 打包为 tar.gz（MVP 全量即可），完成后释放备份锁。
4. 释放锁后检查备份数据库可打开并执行 `PRAGMA integrity_check`；失败则不得把该备份标记为可恢复。
5. 备份文件按 `banshao-YYYYMMDD-HHMMSS/` 归档，可选 `age`/GPG 加密。
6. 使用 rclone 或对象存储 CLI 上传到 ECS 之外的私有存储。
7. 清理本地超过 30 天的备份；保留最近 N 次。
8. 任一步失败返回非 0 并触发告警（邮件/webhook），不要让失败静默。

**恢复步骤**（写入 `deploy/restore.md` 并演练）：

1. 停止 `api`（保持 web 可返回维护页，或直接停整套服务）。
2. 解压数据库备份到 `/data/banshao.db`，检查权限与完整性。
3. 解压上传目录到 `/data/uploads`。
4. 启动 `api`，检查 `/api/v1/health`。
5. 冒烟：登录、查看菜品、访问媒体、创建一条测试评分（随后清理测试数据或使用维护窗口）。
6. 记录恢复耗时与问题。

### 12.8 监控与告警

- 外部拨测：`/api/v1/health` 每 1—5 分钟；连续失败告警。
- 主机：CPU、内存、磁盘使用率（80%/90% 两级）、Docker 容器重启次数。
- 应用：5xx 比例、p95 延迟、登录 429 突增、备份任务退出码。
- 重点告警：磁盘剩余空间不足以容纳下一张上传/下一次备份、备份失败、证书续期失败。

---

## 13. 实施里程碑

> 以下按可独立验收的里程碑拆分，不绑定具体日期；每个里程碑结束都应能演示一个完整能力。

### M0：工程底座

**范围**

- Monorepo 目录、前端 Vite/React/TS/Tailwind 初始化、后端 FastAPI/SQLAlchemy/Alembic 初始化。
- 设计 token、基础 UI 组件、AppLayout/AuthLayout、路由骨架。
- SQLite PRAGMA、配置、统一异常格式、健康检查、开发用 Compose。
- 用户注册/登录/退出/me、会话 Cookie、基础测试。

**退出标准**

- 能用邮箱注册登录；刷新保持会话；401 统一处理。
- CI 跑通前后端 lint/typecheck/unit；migration 可从空库创建全部 P0 表。

### M1：菜单与版本核心

**范围**

- 空间创建、邀请生成/接受、成员与权限校验、已加入空间的基础切换。
- 媒体上传/压缩/鉴权访问。
- 菜品快速记录、待复刻占位菜、菜品列表/详情/搜索/筛选。
- 版本创建/编辑/时间线/设为当前/归档恢复。
- 双人试吃、翻车博物馆、烹饪记录。

**退出标准**

- 两名测试用户可完成「记一道菜 → 两人评分 → 创建 v2 → 保留 v1 → 设置当前版本 → 翻车记录」。
- 权限、邀请、版本号、冲突 409、上传限制均有自动化测试。

### M2：首页、今晚与产品化

**范围**

- 首页 overview、今晚吃什么（筛选、加权、排除、换一批、就它了）。
- 草稿自动保存、图片上传重试、所有空/错/加载状态。
- 移动端适配、PWA manifest 与离线壳、可访问性走查。
- 生产 Docker 镜像、Caddy、备份脚本、恢复文档。

**退出标准**

- 核心 E2E 五条全部通过。
- 手机浏览器完成主流程无阻塞；可安装 PWA。
- 完成一次真实备份与恢复演练。

### M3：Beta 加固

**范围**

- 真机测试（iOS Safari/Android Chrome）、弱网与大图测试。
- 安全头、Origin 校验、限流、日志脱敏、依赖扫描。
- 性能基线（API p95、首屏 LCP）与问题修复。
- 产品文案、空状态插画、品牌细节收尾。

**退出标准**

- 第 11.5 节验收清单全部勾选。
- 可邀请真实用户体验，收集「30 秒记一笔」完成率和今晚使用情况。

### M4：P1 迭代候选

- Web Push 晚饭提醒（先做设置开关与退订）。
- 购物清单与烹饪模式。
- 版本 diff、可打印菜单海报/只读分享页。
- 数据导出 ZIP、账号注销。
- 邀请二维码与更完整的空间管理界面。

---

## 14. 风险与待确认事项

### 14.1 主要风险与应对

| 风险 | 影响 | 应对 |
| --- | --- | --- |
| 录入仍然太重，用户只记一次 | 内容稀疏、留存下降 | 快速模式只保留必填项；草稿自动保存；高级字段折叠；把「基于当前版本改良」预填到只填一行就能保存 |
| 产品被理解成普通菜谱 App | 差异化不明显、传播困难 | 所有首页与详情页突出「版本时间线、这次改了什么、双人独立评分、翻车博物馆」；菜单不是仓库而是决策入口 |
| 「待复刻」「翻车」概念混淆 | 数据语义和 UI 混乱 | 已明确：翻车是版本结果，不是菜品状态；待复刻是菜品状态，可没有版本；UI 使用固定解释文案 |
| SQLite 写入并发/锁竞争 | 两人同时操作时偶发 500 | 单 worker、WAL、busy_timeout、临界事务 `BEGIN IMMEDIATE`、乐观锁；所有写操作短事务；监控 database locked 日志 |
| 图片占满 ECS 磁盘 | 上传失败、备份失败 | 10MB/6 张限制、WebP 压缩、磁盘告警、孤儿清理、备份前检查空间；后续可接对象存储 |
| 备份不可用 | 数据丢失不可恢复 | 每日自动备份到 ECS 外；每月恢复演练；备份完整性检查；保留 30 天 |
| 邀请/媒体越权 | 私密菜单泄露 | 所有查询按 space membership 校验；媒体不公开静态目录；非成员返回 404；补权限测试 |
| 名称/域名/商标冲突 | 上线前被迫改名 | 「半勺」为暂定品牌名，正式注册域名/小程序/商标前做检索；设计 token 与代码不把品牌名硬编码到难以替换的位置 |
| 低代码/无代码替代 | 用户觉得备忘录/表格也行 | 用版本时间线、双人评分、今晚推荐和翻车博物馆提供表格难以替代的交互；先靠真实自用验证价值 |
| iOS PWA 推送/安装限制 | 提醒触达弱 | MVP 不依赖 Push；P1 做 Web Push 时提供安装引导与站内提示，并明确 iOS 需要添加到主屏幕 |

### 14.2 已确定决策

| 决策 | 结论 |
| --- | --- |
| 品牌名 | 半勺（Banshao），副标题「两个人的自创菜单」 |
| 技术栈 | React + TypeScript + Tailwind CSS + FastAPI + SQLite |
| 认证方式 | 服务端 session Cookie，不在 localStorage 存 token |
| 菜与版本关系 | 菜品是概念，版本是实验；不覆盖历史；current version 由菜品指向版本 |
| 翻车语义 | 版本级 `outcome=failed`；菜品状态只有 signature/experiment/remake/archived |
| 评分 | 每人每版本 1—5 分 + 是否愿意再做 + 备注；双人分开展示 |
| 媒体存储 | MVP 本地文件系统，接口抽象 `StorageBackend`，未来可替换 S3 |
| 高频入口 | 首页 + 「今晚吃什么」；记录与决策分离 |
| 明文邀请 token | 仅生成时返回一次，数据库只存哈希；重新生成使旧邀请失效 |
| 多空间 | 数据模型支持用户加入多个空间；MVP 提供基础切换并记住本机当前空间，完整管理放 P1 |
| 数据库部署 | 单 Uvicorn worker + SQLite WAL，不做多实例水平扩展 |

### 14.3 待确认事项

1. **商标/域名/小程序名可用性**：正式对外前检索「半勺」在相关类目的占用情况；如冲突，保留产品 concept 并另选品牌名。
2. **邮箱验证**：MVP 不做验证邮件，依赖注册限流；若开放公众注册，再引入 SMTP 验证与找回密码。
3. **评分展示**：默认不把双人平均分作为主展示；如果后续加入平均分，必须保留原始双人分，并先做用户测试。
4. **P1 功能优先级**：Web Push、购物清单、烹饪模式、版本 diff、海报分享中，按 Beta 反馈决定先做哪两个。
5. **视觉资源**：半勺 Logo、空状态插画和 PWA 图标需要单独设计；本文件只定义方向与 token。

### 14.4 开发启动清单

- [ ] 评审并确认本文档第 1—3 节与第 6—7 节。
- [ ] 确定域名、部署环境、`.env` 与备份目标。
- [ ] 按第 12.1 节创建 monorepo 目录和基础 CI。
- [ ] 按第 6.5 节建立首个 Alembic migration。
- [ ] 先实现 M0 的认证与布局，再按 M1 的「记一笔 → 详情 → 新版本 → 试吃」顺序开发。
- [ ] 在开始写「今晚吃什么」之前，确保菜品、版本、评分的数据契约稳定。

---

## 15. 附：MVP 最小闭环速查

```text
注册/登录
  → 创建空间/接受邀请
  → 记一笔（照片 + 菜名 + 这次改了什么 + 结果/评分）
  → 菜品详情（当前版本 + 版本时间线 + 双人试吃）
  → 基于当前版本改良新版本（不覆盖旧版本）
  → 今晚吃什么（筛选 + 换一批 + 就它了）
  → 我做好了（cook log）
  → 首页最近做过与今晚权重更新
```

这份闭环就是半勺 MVP 的全部核心；任何不直接服务这条闭环的功能，默认放进 P1/P2。
