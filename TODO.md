# TODO（跨 Agent 共享）

本文件是 Architect/Backend/Frontend/Reviewer 的共享事实来源与任务看板（文档优先沟通）。

## Status（每次交接必须更新）
- CurrentBranch: main
- NextRole: Architect
- LastUpdated: 2025-12-22
- ContractSoT: `docs/openapi.yaml`
- MergePending: （事故恢复）已合入 main：`1b9acfa`（frontend）、`5754ccf`（backend）、`2d5252a`（docs）、`bd107ee`（board）
- Verification (latest):
  - 依赖：`docker compose up -d`
  - 后端：`./mvnw test`；`SPRING_PROFILES_ACTIVE=dev ./mvnw spring-boot:run`
  - 前端（合入后）：
    - Customer：`cd frontend-customer && npm install && npm run dev`（默认 `http://localhost:5173`）
    - Admin：`cd frontend-admin && npm install && npm run dev`（默认 `http://localhost:5174`）
    - 若后端不在 `8080`：`VITE_PROXY_TARGET=http://localhost:<port>` 或 `VITE_API_BASE_URL=http://localhost:<port>`
  - Codex CLI 备注：在 sandbox 下运行 `./mvnw test` 可能因 Mockito/ByteBuddy attach 权限受限而失败；需要批准权限（见 `docs/workflow.md`）
  - ReleaseReady: Slice-1 v0.1.0（功能演示已具备；但“公开 GitHub + 云部署”仍需 docs/公开面整理，见 This Week）

## This Week
- [ ] [Backend][P0] 增加 `demo` profile：课程演示可部署闭环（非 dev）
  - Evidence：`src/main/java/com/ho/hoecommerce/auth/seed/DevSeedRunner.java`、`src/main/java/com/ho/hoecommerce/payment/api/PaymentMockController.java` 当前均为 `@Profile("dev")`
  - DoD：
    - 新增 `application-demo.yaml`
    - `demo` 下启用管理员 seed + mock 支付确认（用于演示支付→发货闭环）
    - 默认/`prod` 下禁用管理员 seed 与 mock 支付确认
    - 文档明确：服务器演示使用 `SPRING_PROFILES_ACTIVE=demo`（不是 `dev`/`prod`）
  - Related docs：`docs/index.md`、`docs/quality-gates.md`

- [ ] [DevOps/Docs][P0] 前后端 Docker 化 + Nginx 反代（VPS 一套 compose 起全栈）
  - DoD：
    - 新增后端 `Dockerfile`（Java 21）
    - 新增 `frontend-customer/Dockerfile`、`frontend-admin/Dockerfile`（build→静态）
    - 新增 Nginx 配置：静态托管 customer/admin，反代 `/api/` 到后端
    - 新增 `docker-compose.prod.yml`（mysql + backend + nginx；mailhog 可选但需说明仅演示）
    - 新增 `docs/deploy-docker.md` + 根目录 `README.md`（公开版最小入口）
  - Related docs：`docs/index.md`、`docs/quality-gates.md`

- [ ] [Docs][P0] 公共 GitHub 公开面整理（移除内部 prompt/交接物）
  - Evidence（当前存在且被跟踪）：`docs/prompt/*.prompt.md`、`NextUserPrompt.md`
  - DoD：
    - `docs/prompt/` 不出现在 public main（迁移到仓库外或私有仓库；至少从本仓库删除）
    - `NextUserPrompt.md` 不作为公共交接物：改为 `NextUserPrompt.template.md`（可公开模板）+ `.gitignore` 忽略本机 `NextUserPrompt.md`
    - 修复断链：`docs/index.md` 当前引用 `docs/my_docs/prompt_engineering.md`，但 `docs/my_docs` 被忽略；公开版应移除该链接或提供公开替代文档
  - Related docs：`docs/index.md`、`docs/workflow.md`

