# 测试与验证

本项目同时提供自动化测试（后端）与可复制的冒烟验证步骤（UI / API）。接口与字段以 `docs/openapi.yaml` 为准。

## 自动化测试（后端）
- 环境：Java 21
- 运行：`./mvnw test`

## 冒烟验证（UI）
按仓库根目录 `README.md` 的 “5 分钟演示（本地）” 执行，目标是验证整条用户路径可跑通：
注册/登录 → 浏览商品 → 加购 → 下单 → 模拟支付确认 → 管理端发货 → 邮件可查看 → 报表有数据

customer-journey-analytics 额外验证点：
- Customer：商品列表展示图片/标签；列表“加入购物车”主 CTA 可用
- Customer：点击邮件/浏览器直达 `/orders/{orderNo}`：未登录跳转登录并回跳；订单不存在显示“订单未找到”并可回商品页
- Customer：订单状态为 `SHIPPED` 时可“确认收货”，并刷新为 `COMPLETED`
- Admin：客户管理 → 客户详情 → 事件流水包含 `PRODUCT_VIEW/ADD_TO_CART/ORDER_CREATED/PAYMENT_CONFIRMED/ORDER_COMPLETED`（支持筛选与分页）

## 冒烟验证（API，可选）
准备：
- `BASE_URL=http://localhost:8080`
- 通过 `POST /api/v1/auth/login` 获取 `TOKEN_USER`（普通用户）与 `TOKEN_ADMIN`（管理员）

建议验证点（最小集）：
1) 未登录访问个人信息返回 `401`：`GET /api/v1/me`
2) 普通用户访问管理接口返回 `403`：`GET /api/v1/admin/orders`
3) 下单：`POST /api/v1/orders`（需要 `Idempotency-Key`），重复调用返回同一订单
4) 创建支付：`POST /api/v1/payments`，重复调用返回同一支付单
5) 模拟支付确认：`POST /api/v1/payments/{paymentNo}/mock-confirm`（仅 `demo`/`dev` 启用）
6) 发货：`POST /api/v1/admin/orders/{orderNo}/ship`，重复调用返回同一发货单

## 常见问题
