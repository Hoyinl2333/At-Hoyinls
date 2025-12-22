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

## 文档（深入说明）
- 部署（VPS / Docker）：`docs/deploy-docker.md`
- 配置（profiles / 环境变量）：`docs/configuration.md`
- API 契约（权威来源）：`docs/openapi.yaml`（`/api/v1`）
- 架构概览与扩展点：`docs/architecture.md`
- 数据模型与迁移：`docs/data-model.md`
- 测试与验证：`docs/testing.md`
- 扩展指南：`docs/extending.md`
- 文档写作规范：`docs/writing.md`

## 最小功能闭环（演示路径）
注册/登录 → 浏览/搜索商品 → 加入购物车 → 下单 → 模拟支付确认 → 管理端发货 → 用户端查看订单/发货信息 → 邮件确认（MailHog 可查看）→ 管理端销售统计有数据

## 5 分钟演示（本地）
前置：安装 `docker`、`node`、`npm`；默认端口：后端 `8080`，Customer `5173`，Admin `5174`，MailHog `8025`。

1) 启动依赖（MySQL + MailHog）
- `docker compose up -d`
- 打开 MailHog：`http://localhost:8025`

2) 启动后端（本地开发）
- `SPRING_PROFILES_ACTIVE=dev ./mvnw spring-boot:run`
- 若需要可部署演示：使用 `demo`（见 `docs/deploy-docker.md`），不要用 `dev`

3) 启动前端（两个工程）
- Customer：`cd frontend-customer && npm install && npm run dev`
- Admin：`cd frontend-admin && npm install && npm run dev`

4) 管理端：创建商品
- 登录管理员账号（见下文“默认账号”）
- 在“商品管理”创建商品（确保上架且库存大于 0）

5) 顾客端：下单与支付
- 注册/登录普通用户
- 浏览商品 → 加入购物车 → 结算下单
- 在订单详情创建支付单 → 点击“模拟支付确认”（订单应变为已支付）

6) 管理端：发货
- 在“订单列表”找到该订单并发货
- 顾客端订单详情刷新，应能看到发货信息
- MailHog 中应出现“已发货”邮件

7) 管理端：销售报表
- 选择日期范围（含今天），应看到订单数/销售额

## 默认账号（开发/演示）
- 管理员（`dev` / `demo`）：`admin@hoe.com` / `Admin123!`（启动时自动创建或确保存在）
- 普通用户：走注册流程创建

## 仓库结构（概览）
- `src/main/**`：后端（Spring Boot）
- `src/test/**`：后端测试
- `frontend-customer/`：顾客端前端
- `frontend-admin/`：管理端前端
- `docs/`：文档

## 本地开发（可选）
- 依赖：`docker compose up -d`
- 后端：`SPRING_PROFILES_ACTIVE=dev ./mvnw spring-boot:run`
- 前端：
  - `cd frontend-customer && npm install && npm run dev`
  - `cd frontend-admin && npm install && npm run dev`
