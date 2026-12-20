# 菜品「归属颜色」实现方案

> 状态：方案已确认，待实现
>
> 日期：2026-12-20
>
> 范围：前端 + 后端 + 数据库迁移

## 1. 背景与目标

两个人共用一份菜单时，希望能一眼看出某道菜是谁加进来的。方案是：**每个人选一个自己的固定颜色**（例如她选粉色、他选蓝色），自己创建/上传的菜在菜单卡片上带着这个颜色。

已确认的产品决策：

| 决策点 | 结论 |
| --- | --- |
| 颜色归属 | **每人一个固定色**，在「账号设置」里选择；不是每道菜单独选 |
| 呈现方式 | **卡片底色 + 占位图着色**：卡片用极浅的同色系底色和描边，没有照片的菜占位图直接用该颜色的柔和底；有照片时照片照常显示 |
| 未设置颜色 | `color = null`，保持现在的默认暖色外观，不做强制 |
| 翻车博物馆 | 按该**版本**的创建者取色（表示这一版是谁做的） |
| 历史数据 | 颜色在读取时动态关联用户，所以用户改色后，自己上传过的所有菜会一起变色 |

## 2. 颜色调色板

与现有奶油纸张底色（`#FAF6EE`）搭配的 6 个柔和色。每个颜色包含 4 个色值：`soft`（占位图底色）、`wash`（卡片极浅底色）、`border`（卡片描边）、`deep`（勺子图标 / 色点装饰）。卡片正文继续用现有的 `text-ink`（`#2A2118`）和 `text-ink-muted`（`#7D6F60`），浅底色上对比度不受影响。

| key | 名称 | soft | wash | border | deep |
| --- | --- | --- | --- | --- | --- |
| `pink` | 樱花粉 | `#F7DDE2` | `#FDF3F4` | `#EEC9D0` | `#B05A70` |
| `blue` | 晴空蓝 | `#D9E8F4` | `#F1F7FB` | `#BCD4E6` | `#3F739A` |
| `green` | 抹茶绿 | `#DCE9D4` | `#F2F7EE` | `#C3D8B7` | `#4F7645` |
| `yellow` | 奶油黄 | `#F8E7BC` | `#FCF7E6` | `#EAD49B` | `#946B22` |
| `purple` | 香芋紫 | `#E5DCF0` | `#F6F2FA` | `#D0C1E3` | `#705794` |
| `orange` | 蜜桃橙 | `#FADBC9` | `#FDF4EE` | `#F0C4AC` | `#B05A33` |

## 3. 数据层

### 3.1 `users.color`

`backend/app/models/user.py` 的 `User` 增加一列：

```python
color: Mapped[str | None] = mapped_column(String(16))
```

- 可空；空表示未选择颜色。
- **不添加 SQLite CHECK 约束**：生产库给已有表加 CHECK 需要重建表，风险大；合法值由 Pydantic 枚举校验（`UserColor = Literal["pink","blue","green","yellow","purple","orange"]`）。

### 3.2 Alembic 迁移 `20261220_0002_user_color.py`

- 文件：`backend/alembic/versions/20261220_0002_user_color.py`
- `revision = "20261220_0002"`，`down_revision = "20261220_0001"`。
- **必须幂等**：首个迁移（`20261220_0001_initial.py`）是用 `Base.metadata.create_all` 跑的，对应的是实时 model。新库在 0001 阶段就会带上 `color` 列，所以 0002 需要先检查列是否存在：

```python
def upgrade() -> None:
    inspector = sa.inspect(op.get_bind())
    columns = {column["name"] for column in inspector.get_columns("users")}
    if "color" not in columns:
        op.add_column("users", sa.Column("color", sa.String(16), nullable=True))


def downgrade() -> None:
    inspector = sa.inspect(op.get_bind())
    columns = {column["name"] for column in inspector.get_columns("users")}
    if "color" in columns:
        op.drop_column("users", "color")
```

- 新库与已上线的生产库都能平滑升级；`backend/tests/test_migrations.py` 会覆盖 head 升级与 base 降级。
- 生产容器入口 `deploy/api-entrypoint.sh` 会自动执行 `alembic upgrade head`，无需手工操作。

## 4. 接口与序列化

### 4.1 `PATCH /api/v1/auth/me`

- `backend/app/schemas/auth.py`：
  - 新增 `UserColor = Literal["pink", "blue", "green", "yellow", "purple", "orange"]`。
  - `ProfileUpdateRequest` 改为可提交 `nickname` 和/或 `color`：
    - `nickname: Nickname | None = None`（提交时仍要求 1—24 字）；
    - `color: UserColor | None = None`，显式传 `null` 表示清空回默认；
    - 两者都未提交时返回 422（`model_validator`）。
- `backend/app/services/auth_service.py`：`update_profile` 接收整个 `payload`，用 `model_fields_set` 判断：
  - `"nickname" in fields` 且不为 `None` → 更新昵称；
  - `"color" in fields` → 设置或清空颜色；
  - 更新 `user.updated_at`。
