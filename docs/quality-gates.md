# 质量门槛与验收清单（P0/P1）

接口与字段以 `docs/openapi.yaml` 为准；基础运行/冒烟步骤可参考 `docs/testing.md`。

## P0（必须满足）
1) 可构建与可测
- Java 基线：21（`pom.xml` 的 `java.version=21`）
- `./mvnw -DskipTests package` 成功
- `./mvnw test` 成功（不依赖本机 MySQL；WebMvcTest 为主）

2) 安全边界（prod 默认安全）
- 默认/`prod`：必须禁用 mock 能力；必须禁用自动 seed（见 `docs/configuration.md`）
- `dev/demo`：允许 seed 与 mock（用于演示闭环）

3) RBAC（S3）
- 管理端接口按 `docs/openapi.yaml` 的 `x-roles` 鉴权；`ROLE_ADMIN` 为超集
- 子角色越权访问返回 403（`AUTH_403_FORBIDDEN`）

4) 订单状态机一致（S2）
- `CREATED -> PAID -> SHIPPED -> COMPLETED`
- `CREATED -> CANCELED`
- 非法流转返回 409（`BIZ_ORDER_STATE_INVALID`）

## 最小回归点（S1–S3）
1) Address（S1）
- 未登录访问 `GET /api/v1/addresses` 返回 401
- 所有权：用户 A 不能修改/删除用户 B 的地址（403）
- `POST /api/v1/addresses/{id}/default` 幂等（重复调用 200）

2) 下单带地址快照（S1）
- `POST /api/v1/orders` body 必须包含 `addressId`
- `GET /api/v1/orders/{orderNo}` 返回 `shippingAddress` 快照（地址后续修改不影响历史订单）

3) 确认收货（S2）
- `POST /api/v1/orders/{orderNo}/confirm-receipt` 仅 `SHIPPED` 可确认并进入 `COMPLETED`
- 对已 `COMPLETED` 重复调用返回 200（幂等）

4) RBAC 子角色（S3）
- `ROLE_STAFF_CATALOG`：允许 `/api/v1/admin/products*`，禁止 `/api/v1/admin/orders*`
- `ROLE_STAFF_ORDER`：允许 `/api/v1/admin/orders*`，禁止 `/api/v1/admin/products*`
- `ROLE_ANALYST`：允许 `/api/v1/admin/reports/sales`

