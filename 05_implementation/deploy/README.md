# 部署编排（单机演示环境）

没有部署机器、域名与微信 AppID（12-10 定），先用本机 Docker Compose 演示；微信、账单、大模型、COS 都指向 WireMock，答辩材料里说明。

```powershell
cd 05_implementation/admin
npm ci
npm run build
cd ../deploy
copy .env.example .env   # 改两个数据库密码；.env 不进仓库
docker compose up -d --build
```

| 容器 | 作用 |
|---|---|
| nginx | 对外唯一端口（默认 80，`.env` 的 `HTTP_PORT` 可改），根路径提供管理工作台（`../admin/dist`），`/api/` 反向代理到后端 |
| app | 后端单实例，用受限账号 `freshchef_app` 连库 |
| mysql | 首次初始化依次执行 `schema.sql`、`../seed.sql`、`mysql/03-app-user.sh` |
| redis | 会话令牌、AI 额度计数 |
| wiremock | 外部网关 Mock，夹具在 `../wiremock/` |
| backup | 每日 03:00 `mysqldump` 到 `./backups`，保留最近 7 份 |

- **受限账号**：业务表授予增删改查，`audit_log` 只授予 `SELECT`、`INSERT`（U11）；MySQL 不能在库级授权后单独收回某张表，所以脚本逐表授权。
- **管理员**：种子账号 `sysadmin`、`contentadmin`，初始密码见 `../seed.sql` 注释，部署后先改掉。
- **HTTPS**：没有证书时只开 HTTP；有证书后在 `nginx/default.conf` 加 `listen 443 ssl` 与证书路径。
- **定时任务**：`.env` 里 `FRESHCHEF_JOBS_ENABLED=true` 打开 J1～J4（各自实现完成后再开）。
- **清空重来**：`docker compose down -v`（会删掉数据卷）。

12-10 在本机验证过：全新数据卷初始化后，经 Nginx 完成注册、登录、偏好查询、管理员登录、参数修改、审计查询与退出；应用账号对 `audit_log` 执行 UPDATE 被拒绝；备份命令能生成 gzip 文件。
