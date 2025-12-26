# HoECommerce（课程电商演示项目）

## 项目概览
可闭环演示的电商平台（Customer + Admin），后端 Spring Boot + MySQL，前端 Vue 3（双前端工程），支持 Docker 一键部署。

## 在线体验
- Customer：`http://43.136.39.211/`
- Admin：`http://43.136.39.211/admin/`
- Swagger UI：`http://43.136.39.211/swagger-ui.html`
- 访问说明：站点域名 `hooo.site` 尚未完成备案，**目前只能通过 IP 访问**；备案完成后会切换为域名访问
- MailHog（仅用于本地/小测试；线上演示部署默认走真实 SMTP）：`http://43.136.39.211:8025`
- 默认账号（开发/演示）：`admin@hoe.com` / `Admin123!`

邮件收不到的常见原因
- 注册/登录流程本身不发送“注册确认邮件”（目前只在下单/支付/发货/确认收货等节点发业务通知）。
- 线上演示部署使用真实 SMTP：发件人地址为 `athoyinls@noreply.hooo.site`（域名可用于发信，即使站点暂不支持域名访问）。
- 如需本地也发到真实邮箱：在 `.env` 配置 `MAIL_HOST/MAIL_PORT/MAIL_USERNAME/MAIL_PASSWORD/MAIL_SMTP_AUTH/MAIL_SSL_ENABLE/MAIL_STARTTLS_ENABLE/MAIL_FROM` 后重启（详见 `docs/configuration.md`）。

## 核心功能
- Customer：浏览/搜索商品、加购、下单、支付确认（demo）、订单详情与确认收货
- Admin：商品管理、订单发货、客户管理（含事件流水）、销售报表
- 邮件通知：Outbox + 定时任务（best-effort，不阻塞主交易）

## 技术与架构要点
- 后端：Spring Boot、JWT 鉴权、Flyway 迁移、MySQL
- 邮件：Outbox 表 + 定时任务重试（不引入 MQ）
- 前端：Vue 3（Customer / Admin 两个工程），Element Plus
- 契约：`docs/openapi.yaml` 为权威来源（路径前缀 `/api/v1`）

## 5 分钟演示路径
注册/登录 → 浏览/搜索商品 → 加入购物车 → 下单 → 模拟支付确认 → 管理端发货 → 用户端查看订单/发货信息 → 邮件确认（演示环境走真实 SMTP；本地默认 MailHog）→ 管理端销售统计有数据。

补充验证点见：`docs/testing.md`（包含 `customer-journey-analytics` 额外验证点）。

## 本地 / Docker 启动
本地（dev）：
1) 启动依赖（MySQL + MailHog）：`docker compose up -d`
2) 启动后端：`SPRING_PROFILES_ACTIVE=dev ./mvnw spring-boot:run`
3) 启动前端：
   - Customer：`cd frontend-customer && npm install && npm run dev`
   - Admin：`cd frontend-admin && npm install && npm run dev`

VPS / Docker（demo，推荐）：
1) `cp .env.example .env`，至少设置 `JWT_SECRET`、`MYSQL_ROOT_PASSWORD`
2) `docker compose -f docker-compose.prod.yml up -d --build`
3) 访问：
   - Customer：`http://<VPS_IP>/`
   - Admin：`http://<VPS_IP>/admin/`
   - Swagger UI：`http://<VPS_IP>/swagger-ui.html`
   - MailHog：`http://<VPS_IP>:8025`

说明：
- 课程演示请使用 `SPRING_PROFILES_ACTIVE=demo`（而不是 `dev`）。
- `demo` 会启用：管理员 seed + mock 支付确认，仅用于课程演示；`prod`/默认环境必须禁用。

## 设计取舍与限制
- 图片不做上传/存储：目前仅支持 `imageUrl` 外链；如需上传/托管需单独切片落地存储方案
- 邮件发送策略：本地小测试默认 MailHog；集成测试/演示环境建议配置真实 SMTP（`docs/configuration.md`）
- 事件采集为 best-effort：失败不阻塞主流程；去重依赖 DB 唯一约束/幂等语义

## 文档与扩展
- 部署（VPS / Docker）：`docs/deploy-docker.md`
- 配置（profiles / 环境变量）：`docs/configuration.md`
- API 契约（权威来源）：`docs/openapi.yaml`
- 架构概览与扩展点：`docs/architecture.md`
- 数据模型与迁移：`docs/data-model.md`
- 测试与验证：`docs/testing.md`
- 扩展指南：`docs/extending.md`
- 文档写作规范：`docs/writing.md`
