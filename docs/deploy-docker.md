# Docker 部署（VPS / demo profile）

## 受众
- Backend：环境变量、profile、安全边界（demo vs prod）
- Frontend：同域部署（无 CORS），Customer `/`，Admin `/admin/`
- Reviewer：一套命令从 0 启动并跑通闭环

## 部署目标（demo）
在 VPS 上无需 `dev` profile，也能走通闭环：下单 → mock 支付确认 → 发货 → 邮件（MailHog）→ 报表。

安全约束：
- `demo`：允许 seed 管理员 + mock 支付确认（课程演示用）。
- `prod`/默认：必须禁用 mock 支付确认、必须禁用自动 seed（避免公开环境越权风险）。

## 文件清单
- `Dockerfile`：后端（Java 21，构建 jar + 运行）
- `deploy/nginx.conf`：Nginx 静态托管（Customer `/`、Admin `/admin/`）+ 反代 `/api/`
- `deploy/nginx.Dockerfile`：构建并打包双前端产物到同一个 Nginx 镜像
- `docker-compose.prod.yml`：mysql + backend + nginx + mailhog（demo）
- `.env.example`：环境变量示例（不含真实密钥）

## 一键启动（推荐）
1) 配置环境变量（必须）
- `cp .env.example .env`
- 编辑 `.env`：
  - `JWT_SECRET`：必填（长随机串）
  - `MYSQL_ROOT_PASSWORD`：必填
  - `SPRING_PROFILES_ACTIVE=demo`：演示用

2) 启动（构建并运行）
- `docker compose -f docker-compose.prod.yml up -d --build`

3) 访问入口
- Customer：`http://<VPS_IP>/`
- Admin：`http://<VPS_IP>/admin/`
- Swagger：`http://<VPS_IP>/swagger-ui.html`
- MailHog：`http://<VPS_IP>:8025`

## 演示闭环（demo profile）
按 `docs/index.md` 的 “5 分钟演示（Slice-1）” 走；差异点：
- 后端 profile 使用 `demo`（compose 已设置）
- mock 支付确认可用（demo/dev-only，且 `app.mock.enabled=true`）

## 部署前检查清单（P1）
- 端口：
  - `HTTP_PORT`（默认 80）：对外开放
  - `BACKEND_PORT`（默认 8080）：可选（若只走 Nginx，可不对外开放）
  - `MAIL_WEB_PORT`（默认 8025）：可选（只用于演示看邮件）
  - `MYSQL_PORT`（默认 3306）：建议仅内网，不对公网开放
- Flyway：
  - 首次启动应创建 `flyway_schema_history` 并迁移到最新版本
- 回滚（课程场景）：
  - `docker compose -f docker-compose.prod.yml down`
  - 清库重来（会丢数据）：`docker compose -f docker-compose.prod.yml down -v`

## Nginx 路由约定
- `GET /`：Customer SPA（静态）
- `GET /admin/`：Admin SPA（静态）
- `/api/**`：反代到后端容器 `backend:8080`

