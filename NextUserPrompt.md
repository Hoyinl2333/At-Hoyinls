# Next Handoff（由 Agent 覆盖更新）

CurrentBranch: feat/backend-foundation
NextRole: Frontend
GeneratedAt: 2025-12-22T01:03:00+08:00

## Next USER Prompt
```text
<allow_assumptions>true</allow_assumptions>

目标：Slice-1 后端已具备接口雏形/基础能力，进入前端联调与演示闭环（Customer + Admin），按 SoT 开发避免返工。

事实来源（强制）
- 契约 SoT：docs/openapi.yaml（任何字段/路径/状态码变更先改这里）
- 摘要（可选）：docs/api.md（不得与 SoT 冲突）
- 回归点：docs/quality-gates.md 的 “MVP 回归点（Slice-1）”
- 看板：TODO.md（This Week 的任务粒度与 DoD）

联调范围（以 docs/openapi.yaml 为准）
- Customer：注册/登录 → 商品列表/详情 → 购物车 → 下单（Idempotency-Key）→ 支付（mock-confirm）→ 订单/发货查询
- Admin：商品管理 → 订单列表 → 发货（幂等）→ 销售报表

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
- 后端：./mvnw test（在 Codex CLI/sandbox 下可能需要一次批准权限，见 docs/workflow.md）
- 联调：docker compose up -d；SPRING_PROFILES_ACTIVE=dev ./mvnw spring-boot:run；前端按回归点逐条复检
- 邮件：MailHog UI（默认 http://localhost:8025）可看到发货邮件（若 Outbox 已落地）

协作要求
- 若发现契约需要调整：先改 docs/openapi.yaml，再同步 docs/api.md 与 docs/quality-gates.md（最小改动集）
```
