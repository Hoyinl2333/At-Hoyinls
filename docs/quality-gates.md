# 质量门槛与验收清单（Reviewer）

## 受众
- Reviewer：按 P0/P1 快速验收与打分
- Backend/Frontend：作为 DoD 与回归清单

## P0（必须满足）
1) 闭环可演示（MVP）
- 走通：注册/登录 → 浏览商品 → 加购 → 下单 → 模拟支付成功 → 管理端发货 → 用户看到状态 → MailHog 收到“已发货”邮件 → 报表有数据

2) 可一键启动（至少依赖可一键起）
- 依赖启动：`docker compose up -d`

## 环境自检（必须可复现）
- `docker compose ps` 显示 mysql/mailhog 为 running（mysql 健康检查通过更佳）
- MySQL 可连：`nc -z 127.0.0.1 3306` 或 `mysql -h 127.0.0.1 -P 3306 -u hoe -phoe -e "SELECT 1;"`
- MailHog UI 可打开：`http://localhost:8025`（默认；可在 `.env` 改 `MAIL_WEB_PORT`）
- 文档明确：端口、环境变量（对齐 `docker-compose.yml` / `.env`）、默认账号（管理员）、演示步骤
- 测试基线：Java 21（`pom.xml` 的 `java.version=21`）
- `./mvnw test` 不依赖本机 MySQL（WebMvcTest 为主）；如遇 Mockito/ByteBuddy attach 权限问题，参考 `docs/workflow.md` 的 sandbox/批准说明，并可复检 `src/test/resources/mockito-extensions/org.mockito.plugins.MockMaker`
- `SPRING_PROFILES_ACTIVE=dev ./mvnw spring-boot:run` 启动不应出现 Hibernate schema validate 缺表；若遇 `missing table`（例如 `cart_item`），先确认已拉取最新迁移并重启；课程演示允许 `docker compose down -v` 清库重来

## MVP 回归点（Slice-1，5–10 条，必须可复检）
说明：接口字段以 `docs/openapi.yaml` 为准；以下给最小可复制验证步骤（不要求真的运行）。

前置准备（让回归点 2/5/6/7/8 可复检）：
- 启动服务：`SPRING_PROFILES_ACTIVE=dev ./mvnw spring-boot:run`（端口/默认账号见 `docs/index.md`）
- 注册两个普通用户 A/B：`POST /api/v1/auth/register`（或复用已有账号）
- 登录拿到 token：
  - `POST /api/v1/auth/login` → 保存 `data.accessToken` 为 `TOKEN_A` / `TOKEN_B`
- 准备一笔“用户 A 的订单与支付单”（用于越权/幂等/状态机回归）：
  - 若无可用商品：用管理员先创建一个商品 `POST /api/v1/admin/products`，拿到 `productId`
  - 用户 A：加购 `POST /api/v1/cart/items` → 下单 `POST /api/v1/orders`（带 `Idempotency-Key`）→ 得到 `orderNo`
  - 用户 A：创建支付 `POST /api/v1/payments`（带 `orderNo`）→ 得到 `paymentNo`

1) 401 未登录口径一致
- 行为：未登录访问 `GET /api/v1/me` 返回 401，且响应 envelope 为单层 `{code,message,traceId,data}`
- 验证：`curl -i $BASE_URL/api/v1/me`

2) 403 越权（所有权校验）
- 行为：用户 B 不能访问用户 A 的订单/支付/发货资源，必须 403
- 验证（示例）：拿到用户 A 的 `orderNo` 后，用用户 B 的 token 调用 `GET /api/v1/orders/{orderNo}`，期望 403

3) 下单幂等键要求
- 行为：`POST /api/v1/orders` 缺少 `Idempotency-Key` 必须 400（参数校验失败）
- 验证：`curl -i -H "Authorization: Bearer $TOKEN" -H "Content-Type: application/json" -d '{}' $BASE_URL/api/v1/orders`

