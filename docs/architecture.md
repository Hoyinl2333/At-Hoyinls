# 架构说明（HoECommerce）

## 受众
- Backend：模块边界、事务/幂等/状态机的落点与约束
- Frontend：鉴权方式、角色权限边界、关键状态流（订单/支付/发货）
- Reviewer：闭环是否可演示、取舍是否清楚、是否具备可验证点

## 背景与目标
- 课程演示优先：稳定跑通闭环（下单→模拟支付→发货→邮件→报表）
- 支付/发货/邮件可模拟，但必须可替换（接口隔离，避免强耦合）

## 推荐架构（前后端分离 + JWT）
- 前端：Vue 3 + Vite + TypeScript + Pinia + Element Plus
- 后端：Spring Boot（分层 + 模块化），REST API（`/api/v1`），OpenAPI/Swagger 生成文档
- 数据：MySQL + 迁移工具（Flyway），保证 schema 可复现
- 异步：不引入 MQ，采用 Outbox（`email_outbox`）+ 定时任务发送邮件，确保主交易稳定

## 模块边界（后端）
- auth：注册/登录/JWT/角色
- catalog：商品查询与管理
- cart：购物车
- order：下单与状态机（交易核心）
- payment（mock）：支付单与回调幂等，驱动订单到 PAID
- shipment（mock）：发货单，驱动订单到 SHIPPED
- notification：Outbox 邮件发送与重试
- reporting：销售统计聚合
- admin：权限边界与路由前缀（`/api/v1/admin/**`），不承载业务逻辑

## Slice-1（先跑通完整流程）边界与依赖顺序
说明：Slice-1 以“先跑通闭环”为目标，接口契约以 `docs/openapi.yaml` 为准。

1) Catalog：顾客端商品查询 + 管理端商品 CRUD（仅依赖 auth 的管理员鉴权）
2) Cart：加购/改数/删/查（依赖 Auth + Catalog）
3) Order：从购物车下单 + 幂等 + 查询 + 取消（依赖 Cart + Catalog + 库存扣减策略）
4) Payment（mock）：创建支付幂等 + mock-confirm（dev-only + 红线：所有权校验）（依赖 Order）
5) Shipment（mock）：管理端发货幂等 + 用户查发货（依赖 Payment）
6) Notification（Outbox）：发货后写 outbox + 定时发送到 MailHog（依赖 Shipment；不增加对外 API）
7) Reporting：最小销售统计（依赖 Order/Payment；口径见 `docs/openapi.yaml`）

## 分层与职责（Backend）
- Controller：参数校验、鉴权、DTO 组装
- Application Service：事务边界、编排调用、幂等控制
- Domain：订单状态机与业务规则（尽量纯逻辑，便于单测）
- Infrastructure：Repository、外部 Client（邮件/支付/发货的实现）

## 鉴权与权限模型
- JWT 无状态鉴权：`Authorization: Bearer <token>`
- 角色：
  - `ROLE_USER`：顾客端 API（购物车/下单/支付/查询）
  - `ROLE_ADMIN`：管理端 API（商品管理/订单管理/发货/报表）
- 管理员来源：初始化种子数据（不开放注册），避免权限绕过

## 订单状态机（强约束）
- OrderStatus：`CREATED` → `PAID` → `SHIPPED` → `COMPLETED`
- 终态：`CANCELED`（用户取消）
- 说明：本期不实现 `CLOSED`（超时关闭/后台关闭），需要时再扩展状态与字段
- 合法流转：
  - `CREATED -> PAID | CANCELED`
  - `PAID -> SHIPPED`
  - `SHIPPED -> COMPLETED`
- 禁止：终态回退；跨状态跳转（如 `CREATED` 直接 `SHIPPED`）

## 幂等与事务边界（必须落地）
- 创建订单：要求 `Idempotency-Key`，落库 `order.idempotency_key UNIQUE`，重复请求返回同一订单
- 支付回调：`payment.callback_idempotency_key UNIQUE`，重复回调不重复改订单
- 发货：`shipment.order_id UNIQUE`，重复发货请求返回已存在 shipment

### 事务边界建议（可验证）
- `createOrder()`：校验 → 扣库存 → 写订单与明细 → 清购物车（单事务）
- `confirmPayment()`：校验金额 → 更新 payment → 订单 `CREATED->PAID`（单事务）
- `shipOrder()`：写 shipment → 订单 `PAID->SHIPPED`（单事务）
- 发邮件：不在上述事务内直接发送；只写 `email_outbox`，异步消费

## 关键 ADR（决策记录）
1) 前后端分离 + JWT：便于两端独立迭代与容器化部署
2) Outbox 处理邮件：避免“事务成功但邮件失败”的一致性问题
3) 库存条件更新/乐观锁：课程范围内实现防超卖且易测
4) 幂等通过唯一约束落库：最可验证、最少依赖的实现方式
5) 报表先用 SQL 聚合：避免过早引入预聚合与消息队列
6) OpenAPI 契约以 `docs/openapi.yaml` 为 SoT：契约先行；运行时 `/v3/api-docs.yaml` 仅用于对齐检查（可导出为 `docs/openapi.runtime.yaml` 对比）
