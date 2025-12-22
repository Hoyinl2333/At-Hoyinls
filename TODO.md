# TODO（跨 Agent 共享）

本文件是 Architect/Backend/Frontend/Reviewer 的共享事实来源与任务看板（文档优先沟通）。

## Status（每次交接必须更新）
- CurrentBranch: main
- NextRole: Reviewer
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
  - ReleaseReady: Slice-1 v0.1.0（可打 tag/发布；无需继续推进 Architect 任务）

## This Week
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