4) 下单幂等（同键同意图）
- 行为：同一用户对同一业务意图重复提交同一 `Idempotency-Key`，第二次返回 200 且 `orderNo` 不变（不重复扣库存/不重复建单）
- 验证：连续两次 `POST /api/v1/orders`（同 header），对比响应里的 `data.orderNo`

5) 创建支付幂等（按订单）
- 行为：`POST /api/v1/payments` 首次 201，重复调用返回 200 且 `paymentNo` 不变
- 验证：连续两次对同一 `orderNo` 调用，比较 `data.paymentNo`

6) mock-confirm 红线（授权 + 归属）
- 行为：`POST /api/v1/payments/{paymentNo}/mock-confirm` 必须登录；仅 `ROLE_USER`；且必须所有权校验（用户 A 的 payment 不允许用户 B 确认）
- 验证：用户 B 对用户 A 的 payment 调用 mock-confirm，期望 403

7) 发货幂等（按订单）
- 行为：`POST /api/v1/admin/orders/{orderNo}/ship` 首次 201；重复调用返回 200 且 shipment 不重复创建
- 验证：用 admin token 连续两次调用，比较响应 `data.trackingNo`/`data.orderNo`

8) 状态流转最小闭环
- 行为：订单状态必须按 `CREATED -> PAID -> SHIPPED` 前进；非法跳转返回 409
- 验证：对未支付订单调用发货，期望 409；支付确认后再发货，期望成功

3) 鉴权与权限边界清晰
- `/api/v1/admin/**` 必须 `ROLE_ADMIN`
- 后台订单列表：`GET /api/v1/admin/orders` 非 admin 必须 403（`AUTH_403_FORBIDDEN`），admin 必须 200（`OK`）
- `mock-confirm` 仅 demo/dev profile 且 `app.mock.enabled=true` 启用，prod/默认必须禁用
- 【红线】越权不可支付：用户 A 不能对用户 B 的 payment 调用 `mock-confirm`（必须 403）
- HTTP 状态码口径：401/403/400/409/500 映射与响应 envelope 必须符合 `docs/openapi.yaml`（SoT），并与 `docs/api.md` 摘要一致

4) 数据一致性可验证
- 库存不为负（并发下单测试或至少单测覆盖扣库存逻辑）
- 支付回调幂等（重复调用不重复改状态）
- 订单状态机不可跳转（非法流转返回 `BIZ_ORDER_STATE_INVALID`）
- 支付创建幂等（P0）：重复调用 `POST /payments` 返回同一支付单（200），不重复创建
- 发货幂等（P0）：重复调用 `POST /admin/orders/{orderNo}/ship` 返回同一发货单（200），不重复创建/不重复改状态

5) 自动化测试
- Domain 核心（状态机/幂等/扣库存）单测存在且可运行
- 至少有一条集成测试覆盖关键路径（可分段）：创建订单→支付→发货

## 默认账号（P0：可按文档复现）
- dev 管理员：以 `docs/index.md` 口径为准（账号/密码必须确定且可登录）

## P1（加分项）
- 集成测试使用 Testcontainers(MySQL)，减少 H2 差异风险
- 结构化日志（traceId 贯穿），关键业务事件有日志
- 报表口径清晰且有用例（统计口径以 `docs/openapi.yaml` 的描述为准）
- 文档齐全且一致：接口枚举/错误码与实现对齐
- 安全：无明文密码/密钥提交；配置通过 env 注入

## DoD（Definition of Done）
- 功能完成 + 对应测试通过 + 文档同步更新（API/数据模型/质量门槛）
- 新增表必须有迁移脚本（Flyway 建议）
- 新增枚举/错误码必须同步 `docs/api.md`

## 发布/回滚（课程演示版）
- 发布：构建并启动（依赖 Docker，服务可本地/容器化）
- 回滚：
  - 代码回滚到上一版本
  - 数据回滚：课程场景允许 `docker compose down -v` 重置（需在演示前确认可接受）
