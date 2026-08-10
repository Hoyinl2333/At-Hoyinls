# 架构说明（At Hoyinl's）

这不是“论文式”架构文档，重点是把边界、约定和容易踩坑的地方说清楚，方便你调试与扩展。

## 技术栈与部署形态
- 前端：Vue 3 + Vite + TypeScript + Pinia + Element Plus（Customer / Admin 两个工程）
- 后端：Spring Boot + Spring Security（JWT）+ Spring Data JPA + Flyway
- 数据库：MySQL 8
- 邮件：Outbox + 定时任务重试（不引入 MQ）
- 反向代理：Nginx（同域转发 `/api`，并为 SPA 提供 history fallback）

## API 约定（务必知道）
- 统一响应包裹：所有 JSON 响应都会被包装成 `{ code, message, traceId, data }`（详见 `docs/openapi.yaml`）。
- TraceId：
  - 服务端会给每个请求生成 `X-Trace-Id`，写进响应 header，同时回显到 body 的 `traceId` 字段。
  - 你也可以在请求里自带 `X-Trace-Id`，服务端会原样回传，排查日志会省很多时间。
- OpenAPI：`docs/openapi.yaml` 是接口契约的权威来源；需要和运行时对齐时可执行 `scripts/export-openapi.sh` 导出运行时 OpenAPI 做比对。

## 模块边界（后端）
- auth：注册/登录、JWT、角色
- catalog：商品浏览（Customer）与商品管理（Admin）
- cart：购物车
- address：收货地址（含默认地址）
- order：下单与订单状态机（交易核心）
- payment：支付单；dev 提供 `mock-confirm` 便于本地闭环
- shipment：发货单；管理端发货驱动订单进入 `SHIPPED`
- notification：邮件 Outbox 入队、发送与重试
- customer：客户旅程事件（customer event）采集与管理端查询
- reporting：销售统计（按支付时间聚合）
- admin：路由前缀与权限边界（`/api/v1/admin/**`）；业务逻辑仍在各模块 service 中

## 鉴权与角色（RBAC）
- JWT 无状态鉴权：`Authorization: Bearer <token>`
- 登录接口会返回 `roles` 数组（字符串），它与 JWT 的 `roles` claim 保持一致，前端据此做菜单与路由守卫。
- 角色一览：
  - `ROLE_USER`：Customer 端（购物车/下单/查询等）
  - `ROLE_ADMIN`：管理端全权限（超集角色）
  - 子角色（用于验证 RBAC 边界）：
    - `ROLE_STAFF_CATALOG`：商品管理
    - `ROLE_STAFF_ORDER`：订单/发货
    - `ROLE_STAFF_MARKETING`：示例角色（当前不绑定具体接口）
    - `ROLE_ANALYST`：报表与客户事件只读
- 权限口径：管理端接口在 `docs/openapi.yaml` 用 `x-roles` 标注允许访问的角色集合；`ROLE_ADMIN` 视为对所有 `x-roles` 放行。

## 订单状态机（强约束）
- `CREATED` → `PAID` → `SHIPPED` → `COMPLETED`
- 终态：`CANCELED`（用户取消）
- 禁止：终态回退；跨状态跳转（例如 `CREATED` 直接到 `SHIPPED`）
- 取消、支付确认、发货、确认收货在写事务中悲观锁定订单行，串行化同一订单的并发状态转换。
- 下单扣减与取消回补都按 `productId` 升序更新商品行，降低多订单同时操作多商品时的反序锁死锁风险。
- 只有订单所有者可以取消 `CREATED` 订单；取消事务按 `order_item` 快照原子回补商品库存，然后落 `CANCELED`。任一商品回补失败会回滚整个事务。
- 已支付及后续状态禁止取消和库存回补；重复或并发取消只有取得锁且仍看到 `CREATED` 的请求能执行一次回补。

## 幂等语义（避免“多点一次就多扣一次”）
- 创建订单：要求 `Idempotency-Key`；落库唯一约束，重复提交返回同一订单（首次 201，重复 200）。
- 创建支付单：按订单幂等（`payment.order_id UNIQUE`），重复创建返回同一 payment。
- 模拟支付确认：只在 `dev` 且 `app.mock.enabled=true` 时开启；重复确认不重复改状态。
- 发货：按订单幂等（`shipment.order_id UNIQUE`），重复发货返回已存在 shipment。
- 取消订单：以订单状态转换为幂等边界；首次取消回补库存，后续请求返回状态冲突且不再回补。
- 确认收货：已是 `COMPLETED` 时直接返回，不重复写状态、客户事件或通知。

## 邮件（Outbox）
- 主链路只写 `email_outbox`，实际发送由定时任务批量消费；发送失败会重试，超过次数标记为 `FAILED`。
- Outbox 入队以 `(biz_type, biz_id, subject)` 做幂等：同一业务、同一主题不会重复插入。
- 支付成功、发货、确认收货分别在对应状态转换事务内写入 `PAYMENT_SUCCEEDED`、`ORDER_SHIPPED`、`ORDER_COMPLETED`；事务回滚时通知也不会残留。
- 重复支付确认、发货或确认收货不重复入队；通知发送仍由 Outbox 异步处理。

## 客户旅程事件（Customer Journey Analytics）
事件采集由后端自动记录，不要求前端显式埋点；写库为 best-effort（失败不阻塞主流程）。当前覆盖：
- `PRODUCT_VIEW`：访问商品详情（登录用户）
- `ADD_TO_CART`：加购/改数量
- `ORDER_CREATED`：创建订单（按 `orderNo` 去重）
- `PAYMENT_CONFIRMED`：mock-confirm（按 `paymentNo` 去重）
- `ORDER_COMPLETED`：确认收货（按 `orderNo` 去重）

## 扩展点与限制
- 图片只支持外链 `imageUrl`，不做上传/存储。
- payment/shipment 当前为 mock 实现；替换为真实渠道时，保持接口语义与幂等语义不变即可。
