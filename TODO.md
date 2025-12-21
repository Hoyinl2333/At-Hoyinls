# TODO（跨 Agent 共享）

本文件是 Architect/Backend/Frontend/Reviewer 的共享事实来源与任务看板（文档优先沟通）。

## Status（每次交接必须更新）
- CurrentBranch: feat/backend-foundation
- NextRole: Architect
- LastUpdated: 2025-12-21
- ContractSoT: `docs/openapi.yaml`
- Verification (latest):
  - 本机（Java 25.0.1）：
    - `java -version`
    - `./mvnw -DskipTests package`
    - `./mvnw test`（连续 2 次）
    - `HOME=$(mktemp -d) ./mvnw -DskipTests package` + `HOME=$(mktemp -d) ./mvnw test`（模拟冷缓存；需网络批准）
  - Java 21（本机为 GraalVM 21.0.7）：
    - `JAVA_HOME=$(/usr/libexec/java_home -v 21) ./mvnw test`
  - 备注：为提升 JDK25+ 稳定性，测试侧固定 mock maker：`src/test/resources/mockito-extensions/org.mockito.plugins.MockMaker`（`mock-maker-subclass`）；CI/统一基线仍以 `docs/quality-gates.md` 的 Java 21 为准。

## This Week
- [x] [Docs][P1] 契约先行：确认 `docs/openapi.yaml` 覆盖 MVP 闭环且无矛盾
  - DoD：`docs/openapi.yaml` 覆盖 Auth/Catalog/Cart/Order/Payment/Shipment/Admin/Reporting 的最小字段；`docs/api.md` 不与其冲突
  - Related docs：`docs/openapi.yaml`、`docs/api.md`、`docs/quality-gates.md`

- [x] [Backend][P0] Slice-1：Catalog（顾客端浏览 + 管理端商品 CRUD）
  - DoD：实现 `GET /api/v1/products`、`GET /api/v1/products/{id}`、`/api/v1/admin/products*`（按 `docs/openapi.yaml`）
  - Tests：至少 1 条 WebMvcTest 覆盖匿名可查/管理员可写/非管理员 403
  - Evidence：`src/main/java/com/ho/hoecommerce/catalog/api/CatalogController.java`、`src/main/java/com/ho/hoecommerce/admin/api/AdminProductController.java`、`src/test/java/com/ho/hoecommerce/catalog/CatalogControllerTest.java`、`src/test/java/com/ho/hoecommerce/admin/AdminProductControllerTest.java`
  - Related docs：`docs/openapi.yaml`、`docs/quality-gates.md`（MVP 回归点）

- [x] [Backend][P0] Slice-1：Cart（加购/改数/删/查）
  - DoD：实现 `/api/v1/cart*`（按 `docs/openapi.yaml`），并满足 401 行为与 envelope 一致
  - Tests：至少 1 条用例覆盖 401 与基本加购/查
  - Evidence：`src/main/java/com/ho/hoecommerce/cart/api/CartController.java`、`src/test/java/com/ho/hoecommerce/cart/CartControllerTest.java`
  - Related docs：`docs/openapi.yaml`、`docs/quality-gates.md`（MVP 回归点）

- [x] [Backend][P0] Slice-1：Order（从购物车下单 + 幂等 + 查询 + 取消）
  - DoD：实现 `/api/v1/orders*`，`Idempotency-Key` 缺失 400；同键幂等返回 200/201 且 orderNo 不变
  - Tests：覆盖幂等（同键）与非法取消/状态冲突 409
  - Evidence：`src/main/java/com/ho/hoecommerce/order/api/OrderController.java`、`src/main/java/com/ho/hoecommerce/order/service/OrderService.java`、`src/test/java/com/ho/hoecommerce/order/OrderControllerTest.java`
  - Related docs：`docs/openapi.yaml`、`docs/quality-gates.md`

- [x] [Backend][P0] Slice-1：Payment（创建支付幂等 + mock-confirm 红线）
  - DoD：实现 `/api/v1/payments*`，按订单幂等（201/200）；`mock-confirm` 必须登录 + 所有权校验 403
  - Tests：覆盖“用户 B 不能确认用户 A payment”的 403（红线）
  - Evidence：`src/main/java/com/ho/hoecommerce/payment/api/PaymentController.java`、`src/main/java/com/ho/hoecommerce/payment/api/PaymentMockController.java`、`src/test/java/com/ho/hoecommerce/payment/PaymentMockControllerTest.java`
  - Related docs：`docs/openapi.yaml`、`docs/quality-gates.md`

- [x] [Backend][P0] Slice-1：Shipment（管理端发货幂等 + 用户查发货）
  - DoD：实现 `POST /api/v1/admin/orders/{orderNo}/ship` 幂等（201/200）+ `GET /api/v1/shipments/{orderNo}` 所有权校验
  - Tests：覆盖发货幂等与未支付发货 409
  - Evidence：`src/main/java/com/ho/hoecommerce/admin/api/AdminShipmentController.java`、`src/main/java/com/ho/hoecommerce/shipment/service/ShipmentService.java`、`src/test/java/com/ho/hoecommerce/shipment/AdminShipmentControllerTest.java`
  - Related docs：`docs/openapi.yaml`、`docs/quality-gates.md`

- [x] [Backend][P1] Slice-1：Reporting（最小销售统计）
  - DoD：实现 `GET /api/v1/admin/reports/sales`（按 `docs/openapi.yaml`），口径：订单状态 `PAID/SHIPPED/COMPLETED`，按 `paid_at` + Asia/Shanghai 日期闭区间聚合
  - Tests：至少 1 条 admin 403/200 的权限验证
  - Related docs：`docs/openapi.yaml`
  - Evidence：`src/main/java/com/ho/hoecommerce/admin/api/AdminReportingController.java`、`src/main/java/com/ho/hoecommerce/reporting/service/SalesReportService.java`、`src/test/java/com/ho/hoecommerce/reporting/AdminReportingControllerTest.java`

- [x] [Backend][P1] Slice-1：Outbox 邮件（发货后可见）
  - DoD：订单发货后写 `email_outbox` 并由定时任务发送到 MailHog（不新增对外 API；可先保证单实例下不重复发送）
  - Verify：`docker compose up -d` 后 MailHog UI 可看到邮件
  - Related docs：`docs/architecture.md`、`docs/data-model.md`、`docs/quality-gates.md`
  - Evidence：`src/main/java/com/ho/hoecommerce/shipment/service/ShipmentService.java`（enqueue outbox）`src/main/java/com/ho/hoecommerce/notification/job/EmailOutboxScheduler.java`

- [x] [Backend][P0] Admin：后台订单列表（筛选/分页）
  - DoD：实现 `GET /api/v1/admin/orders`，非 admin 403（`AUTH_403_FORBIDDEN`），admin 200（`OK`）
  - Tests：覆盖 admin/非 admin 权限
  - Evidence：`src/main/java/com/ho/hoecommerce/admin/api/AdminOrderController.java`、`src/main/java/com/ho/hoecommerce/admin/service/AdminOrderService.java`、`src/test/java/com/ho/hoecommerce/admin/AdminOrderControllerTest.java`
  - Related docs：`docs/openapi.yaml`、`docs/quality-gates.md`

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
