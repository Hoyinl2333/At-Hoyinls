# At Hoyinl's

[English](../README.md)

At Hoyinl's 是一个支持 Customer 端与 Admin 端完整闭环演示的电商项目，采用 Spring Boot、MySQL 与双 Vue 3 前端实现，并提供本地开发与 Docker 演示部署方案。

## 核心特性

- Customer 端：商品浏览、搜索、购物车、下单、模拟支付确认、订单详情与确认收货
- Admin 端：商品管理、订单发货、客户行为分析、销售报表
- 邮件通知：基于 outbox + 定时重试，采用 best-effort 设计，不阻塞主交易
- 环境分层：提供 `dev`、`demo`、`prod` 三类 profile，便于开发、演示与正式部署隔离

## 在线演示

- Customer：http://43.136.39.211/products
- Admin：http://43.136.39.211/admin/
- Swagger UI：http://43.136.39.211/swagger-ui.html
- MailHog（主要用于本地/轻量测试）：http://43.136.39.211:8025
- 演示账号：`MyAtHoyinls@outlook.com / MyHoEPassword2025`

说明：站点域名 `hooo.site` 尚未完成备案，目前演示环境仅通过 IP 访问。

## 架构概览

- 后端：Spring Boot、JWT 鉴权、Flyway 迁移、MySQL
- 前端：Vue 3，拆分为 `frontend-customer` 与 `frontend-admin` 两个工程，UI 组件库为 Element Plus
- 契约：`docs/openapi.yaml` 是 `/api/v1` 接口的权威来源
- 通知：使用邮件 outbox 表 + 定时任务重试，不额外引入消息队列

## 快速开始

### 本地开发

1. 启动依赖服务：

   ```bash
   docker compose up -d
   ```

2. 启动后端：

   ```bash
   SPRING_PROFILES_ACTIVE=dev ./mvnw spring-boot:run
   ```

3. 启动 Customer 前端：

   ```bash
   cd frontend-customer
   npm install
   npm run dev
   ```

4. 启动 Admin 前端：

   ```bash
   cd frontend-admin
   npm install
   npm run dev
   ```

5. 可选的构建校验：

   ```bash
   cd frontend-customer && npm run build
   cd frontend-admin && npm run build
   ```

如果后端不在 `8080` 端口，请为前端配置 `VITE_PROXY_TARGET` 或 `VITE_API_BASE_URL`。

### Docker 演示部署

1. 创建环境变量文件：

   ```bash
   cp .env.example .env
   ```

2. 至少设置 `.env` 中的 `JWT_SECRET` 与 `MYSQL_ROOT_PASSWORD`。

3. 构建并启动演示栈：

   ```bash
   docker compose -f docker-compose.prod.yml up -d --build
   ```

4. 访问：
   - Customer：`http://<VPS_IP>/`
   - Admin：`http://<VPS_IP>/admin/`
   - Swagger UI：`http://<VPS_IP>/swagger-ui.html`
   - MailHog：`http://<VPS_IP>:8025`

课程演示建议使用 `SPRING_PROFILES_ACTIVE=demo`。`demo` 会启用管理员 seed 与 mock 支付确认，这些能力在 `prod` 环境必须关闭。

## 演示路径

注册或登录后，依次完成商品浏览与搜索、加入购物车、下单、演示支付确认、后台发货，再回到用户端查看订单与物流状态。演示环境通过真实 SMTP 发送邮件；本地开发默认使用 MailHog。

## 项目结构

```text
.
├── src/                  # Spring Boot 后端
├── frontend-customer/    # 用户端 Vue 应用
├── frontend-admin/       # 管理端 Vue 应用
├── docs/                 # 对外交付文档
├── deploy/               # Nginx 与部署资产
└── docker-compose*.yml   # 本地与演示部署入口
```

## 文档索引

| 文档内容 | 文件 |
| --- | --- |
| English README | [../README.md](../README.md) |
| 部署与配置 | [deploy.md](deploy.md) |
| API 契约 | [openapi.yaml](openapi.yaml) |
| 架构说明 | [architecture.md](architecture.md) |
| 数据模型与迁移 | [data-model.md](data-model.md) |

## 当前取舍

- 商品图片目前仅支持 `imageUrl` 外链，尚未实现上传与托管
- 本地邮件测试默认使用 MailHog；演示或集成环境建议配置真实 SMTP
- 客户行为采集采用 best-effort 方式，失败不应阻塞主交易流程
