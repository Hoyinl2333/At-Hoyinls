# API 契约（关键接口草案）

## 受众
- Frontend：路径/方法/鉴权/分页/枚举/错误码/幂等规则
- Backend：契约稳定性、状态机与幂等落库字段
- Reviewer：闭环覆盖与安全边界（Admin/Mock 接口）

## 覆盖范围与权威来源（P1）
- 权威契约（SoT）：`docs/openapi.yaml`
- 运行时对齐（验证）：`/v3/api-docs.yaml`（可导出为 `docs/openapi.runtime.yaml` 做差异对比）
- 本文件定位：人类友好摘要（不得与 `docs/openapi.yaml` 冲突；不重复列出所有字段）

## 基本约定
- Base URL：`/api/v1`
- 鉴权：`Authorization: Bearer <token>`
- 分页：`page`（从 1 开始）, `size`（默认 20）, `sort=field,asc|desc`
- 幂等：
  - `POST /orders` 必须带 `Idempotency-Key`（推荐 UUID）
  - `POST /payments`、`POST /admin/orders/{orderNo}/ship` 必须具备幂等语义（见接口说明）

## 统一响应（P0：必须全局一致）
所有接口（成功/失败）都返回同一 Response Envelope：
`{ "code": "OK|BIZ_xxx|AUTH_xxx|SYS_xxx", "message": "...", "traceId": "...", "data": ... }`

示例（成功）：
`{ "code":"OK", "message":"ok", "traceId":"...", "data": { "id": 1 } }`

示例（失败）：
`{ "code":"AUTH_401_UNAUTHORIZED", "message":"unauthorized", "traceId":"...", "data": null }`

## HTTP 状态码口径（P0）
- `200 OK`：查询/更新成功；或“幂等重复调用返回已存在资源”
- `201 Created`：首次创建成功
- `400 Bad Request`：参数校验失败/格式错误
- `401 Unauthorized`：未登录/Token 无效或过期
- `403 Forbidden`：无权限；或所有权校验失败（访问不属于自己的资源）
- `409 Conflict`：业务冲突（库存不足、订单状态不允许操作、幂等语义冲突）
- `404 Not Found`：资源不存在（按接口定义）
- `500 Internal Server Error`：未预期异常（返回 `SYS_INTERNAL_ERROR` + traceId）

## 状态枚举
- OrderStatus：`CREATED | PAID | SHIPPED | COMPLETED | CANCELED`
- PaymentStatus：`INIT | SUCCESS | FAILED`
- ShipmentStatus：`CREATED | SHIPPED`
说明：本期不实现 `CLOSED`（超时关闭/后台关闭），需要时再扩展枚举/迁移/报表口径。

## 错误码（示例）
- `AUTH_401_UNAUTHORIZED`：未登录/Token 无效
- `AUTH_403_FORBIDDEN`：无权限/越权访问/所有权校验失败
- `BIZ_VALIDATION_FAILED`：请求参数不合法（400）
- `BIZ_NOT_FOUND`：资源不存在（404）
- `BIZ_STOCK_NOT_ENOUGH`：库存不足（409）
- `BIZ_ORDER_STATE_INVALID`：订单状态不允许该操作（409）
- `BIZ_IDEMPOTENCY_CONFLICT`：幂等意图冲突（409，可选严格模式）
- `SYS_INTERNAL_ERROR`：系统异常（500，需带 traceId）

## 所有权校验（P0）
- 顾客端资源（order/payment/shipment）必须归属当前登录用户：不归属则返回 403（`AUTH_403_FORBIDDEN`）
- 管理端资源统一要求 `ROLE_ADMIN`

## 关键接口（草案）

### Auth（匿名/登录态）
- `POST /auth/register`（匿名，201）
  - req：`{ "email": "...", "password": "...", "nickname": "..." }`