- 兼容性：现有只传 `{"nickname": "..."}` 的调用行为不变。

### 4.2 返回结构增加 `color`

| 位置 | 文件 | 变更 |
| --- | --- | --- |
| `user_public` | `backend/app/services/serializers.py` | 增加 `"color": row.color`（`/auth/me`、登录、注册、`PATCH /auth/me` 都会带上） |
| `space_detail.members[]` | 同上 | 每个成员增加 `"color": user.color`（成员列表展示色点） |
| `dish_card` | 同上 | 增加 `"creator_color"`：按 `dish.created_by` 查用户当前颜色，未设置 / 用户不存在时为 `None`。菜列表、首页概览、菜品详情、创建与更新响应都复用该函数，一次改全生效 |
| `discovery_service.tonight` 的 `items[].dish` | `backend/app/services/discovery_service.py` | 增加 `"creator_color"`（按 `dish.created_by`） |
| `list_failed_versions` 的 items | `backend/app/services/dish_service.py` | 增加 `"creator_color"`（按该**版本**的 `created_by`） |

说明：颜色查询放在序列化阶段，是「读时取色」。用户改色后，其历史菜品立即呈现新颜色；成员离开空间后其用户记录仍在，颜色继续保留。

## 5. 前端

### 5.1 调色板模块 `frontend/src/lib/palette.ts`（新建）

```ts
import type { UserColor } from "./api/types";

export interface UserColorStyle {
  key: UserColor;
  label: string;
  soft: string;
  wash: string;
  border: string;
  deep: string;
}

export const USER_COLORS: UserColorStyle[] = [
  { key: "pink", label: "樱花粉", soft: "#F7DDE2", wash: "#FDF3F4", border: "#EEC9D0", deep: "#B05A70" },
  { key: "blue", label: "晴空蓝", soft: "#D9E8F4", wash: "#F1F7FB", border: "#BCD4E6", deep: "#3F739A" },
  { key: "green", label: "抹茶绿", soft: "#DCE9D4", wash: "#F2F7EE", border: "#C3D8B7", deep: "#4F7645" },
  { key: "yellow", label: "奶油黄", soft: "#F8E7BC", wash: "#FCF7E6", border: "#EAD49B", deep: "#946B22" },
  { key: "purple", label: "香芋紫", soft: "#E5DCF0", wash: "#F6F2FA", border: "#D0C1E3", deep: "#705794" },
  { key: "orange", label: "蜜桃橙", soft: "#FADBC9", wash: "#FDF4EE", border: "#F0C4AC", deep: "#B05A33" }
];

export function getUserColor(key: string | null | undefined): UserColorStyle | null {
  if (!key) return null;
  return USER_COLORS.find((item) => item.key === key) ?? null;
}
```

### 5.2 类型 `frontend/src/lib/api/types.ts`

- 新增 `export type UserColor = "pink" | "blue" | "green" | "yellow" | "purple" | "orange";`
- `MeResponse.user`（及使用到的用户类型）增加 `color: UserColor | null`。
- `DishCard` 增加 `creator_color: UserColor | null`（`DishDetail` 继承）。
- `TonightItem.dish` 增加 `creator_color: UserColor | null`。
- `FailedVersionItem` 增加 `creator_color: UserColor | null`。
- `SpaceDetail.members[]` 增加 `color: UserColor | null`。

### 5.3 卡片与占位图

| 文件 | 改动 |
| --- | --- |
| `frontend/src/components/dish.tsx` | `DishVisual` 增加 `color?: UserColor \| null`：无照片时占位底色用 `soft`（替换原来的 `warm[name.length % 4]`），勺子图标颜色用 `deep`；未设置颜色时退回现有默认暖色。`DishCard`、`CompactDishCard`：有颜色时卡片 `backgroundColor = wash`、`borderColor = border`（inline style 覆盖 `.card` 默认值），并把 `dish.creator_color` 传给 `DishVisual` |
| `frontend/src/pages/MenuPage.tsx` | 普通菜单卡片走 `DishCard` 自动生效；翻车博物馆自定义卡片按 `item.creator_color` 着色并传给 `DishVisual` |
| `frontend/src/pages/HomePage.tsx` | 「正在实验」的自定义卡片按 `dish.creator_color` 着色（底色 / 描边 / 图标圆底）；`CompactDishCard` 自动生效 |
| `frontend/src/pages/TonightPage.tsx` | 候选卡片按 `item.dish.creator_color` 着色并传给 `DishVisual` |
| `frontend/src/pages/DishDetailPage.tsx` | 头部卡片按 `dish.creator_color` 着色（wash 底 + border 描边），`DishVisual` 传 `color` |
| `frontend/src/pages/SpaceSettingsPage.tsx` | 成员卡片昵称旁显示该成员颜色的小圆点（`SpaceDetail.members[].color`） |

### 5.4 账号设置选色（`frontend/src/pages/AccountSettingsPage.tsx`）

