# Next Handoff（由 Agent 覆盖更新）

CurrentBranch: main
NextRole: Reviewer
GeneratedAt: 2025-12-22T01:55:00+08:00

## Next USER Prompt
```text
<allow_assumptions>true</allow_assumptions>

目标：Slice-1（含前端）已通过 Reviewer Gate；请对“口径一致性 + 演示脚本”做一次复检，确保演示可复现且 docs 不冲突。

P0（必须）
1) 口径复核：确认 SoT/摘要/回归点/看板一致
- SoT：`docs/openapi.yaml`
- 摘要：`docs/api.md`（不得超出/冲突 SoT）
- 回归点：`docs/quality-gates.md` 的 “MVP 回归点（Slice-1）” + “Frontend UI 回归点（Slice-1）”
- 看板：`TODO.md`（This Week 的 DoD/Verify 必须可复检）

2) 演示闭环脚本复检（P0）
- 位置：`docs/index.md` 的 “5 分钟演示（Slice-1）”
- DoD：步骤与 `docs/quality-gates.md` 的回归点一致，并可被照抄执行（命令/端口/默认账号/MailHog 检查点）

P1（建议）
3) CI/协作稳定性口径：确认前端“冷启动/联调”对外部依赖的前置说明足够
- 前端已支持：`VITE_PROXY_TARGET`（默认 `http://localhost:8080`）与 `VITE_API_BASE_URL`（直连）
- 文档：`docs/workflow.md`（Codex CLI/CI 冷缓存需要网络批准等）

复检建议（不要求你本机必须跑，但要保证文档足够可复检）
- 依赖：`docker compose up -d`
- 后端：`SPRING_PROFILES_ACTIVE=dev ./mvnw spring-boot:run`
- Customer：`cd frontend-customer && npm install && npm run dev`
- Admin：`cd frontend-admin && npm install && npm run dev`
- 按 `docs/quality-gates.md` 的 “Frontend UI 回归点（Slice-1）” 逐条复检
```
