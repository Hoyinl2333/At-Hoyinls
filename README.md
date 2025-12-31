# At Hoyinl's

> 项目作者： 
> 华南理工大学 ｜ 23计科双学位班 ｜ 202330332981 ｜ 肖运铎

## 项目概览
可闭环演示的电商平台（Customer + Admin），后端 Spring Boot + MySQL，前端 Vue 3（双前端工程），支持 Docker 一键部署。

## 在线体验
- Customer：http://43.136.39.211/products
- Admin：http://43.136.39.211/admin/
- Swagger UI：http://43.136.39.211/swagger-ui.html
- 访问说明：站点域名 `hooo.site` 尚未完成备案，**目前只能通过 IP 访问**；备案完成后会切换为域名访问
- MailHog（仅用于本地/小测试；线上演示部署默认走真实 SMTP）：http://43.136.39.211:8025
- 默认账号（开发/演示）：MyAtHoyinls@outlook.com / MyHoEPassword2025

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

部署与配置说明见：`docs/deploy.md`。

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
- 邮件发送策略：本地小测试默认 MailHog；集成测试/演示环境建议配置真实 SMTP（见 `docs/deploy.md`）
- 事件采集为 best-effort：失败不阻塞主流程；去重依赖 DB 唯一约束/幂等语义

## 文档与扩展
| 文档内容                 | 文件路径（相对路径）                            |
|--------------------------|---------------------------------------|
| 部署与配置               | [deploy.md](docs/deploy.md)           |
| API 契约（权威来源）     | [openapi.yaml](docs/openapi.yaml)     |
| 架构概览与扩展点         | [architecture.md](docs/architecture.md) |
| 数据模型与迁移           | [data-model.md](docs/data-model.md)   |

