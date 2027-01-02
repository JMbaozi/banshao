# ECS 部署

生产环境使用 1Panel 已有的 OpenResty 作为入口：

```text
浏览器 -> spoon.yucol.top (HTTPS, OpenResty)
          ├─ /api/* -> 127.0.0.1:18000 -> banshao-api 容器
          └─ /*     -> 前端静态文件，history fallback 到 index.html
```

后端容器只绑定回环地址，不直接暴露到公网；SQLite 与上传目录映射到宿主机
`/opt/banshao/data`，备份写入 `/opt/banshao/backups`。

## 文件布局

```text
/opt/banshao/
  backend/         后端源码
  deploy/          Dockerfile、入口脚本、OpenResty 配置模板
  compose.yaml
  .env             生产配置（仅服务器保存，权限 600）
  data/            banshao.db 与 uploads/
  backups/         每日备份与 backup.log
```

Android 正式包不由后端容器提供，而是放在 OpenResty 的独立静态目录
`/www/sites/spoon.yucol.top/downloads/android`。前端文件重新发布不会覆盖该目录；
`stable.json` 的格式和“先上传 APK、再替换清单”的发布步骤见
[Android 应用内更新](../docs/android-in-app-update.md)。对应 OpenResty location 已包含在
`openresty-spoon.https.conf` 与 `openresty-spoon.http.conf` 中，首次启用时需同步配置并重载 OpenResty。

## 更新后端

```bash
cd /opt/banshao
docker compose up -d --build
docker compose ps
curl -fsS https://spoon.yucol.top/api/v1/health
```

容器入口会先执行 `alembic upgrade head`，再以单 worker 启动 Uvicorn。

## 备份与恢复

每日任务执行：

```bash
docker exec banshao-api python -m app.jobs.backup --keep-days 30
```

备份目录包含通过 SQLite backup API 生成并做过 `integrity_check` 的数据库、
上传文件归档和 SHA-256 清单。恢复时先停止容器，将选定备份的
`banshao.db` 放回 `/opt/banshao/data`，解压 `uploads.tar.gz` 到同一目录，再启动：

```bash
cd /opt/banshao
docker compose stop api
# 此处执行数据库与 uploads 恢复
docker compose start api
curl -fsS https://spoon.yucol.top/api/v1/health
```

恢复前应保留当前数据副本。备份存放在同机目录，生产上还应同步到 ECS 之外的私有存储。
