# TODO（跨 Agent 共享）

本文件是 Architect/Backend/Frontend/Reviewer 的共享事实来源与任务看板（契约优先：`docs/openapi.yaml`）。

## Status（每次交接必须更新）
- CurrentBranch: feat/demo-prd
- NextRole: Reviewer
- LastUpdated: 2025-12-23
- ContractSoT: `docs/openapi.yaml`
- Verification (latest):
  - `java -version`
  - `./mvnw -DskipTests package`
  - `./mvnw test`
  - `ruby -ryaml -e 'YAML.load_file("docs/openapi.yaml"); puts "ok"'`

## This Week
- [x] [Backend][P0] S1 Address（CRUD + set default + 所有权）
  - DoD：实现 `/api/v1/addresses*`；未登录 401；越权 403；设默认幂等 200
  - Evidence：`src/main/java/com/ho/hoecommerce/address/api/AddressController.java`、`src/main/java/com/ho/hoecommerce/address/service/AddressService.java`、`src/test/java/com/ho/hoecommerce/address/AddressControllerTest.java`

- [x] [Backend][P0] S1 下单带地址（addressId 必填 + 订单地址快照）
  - DoD：`POST /api/v1/orders` body 必须 `addressId`；`GET /api/v1/orders/{orderNo}` 返回 `shippingAddress` 快照
  - Evidence：`src/main/java/com/ho/hoecommerce/order/api/dto/CreateOrderRequest.java`、`src/main/java/com/ho/hoecommerce/order/entity/OrderEntity.java`、`src/main/java/com/ho/hoecommerce/order/service/OrderService.java`、`src/main/resources/db/migration/V4__address_and_order_shipping_snapshot.sql`

- [x] [Backend][P0] S2 confirm-receipt + 时间线字段
  - DoD：`POST /api/v1/orders/{orderNo}/confirm-receipt` 仅 `SHIPPED -> COMPLETED` 且幂等；订单 DTO 返回 `paidAt/shippedAt/completedAt/canceledAt`
  - Evidence：`src/main/java/com/ho/hoecommerce/order/api/OrderController.java`、`src/main/java/com/ho/hoecommerce/order/api/dto/OrderSummary.java`、`src/main/java/com/ho/hoecommerce/order/api/dto/OrderDetail.java`

- [x] [Backend][P0] S3 RBAC 子角色（按 OpenAPI x-roles）
  - DoD：商品/订单/报表分别允许对应子角色；新增 roles/users/assign APIs；prod 默认不 seed
  - Evidence：`src/main/java/com/ho/hoecommerce/config/SecurityConfig.java`、`src/main/java/com/ho/hoecommerce/admin/api/AdminRbacController.java`、`src/main/java/com/ho/hoecommerce/admin/service/AdminRbacService.java`、`src/test/java/com/ho/hoecommerce/admin/AdminRbacControllerTest.java`、`docs/configuration.md`

## Backlog
- [ ] [Docs][P1] 补齐文档更新规范（`docs/doc-update-policy.md`）或在本看板明确替代规则
