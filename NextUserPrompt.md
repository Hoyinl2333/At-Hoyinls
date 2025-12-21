# Next Handoff（由 Agent 覆盖更新）

CurrentBranch: feat/backend-foundation
NextRole: Architect
GeneratedAt: 2025-12-21T19:24:19+0800

## Next USER Prompt
```text
<allow_assumptions>
true
</allow_assumptions>

目标：在合入 main 前，由 Architect 对 Slice-1（backend foundation）做一次“设计口径复核 + 后续切片准备”，确保 Backend/Frontend 按 docs 开发不返工。

已完成的 Reviewer Gate（证据）
1) 测试稳定性
- JDK25：`java -version` 显示 25.0.1；`./mvnw -DskipTests package` 成功；`./mvnw test` 连续 2 次成功
- Java21 基线：本机 GraalVM 21.0.7 下 `JAVA_HOME=$(/usr/libexec/java_home -v 21) ./mvnw test` 成功
- 冷缓存（Codex CLI/CI 场景）：`HOME=$(mktemp -d) ./mvnw -DskipTests package` + `HOME=$(mktemp -d) ./mvnw test` 成功（需要网络批准）
- 相关说明已落盘：`docs/workflow.md`（冷缓存需要网络；test 可能触发 attach 权限批准）

2) /api/v1/admin/orders 已补齐并有测试
- 实现：`src/main/java/com/ho/hoecommerce/admin/api/AdminOrderController.java` + `src/main/java/com/ho/hoecommerce/admin/service/AdminOrderService.java`
- 契约：`docs/openapi.yaml` 已包含 `GET /api/v1/admin/orders`
- 测试：`src/test/java/com/ho/hoecommerce/admin/AdminOrderControllerTest.java` 覆盖非 admin 403（`AUTH_403_FORBIDDEN`）与 admin 200（`OK`）

你需要做的（Architect 复核点）
P0（必须）
1) 契约 SoT 仍统一：`docs/openapi.yaml` 为唯一 SoT；`docs/api.md` 仅摘要不冲突；`docs/quality-gates.md` 的回归点/红线与 SoT 一致
2) 鉴权/红线口径确认：
   - `/api/v1/admin/**` 必须 `ROLE_ADMIN`
   - `mock-confirm` 仅 dev profile 启用，且必须所有权校验（越权 403）
3) TODO 看板可执行：`TODO.md` 中已将 Slice-1 后端条目全部勾选并附 Evidence；确认下一阶段（前端/联调/演示）拆解是否需要新增条目

P1（建议）
4) Mockito “self-attaching inline-mock-maker” 的 warning 是否需要进一步收敛（当前已不影响 JDK21/JDK25 测试通过；若要彻底消除，需评估 Mockito 配置/依赖策略，避免未来 JDK 变化导致抖动）
5) 运行时对齐：是否推进 `scripts/export-openapi.sh` 的 CI/本地对齐流程（TODO.md Backlog 已有条目）

最小验证（你复核时可复跑）
- `./mvnw -DskipTests package`
- `./mvnw test`
- `HOME=$(mktemp -d) ./mvnw -DskipTests package`（需要网络批准）

合入建议
- 若你确认 P0 无口径冲突，即可允许该分支合入 main；后续转 Frontend 按 SoT 联调并按 `docs/quality-gates.md` 做回归点固化。
```