- 新增「我的菜单颜色」卡片：
  - 说明文案：`你上传的菜会带上这个颜色，对方上传的用 TA 的颜色。`
  - 6 个颜色选项（色块 + 名称，选中时显示描边与对勾，带 `aria-pressed`）+「不设置（默认暖色）」选项。
  - 点击即保存：`PATCH /auth/me`，提交 `{ color: key }` 或 `{ color: null }`；保存中禁用重复点击；失败回退并 Toast。
  - 成功后：Toast 提示（如「你的颜色已经换好了。」）、`refresh()` 刷新当前用户、失效 `overview / dishes / dish / tonight / space` 查询，让对方端刷新后可见。
- 昵称的「保存昵称」提交体保持不变（`{ nickname }`）。

## 6. 测试计划

### 6.1 后端 pytest

- `PATCH /auth/me {"color": "pink"}` → 200 且 `user.color == "pink"`；`GET /auth/me` 一致。
- `PATCH /auth/me {"color": null}` → 清空为 `null`；`{"color": "neon"}` → 422。
- `PATCH /auth/me {"nickname": "新名字"}` 仍兼容；`{}` → 422。
- 创建菜的响应带 `creator_color`（未设色为 `null`）；设置颜色后创建/查询的 `creator_color` 为对应值。
- 列表、首页概览、今晚候选、翻车博物馆均带 `creator_color`。
- 用户改色后，同一道菜的 `creator_color` 立即随新颜色变化。
- 两位成员分别上传的菜各自带自己颜色的 `creator_color`；翻车博物馆按版本创建者取色。
- `test_migrations` 自动覆盖 0002 的升级与降级。

### 6.2 前端 Vitest

- `palette.test.ts`：`getUserColor("pink")` 返回完整色值；未知 key / `null` 返回 `null`；6 个颜色 key 与 `USER_COLORS` 一一对应。
- 账号设置颜色提交体：选色 / 清空分别生成 `{ color: "blue" }`、`{ color: null }`。

### 6.3 E2E（可选，视环境）

- 账号设置选「粉色」→ 记一笔 → 菜单卡片带该颜色样式；另一账号选「蓝色」上传的菜带蓝色。

## 7. 文档更新

- `docs/design/banshao-design.md`：
  - 6.5.1 `users` 表增加 `color` 字段行（可空，取值见调色板）。
  - 3.3 节补充一句：用户可选 6 种个人菜单颜色，用于给其上传的卡片与占位图着色。
- `README.md`：「现在可以做什么」补一条（每人可选菜单颜色，卡片底色与占位图跟随上传者颜色）。

## 8. 涉及文件清单

后端：

- `backend/app/models/user.py`
- `backend/alembic/versions/20261220_0002_user_color.py`（新建）
- `backend/app/schemas/auth.py`
- `backend/app/services/auth_service.py`
- `backend/app/services/serializers.py`
- `backend/app/services/dish_service.py`
- `backend/app/services/discovery_service.py`
- `backend/tests/test_auth_spaces.py` / `backend/tests/test_dishes_versions.py`（补充用例）

前端：

- `frontend/src/lib/palette.ts`（新建）
- `frontend/src/lib/palette.test.ts`（新建）
- `frontend/src/lib/api/types.ts`
- `frontend/src/components/dish.tsx`
- `frontend/src/pages/AccountSettingsPage.tsx`
- `frontend/src/pages/SpaceSettingsPage.tsx`
- `frontend/src/pages/MenuPage.tsx`
- `frontend/src/pages/HomePage.tsx`
- `frontend/src/pages/TonightPage.tsx`
- `frontend/src/pages/DishDetailPage.tsx`

文档：

- `docs/design/banshao-design.md`
- `README.md`

## 9. 验证与交付

1. 按 `README.md` 准备环境：`scripts/setup.ps1`（`.venv` + `pnpm install --frozen-lockfile`）。
2. 运行完整检查（同 `scripts/check.ps1`）：
   - 后端：`ruff check app tests alembic`、`mypy app`、`pytest`
   - 前端：`pnpm lint`、`pnpm typecheck`、`pnpm test`、`pnpm build`
3. 可选：`pnpm --dir frontend e2e`（需要本机 Chrome）。
4. 按 `AGENTS.md` 规则，实现完成后提交到 `main` 并推送到 `origin/main`；推送后确认本地与 `origin/main` 指向同一提交。

## 10. 边界与注意事项

- **未设置颜色的用户**：其菜品 `creator_color` 为 `null`，前端保持现有默认暖色外观，不做强制选择。
- **动态取色**：颜色在读取时关联用户，改色后历史菜自动跟着变，不需要批量更新数据。
- **颜色不是权限**：只用于视觉区分上传者，不改变任何权限或业务规则。
- **迁移兼容**：0002 必须幂等，避免新库（0001 已按实时 metadata 建出 `color` 列）升级时报 duplicate column。
- **对比度**：卡片底色只用 `wash`（极浅），正文继续用深咖色，保证 WCAG AA；`soft` 只用于无文字的占位图区域。