- [ ] [Docs][P0] 云服务器部署文档最小集（README + 部署指引）
  - DoD：
    - 新增根目录 `README.md`：项目介绍、文档导航、本地启动、回归点（引用 `docs/quality-gates.md`）、契约 SoT（`docs/openapi.yaml`）
    - 新增 `docs/deploy-vps.md`（或同等命名）：前端静态部署（Nginx）+ 后端部署（Java 21 或容器化）+ 必要 env（含 `JWT_SECRET`）+ MySQL/Flyway 说明
    - 提供 `.env.example`（不要提交真实 `.env`/密钥/服务器地址到 GitHub）
  - Related docs：`docs/index.md`、`docs/quality-gates.md`、`docs/doc-update-policy.md`

- [x] [Frontend][P0] 事故恢复：恢复 `frontend-customer/` 与 `frontend-admin/`
  - DoD：
    - `frontend-customer/` 与 `frontend-admin/` 存在且被 git 跟踪（避免再次“目录消失”）
    - Customer：`cd frontend-customer && npm install && npm run dev` 可启动（默认 `http://localhost:5173`）
    - Admin：`cd frontend-admin && npm install && npm run dev` 可启动（默认 `http://localhost:5174`）
    - 按 `docs/quality-gates.md` 的 “Frontend UI 回归点（Slice-1）” 可逐条复检
    - `docs/index.md` 的 “5 分钟演示（Slice-1）” 与实际 UI 行为一致（端口/入口/检查点）
  - Evidence：`frontend-customer/package.json`、`frontend-admin/package.json`
  - Related docs：`docs/index.md`、`docs/quality-gates.md`、`docs/openapi.yaml`

- [x] [Docs][P1] Slice-1：联调演示脚本固化
  - DoD：在 `docs/index.md` 补 5 分钟演示步骤（含默认账号、MailHog 检查点）
  - Evidence：`docs/index.md`（5 分钟演示 Slice-1）
  - Related docs：`docs/index.md`、`docs/quality-gates.md`

- [x] [Backend][P0] 修复启动缺表：Flyway 补偿迁移 `cart_item`
  - DoD：
    - `SPRING_PROFILES_ACTIVE=dev ./mvnw spring-boot:run` 不再报 `missing table cart_item`
    - MySQL 中存在 `cart_item` 表，且 `flyway_schema_history` 记录了新增版本
  - Evidence：
    - 迁移：`src/main/resources/db/migration/V3__create_cart_item.sql`
    - 启动引导：`src/main/java/com/ho/hoecommerce/config/FlywayBootstrapConfig.java`
  - Verify：
    - `docker compose up -d`
    - `SPRING_PROFILES_ACTIVE=dev ./mvnw spring-boot:run`
    - `mysql -h 127.0.0.1 -P 3306 -u hoe -phoe -e "SHOW TABLES LIKE 'cart_item'; SELECT version,description FROM flyway_schema_history ORDER BY installed_rank DESC LIMIT 5;"`
  - Related docs：`docs/index.md`、`docs/quality-gates.md`

## In Progress
- (empty)

## Backlog
- [ ] [Docs][P1] 运行时对齐：导出 `docs/openapi.runtime.yaml` 并与 `docs/openapi.yaml` 做差异检查（只作为提示，不覆盖契约）
  - DoD：文档写清楚导出命令；Reviewer 能复检差异并给出处理方式（修代码或修契约）
  - Related docs：`docs/doc-update-policy.md`、`scripts/export-openapi.sh`

- [ ] [Backend][P1] Outbox 防重复发送（事务回滚/重试场景）
  - DoD：至少单实例下不会因事务回滚/重试导致重复邮件（可选：after-commit；或“先标记发送中再发送”）
  - Related docs：`docs/architecture.md`、`docs/data-model.md`

## Done
- [x] [Docs][P1] 契约基线策略固化（契约先行 + 运行时对齐）
  - Evidence：`docs/doc-update-policy.md`、`docs/architecture.md`、`docs/index.md`
- [x] [Docs][P0] API 统一响应 + 状态码 + 幂等/红线口径落盘
  - Evidence：`docs/api.md`、`docs/data-model.md`、`docs/quality-gates.md`
- [x] [Backend][P0] Slice-1：后端闭环能力（Catalog/Cart/Order/Payment/Shipment/Reporting/Outbox + AdminOrders）
  - Related docs：`docs/openapi.yaml`、`docs/quality-gates.md`
