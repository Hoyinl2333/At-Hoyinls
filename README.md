# HoECommerce（课程电商演示项目）

本项目是一个可闭环演示的电商平台（Customer + Admin），后端 Spring Boot + MySQL，前端 Vue 3（双前端工程），支持 Docker 一键部署。

## 快速开始（VPS / Docker，推荐）
1) 准备环境：安装 Docker + Docker Compose（VPS 上开通 80/3306/8025 端口按需）
2) 配置环境变量：
   - `cp .env.example .env`
   - 编辑 `.env`：至少设置 `JWT_SECRET`、`MYSQL_ROOT_PASSWORD`
3) 一键启动（demo profile）：
   - `docker compose -f docker-compose.prod.yml up -d --build`
4) 访问：
   - Customer：`http://<VPS_IP>/`
   - Admin：`http://<VPS_IP>/admin/`
   - Swagger UI：`http://<VPS_IP>/swagger-ui.html`
   - MailHog（demo）：`http://<VPS_IP>:8025`

说明：
- 课程演示请使用 `SPRING_PROFILES_ACTIVE=demo`（而不是 `dev`）。
- `demo` 会启用：管理员 seed + mock 支付确认（受限于鉴权/归属校验），仅用于课程演示；`prod`/默认环境必须禁用。

## 文档入口（Docs Pack）
- `docs/index.md`：项目导航与本地演示步骤
- `docs/openapi.yaml`：API 契约 SoT（`/api/v1`）
- `docs/quality-gates.md`：回归点与验收清单
- `docs/deploy-docker.md`：Docker 部署细节（含 Nginx 反代/静态托管）

## 本地开发（可选）
- 依赖：`docker compose up -d`
- 后端：`SPRING_PROFILES_ACTIVE=dev ./mvnw spring-boot:run`
- 前端：
  - `cd frontend-customer && npm install && npm run dev`
  - `cd frontend-admin && npm install && npm run dev`

