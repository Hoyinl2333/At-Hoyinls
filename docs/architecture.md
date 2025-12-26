# 架构说明（HoECommerce）

## 目标
- 跑通闭环（下单→模拟支付→发货→邮件→报表）
- 支付/发货可模拟但可替换

## 架构（前后端分离 + JWT）
- 前端：Vue 3 + Vite + TypeScript + Pinia + Element Plus
- 后端：Spring Boot（分层 + 模块化），REST API（`/api/v1`），OpenAPI/Swagger 生成文档
- 数据：MySQL + 迁移工具（Flyway），保证 schema 可复现
- 异步：不引入 MQ；邮件采用 Outbox（异步发送/可重试），主交易链路只负责“记录待发送事件”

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

## 分层与职责（Backend）
- Controller：参数校验、鉴权、DTO 组装
- Application Service：事务边界、编排调用、幂等控制
- Domain：订单状态机与业务规则（尽量纯逻辑，便于单测）
- Infrastructure：Repository、外部 Client（邮件/支付/发货的实现）

## 鉴权与权限模型
- JWT 无状态鉴权：`Authorization: Bearer <token>`
- 角色：
  - `ROLE_USER`：顾客端 API（购物车/下单/支付/查询）
  - `ROLE_ADMIN`：管理端全权限（超集角色）
  - 子角色（用于演示 RBAC 边界）：
    - `ROLE_STAFF_CATALOG`：商品管理
    - `ROLE_STAFF_ORDER`：订单/发货
    - `ROLE_ANALYST`：报表只读
- 管理员来源：初始化种子数据（不开放注册），避免权限绕过
- 契约口径：
  - 管理端接口在 `docs/openapi.yaml` 中使用 `x-roles` 标注“允许访问的角色集合”；拥有 `ROLE_ADMIN` 视为允许访问所有 `x-roles` 标注的接口
  - 登录接口返回的 `roles` 数组（见 `POST /api/v1/auth/login`）应与 JWT 的 roles claim 保持一致，供前端菜单/路由守卫使用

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
6) OpenAPI 契约以 `docs/openapi.yaml` 为权威来源：前后端以契约对齐，避免口头约定漂移

## 扩展点
- payment/shipment：替换 mock 实现时保持接口语义与幂等语义不变
- notification：邮件始终走 Outbox（主事务只写 outbox，异步发送/重试）
