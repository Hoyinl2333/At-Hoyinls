# 数据模型（核心表/约束/索引）

Schema 以 Flyway 迁移为准：`src/main/resources/db/migration/*`。下面是“日常排查 + 写 SQL”最常用的摘要。

## 建模约定
- 主键：`BIGINT AUTO_INCREMENT`
- 金额：`DECIMAL(18,2)`
- 时间：`created_at/updated_at`（MySQL `DATETIME(3)`；默认时区按 `Asia/Shanghai` 配置）
- 表名：`order` 是关键字，手写 SQL 建议用反引号（`SELECT * FROM \`order\``）

## 核心表（关键字段与约束）

### user
- 字段：`id, email, password_hash, status, nickname, created_at, updated_at`
- 约束：`uk_user_email(email)`

### role / user_role
- `role(code UNIQUE)`
- `user_role(user_id, role_id, UNIQUE(user_id, role_id))`

### product
- 字段：`id, name, price, stock, status, description, image_url, tags_json, version, created_at, updated_at`
- 索引：`idx_product_status(status)`，`idx_product_name(name)`
- 并发写：通过 `version`（乐观锁）或条件更新实现“库存不为负”
- 展示字段：
  - `image_url`：外链 URL（不做上传/存储）
  - `tags_json`：标签数组的 JSON 字符串
- 删除策略：允许硬删除；订单历史依赖 `order_item` 的快照字段保留展示

### cart_item
- 字段：`id, user_id, product_id, quantity, created_at, updated_at`
- 约束：`uk_cart_user_product(user_id, product_id)`
- 索引：`idx_cart_user(user_id)`

### address
- 字段：`id, user_id, receiver_name, receiver_phone, province, city, district, detail, postal_code, is_default, created_at, updated_at`
- 索引：`idx_address_user(user_id)`，`idx_address_user_default(user_id, is_default)`
- 业务约束：同一用户最多 1 个默认地址（由业务写入时保证）

### order / order_item
- `order` 字段：
  - 订单号与状态：`order_no, status`
  - 金额：`total_amount, pay_amount`
  - 幂等：`idempotency_key`（可为空，但不为空时唯一）
  - 地址快照：`address_id + shipping_* + remark`
  - 时间点：`paid_at, shipped_at, completed_at, canceled_at, created_at, updated_at`
- `order` 约束/索引：
  - `uk_order_order_no(order_no)`
  - `uk_order_idempotency_key(idempotency_key)`（允许 NULL）
  - `idx_order_user_status_created(user_id, status, created_at)`
  - `idx_order_status_created(status, created_at)`
- `order_item` 字段：`order_id, product_id, product_name_snapshot, unit_price_snapshot, quantity, line_amount`
- 快照策略：下单时固化商品名称/单价，避免后续改价影响历史订单
- 备注：为支持商品硬删除，`order_item -> product` 的外键已移除；请依赖快照字段展示订单历史

### payment
- 字段：`payment_no, order_id, status, amount, provider, callback_idempotency_key, created_at, updated_at`
- 约束：`uk_payment_order_id(order_id)`（支撑“按订单幂等创建支付单”）
- 幂等：`uk_payment_callback_idempotency_key(callback_idempotency_key)`（允许 NULL）
- 索引：`idx_payment_order(order_id)`

### shipment
- 字段：`shipment_no, order_id, status, carrier, tracking_no, created_at, updated_at`
- 约束：`uk_shipment_order_id(order_id)`（支撑“按订单幂等创建发货单”）
- 索引：`idx_shipment_order(order_id)`

### email_outbox
- 字段：`biz_type, biz_id, to_email, subject, template, payload_json, status, retry_count, last_error, created_at, updated_at`
- 约束：`uk_outbox_biz_subject(biz_type, biz_id, subject)`（同一业务同主题幂等入队）
- 索引：`idx_outbox_status_created(status, created_at)`（批量拉取待发送）

### customer_event
- 字段：`user_id, event_type, product_id, order_no, payment_no, quantity, meta_json, created_at`
- 去重约束（幂等写入）：
  - `uk_customer_event_type_order(event_type, order_no)`
  - `uk_customer_event_type_payment(event_type, payment_no)`
  - 说明：在 MySQL 中 NULL 不参与唯一冲突，因此非订单类事件可留空 `order_no/payment_no`
- 索引：
  - `idx_customer_event_user_created(user_id, created_at, id)`（按用户时间线）
  - `idx_customer_event_type_created(event_type, created_at, id)`（按事件类型）
  - `idx_customer_event_order_no(order_no)`（按订单号快速定位）

## 一致性与幂等落点（对应表约束）
- 创建订单：`order.idempotency_key UNIQUE`
- 创建支付单：`payment.order_id UNIQUE`
- 支付回调：`payment.callback_idempotency_key UNIQUE`
- 发货：`shipment.order_id UNIQUE`
- Outbox：`email_outbox(biz_type, biz_id, subject) UNIQUE`
- 事件采集：`customer_event(event_type, order_no/payment_no) UNIQUE`

## 迁移策略（Flyway）
- 只追加迁移，不修改历史迁移文件
- 课程/演示环境允许“重置环境”作为兜底：`docker compose down -v`
