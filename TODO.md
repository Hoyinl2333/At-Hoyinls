# TODO（跨 Agent 共享）

本文件是 Architect/Backend/Frontend/Reviewer 的共享事实来源与任务看板（文档优先沟通）。

## Status（每次交接必须更新）
- CurrentBranch: main
- NextRole: Reviewer
- LastUpdated: 2025-12-22
- ContractSoT: `docs/openapi.yaml`
- Verification (latest):
  - 依赖：`docker compose up -d`
  - 后端：`./mvnw test`；`SPRING_PROFILES_ACTIVE=dev ./mvnw spring-boot:run`
  - 前端：
    - Customer：`cd frontend-customer && npm install && npm run dev`（默认 `http://localhost:5173`）
    - Admin：`cd frontend-admin && npm install && npm run dev`（默认 `http://localhost:5174`）
    - 若后端不在 `8080`：`VITE_PROXY_TARGET=http://localhost:<port>` 或 `VITE_API_BASE_URL=http://localhost:<port>`
  - Codex CLI 备注：在 sandbox 下运行 `./mvnw test` 可能因 Mockito/ByteBuddy attach 权限受限而失败；需要批准权限（见 `docs/workflow.md`）

## This Week
- [x] [Frontend][P0] Slice-1：工程初始化（Customer + Admin）
  - DoD：创建 `frontend-customer/` 与 `frontend-admin/`（Vue3/Vite/TS/Pinia/ElementPlus）；支持 `VITE_PROXY_TARGET`/`VITE_API_BASE_URL`
  - Related docs：`docs/openapi.yaml`、`docs/quality-gates.md`

- [x] [Frontend][P0] Slice-1：鉴权与路由守卫
  - DoD：登录页；token 持久化；请求自动带 `Authorization: Bearer <token>`；admin 路由需管理员权限（否则引导登录/提示）
  - Verify：按 `docs/quality-gates.md` 的 401/403 与 UI 回归点可复检
  - Related docs：`docs/openapi.yaml`、`docs/quality-gates.md`

- [x] [Frontend][P0] Slice-1：Customer 闭环页面
  - DoD：商品列表/详情→购物车→下单（自动生成并注入 `Idempotency-Key`）→支付（mock-confirm）→订单/发货查询
  - Verify：按 `docs/quality-gates.md` 的幂等/红线/状态机回归点逐条可复检
  - Related docs：`docs/openapi.yaml`、`docs/quality-gates.md`

- [x] [Frontend][P0] Slice-1：Admin 闭环页面
  - DoD：商品管理（CRUD）→订单列表→发货（幂等）→销售报表（日期范围）
  - Verify：非 admin 访问 admin 页面应被拦截/提示；发货幂等可通过重复操作复检
  - Related docs：`docs/openapi.yaml`、`docs/quality-gates.md`

- [x] [Frontend][P1] Slice-1：联调演示脚本固化
  - DoD：在 `docs/index.md` 补 5 分钟演示步骤（含默认账号、MailHog 检查点）
  - Evidence：`docs/index.md`（5 分钟演示 Slice-1）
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
