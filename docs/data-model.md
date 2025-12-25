# 数据模型（核心表/约束/索引）

## 建模约定
- 主键：`bigint`
- 金额：`decimal(18,2)`
- 时间：`created_at/updated_at`（统一时区策略，建议 UTC 或固定为 Asia/Shanghai）
- 状态：`varchar` + 代码枚举约束（更利于迁移与回滚）

## 核心表（关键字段与约束）

### user
- 字段：`id, email, password_hash, status, nickname, created_at, updated_at`
- 约束：`email UNIQUE`
- 索引建议：`uk_user_email(email)`

### role / user_role
- `role(code UNIQUE)`；`user_role(user_id, role_id, UNIQUE(user_id, role_id))`

### product
- 字段：`id, name, price, stock, status, description, image_url, tags_json, version, created_at, updated_at`
- 约束：`stock >= 0`（由代码与更新条件保证）
- 索引建议：`idx_product_status(status)`，`idx_product_name(name)`（或按需全文索引）
- 并发写：通过 `version`（乐观锁）或 `stock >= ?` 的条件更新实现防超卖
- 展示字段：`image_url` 为外链 URL；`tags_json` 存储标签数组（JSON 字符串）

### cart_item
- 字段：`id, user_id, product_id, quantity, created_at, updated_at`
- 约束：`UNIQUE(user_id, product_id)`
- 索引建议：`idx_cart_user(user_id)`

### address
- 字段：`id, user_id, receiver_name, receiver_phone, province, city, district, detail, postal_code, is_default, created_at, updated_at`
- 约束：用户资源，仅本人可读写；默认地址由业务保证“每用户最多 1 个”
- 索引建议：`idx_address_user(user_id)`，`idx_address_user_default(user_id, is_default)`

### order / order_item
- `order` 字段：`id, order_no, user_id, status, total_amount, pay_amount, idempotency_key, address_id, shipping_* 快照, remark, paid_at, shipped_at, completed_at, canceled_at, created_at, updated_at`
  - 约束：`order_no UNIQUE`；`idempotency_key UNIQUE`（允许 NULL）
  - 索引建议：`idx_order_user(user_id, status, created_at)`，`idx_order_status(status, created_at)`
- 订单地址快照：下单时从 `address` 读取并写入 `order.shipping_*`（地址后续修改/删除不影响历史订单展示）
- `order_item` 字段：`id, order_id, product_id, product_name_snapshot, unit_price_snapshot, quantity, line_amount`
  - 索引建议：`idx_order_item_order(order_id)`
- 快照策略：下单时固化商品名称/单价，避免商品改价影响历史订单

### payment
- 字段：`id, payment_no, order_id, status, amount, provider, callback_idempotency_key, created_at, updated_at`
- 约束：`payment_no UNIQUE`；`order_id UNIQUE`（课程建议“一单一次支付”）
- 幂等：`callback_idempotency_key UNIQUE`（允许 NULL）
- 索引建议：`idx_payment_order(order_id)`
- 幂等语义落点（P0）：`order_id UNIQUE` 支撑 `POST /payments` 的“按订单幂等创建支付单”

### shipment
- 字段：`id, shipment_no, order_id, status, carrier, tracking_no, created_at, updated_at`
- 约束：`shipment_no UNIQUE`；`order_id UNIQUE`
- 索引建议：`idx_shipment_order(order_id)`
- 幂等语义落点（P0）：`order_id UNIQUE` 支撑 `POST /admin/orders/{orderNo}/ship` 的“按订单幂等创建发货单”

### email_outbox
- 字段：`id, biz_type, biz_id, to_email, subject, template, payload_json, status, retry_count, last_error, created_at, updated_at`
- 约束：`UNIQUE(biz_type, biz_id, subject)`（避免同一业务重复发同主题邮件）
- 索引建议：`idx_outbox_status(status, created_at)`

### customer_event
- 字段：`id, user_id, event_type, product_id, order_no, payment_no, quantity, meta_json, created_at`
- 约束（去重）：`UNIQUE(event_type, order_no)`、`UNIQUE(event_type, payment_no)`（允许 NULL；用于 `ORDER_CREATED/PAYMENT_CONFIRMED/ORDER_COMPLETED` 幂等）
- 索引建议：`idx_customer_event_user_created(user_id, created_at, id)`，`idx_customer_event_type_created(event_type, created_at, id)`

## 一致性策略（事务边界/幂等/回滚）
- 下单事务：校验购物车与商品 → 扣库存（条件更新/乐观锁）→ 写 `order/order_item` → 清购物车；任一步失败回滚
- 支付回调事务：按 `callback_idempotency_key` 去重 → 校验金额 → 更新 `payment` 与订单 `CREATED->PAID`
- 发货事务：写 `shipment` + 订单 `PAID->SHIPPED`；`shipment.order_id UNIQUE` 保障幂等
- 邮件：主事务只写 Outbox；发送失败可重试，不影响主链路提交

## 迁移策略（建议 Flyway）
- 只追加迁移，不修改历史迁移文件
- 每次迁移需可回滚思路（课程项目允许“重置环境”作为兜底：`docker compose down -v`）

## 关键查询与性能注意点
- 用户订单列表：`user_id + status + created_at` 分页
- 管理端订单筛选：`status + created_at` 主导，`order_no` 精确匹配走唯一索引
- Outbox 消费：按 `status=PENDING` + `created_at` 批量拉取，避免全表扫描
