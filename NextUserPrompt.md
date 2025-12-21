# Next Handoff（由 Agent 覆盖更新）

CurrentBranch: feat/backend-foundation
NextRole: Backend
GeneratedAt: 2025-12-22T00:47:29+08:00

## Next USER Prompt
```text
<allow_assumptions>true</allow_assumptions>

目标：进入实现阶段（Slice-1 先跑通完整流程再细化），Backend 直接按 SoT 开发避免返工。

事实来源（强制）
- 契约 SoT：docs/openapi.yaml（任何字段/路径/状态码变更先改这里）
- 摘要（可选）：docs/api.md（不得与 SoT 冲突）
- 回归点：docs/quality-gates.md 的 “MVP 回归点（Slice-1）”
- 看板：TODO.md（This Week 的任务粒度与 DoD）

Slice-1 边界与依赖顺序（按 docs/architecture.md）
1) Catalog：顾客端商品分页/详情；管理端商品 CRUD
2) Cart：加购/改数/删/查
3) Order：从购物车下单（Idempotency-Key 必填）+ 我的订单列表/详情 + 取消
4) Payment：创建支付按订单幂等（201/200）+ mock-confirm（dev-only + 红线）
5) Shipment：后台发货按订单幂等（201/200）+ 用户查发货（所有权校验）
6) Outbox：发货后写 email_outbox + 定时发到 MailHog（不新增对外 API）
7) Reporting：销售统计（口径见 docs/openapi.yaml：PAID/SHIPPED/COMPLETED；按 paid_at；Asia/Shanghai 日期闭区间）

必须满足的回归点（对照 docs/quality-gates.md / MVP 回归点 Slice-1）
- 401：未登录 GET /api/v1/me 返回 401 且响应 envelope 单层一致
- 403：所有权校验（用户 B 不能读用户 A 的 order/payment/shipment）
- 400：POST /api/v1/orders 缺 Idempotency-Key 必须 400
- 幂等：POST /api/v1/orders 同键同意图 201/200 且 orderNo 不变
- 幂等：POST /api/v1/payments 首次 201，重复 200 且 paymentNo 不变
- 红线：mock-confirm 必须登录 + 仅 ROLE_USER + 所有权校验；越权必须 403；非 dev 环境建议 404
- 幂等：POST /api/v1/admin/orders/{orderNo}/ship 首次 201，重复 200
- 状态机：未支付发货必须 409；支付确认后发货成功

验证
- ./mvnw test（在 Codex CLI/sandbox 下可能需要一次批准权限，见 docs/workflow.md）
- 可选联调：docker compose up -d；SPRING_PROFILES_ACTIVE=dev ./mvnw spring-boot:run；按回归点用 curl/前端联调复检

协作要求
- 每完成一个 This Week 任务：更新 TODO.md（勾选 + 证据：测试类/关键文件/可复检命令）
- 若发现契约需要调整：先改 docs/openapi.yaml，再同步 docs/api.md 与 docs/quality-gates.md（最小改动集）
```