- `POST /auth/login`（匿名，200）
  - req：`{ "email": "...", "password": "..." }`
  - data：`{ "accessToken": "...", "expiresIn": 3600, "roles": ["ROLE_USER"] }`
- `GET /me`（User/Admin，200）

### Catalog（匿名）
- `GET /products`（200）query：`page,size,q,sort`
  - data：`{ "items":[...], "page":1, "size":20, "total":100 }`
- `GET /products/{id}`（200）

### Cart（User）
- `GET /cart`（200）
- `POST /cart/items`（201）req：`{ "productId": 1, "quantity": 2 }`
- `PUT /cart/items/{productId}`（200）req：`{ "quantity": 3 }`
- `DELETE /cart/items/{productId}`（200）

### Order（User）
- `POST /orders`（201/200，需 `Idempotency-Key`）
  - 语义：同一用户在相同业务意图下重复提交同一 `Idempotency-Key`，返回同一订单（不重复扣库存/不重复建单）
  - data：`{ "orderNo":"...", "status":"CREATED", "payAmount": 19.98 }`
- `GET /orders`（200）query：`page,size,status`
- `GET /orders/{orderNo}`（200）
- `POST /orders/{orderNo}/cancel`（200，仅 `CREATED`；否则 409）

### Payment（User）
- `POST /payments`（201/200，P0：幂等）
  - req：`{ "orderNo":"..." }`
  - 幂等语义：
    - 若该订单尚无支付单：创建并返回（201）
    - 若该订单已存在支付单：返回已存在支付单（200），不重复创建/不改变状态
  - 约束：
    - 订单必须属于当前用户，否则 403
    - 订单必须为 `CREATED`，否则 409（`BIZ_ORDER_STATE_INVALID`）
  - data：`{ "paymentNo":"...", "status":"INIT" }`
- `GET /payments/{paymentNo}`（200，需所有权校验）

#### 模拟支付确认（demo/dev-only，P0 红线）
- `POST /payments/{paymentNo}/mock-confirm`（200，仅 demo/dev profile 且 `app.mock.enabled=true`）
  - demo/dev-only 策略：仅在 demo/dev profile 暴露；prod/默认环境必须禁用（建议直接不注册路由 → 404）
  - 鉴权：必须登录
  - 角色限制：仅 `ROLE_USER`（不允许匿名；不允许 Admin 代付以避免越权口径混乱）
  - 所有权校验：`paymentNo` 对应订单必须属于当前用户；否则 403
  - 幂等语义：
    - 若支付未成功：将 payment 标记为 `SUCCESS`，并驱动订单 `CREATED -> PAID`
    - 若已成功：返回当前 payment 状态（不重复改订单状态）
  - 状态冲突：若订单不在 `CREATED`（例如已取消）：409（`BIZ_ORDER_STATE_INVALID`）
  - 审计：必须记录操作者、paymentNo、orderNo、traceId

### Shipment（User）
- `GET /shipments/{orderNo}`（200，需所有权校验）

### Admin（Admin）
- 商品：
  - `GET /admin/products`（200）/ `POST /admin/products`（201）/ `PUT /admin/products/{id}`（200）/ `DELETE /admin/products/{id}`（200）
- 订单：
  - `GET /admin/orders`（200）query：`status,orderNo,userEmail,from,to`
  - `POST /admin/orders/{orderNo}/ship`（201/200，P0：幂等）
    - 首次发货：创建 shipment，订单 `PAID -> SHIPPED`（201）
    - 重复调用：返回已存在 shipment（200），不重复创建/不重复变更订单
    - 若订单不在 `PAID`：409（`BIZ_ORDER_STATE_INVALID`）
- 报表：
  - `GET /admin/reports/sales`（200）query：`from,to,groupBy=day,topN=10`
    - 口径：仅统计订单状态为 `PAID/SHIPPED/COMPLETED`；按 `paid_at` 分组；`from/to` 为 Asia/Shanghai 的日期闭区间
