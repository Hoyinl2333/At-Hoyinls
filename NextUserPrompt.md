# Next Handoff（由 Agent 覆盖更新）

CurrentBranch: main
NextRole: Architect
GeneratedAt: 2025-12-22T12:48:30+0800

## Next USER Prompt
```text
<allow_assumptions>true</allow_assumptions>

背景：merge 事故导致前端目录在 main 消失；现已恢复并补齐“dev 启动缺表（cart_item）”修复。Reviewer 已完成 P0 复检，下一位由 Architect 接手推进后续切片与防复发措施（合并由仓库维护者手动进行）。

P0（必须）
1) 防复发：增加“目录存在性”保护（任选其一）
- 方案 A：CI 增加一个最小脚本检查 `frontend-customer/package.json`、`frontend-admin/package.json` 存在（失败则阻止 merge）
- 方案 B：在 `docs/workflow.md` 补“合并策略/冲突处理”约束，明确不得通过错误的 resolve 导致整目录丢失；并要求 Reviewer 在 Gate 时检查 `git ls-files frontend-*`

2) 演示闭环一致性复核（文档 vs UI vs 回归点）
- 确认 `docs/index.md` 的 “5 分钟演示（Slice-1）” 与 `docs/quality-gates.md` 的回归点一致，且前端 UI 文案符合 `docs/ui-guidelines.md`

3) 数据库迁移口径确认（避免再出现 dev 缺表）
- 迁移目录：`src/main/resources/db/migration/`（当前包含 `V3__create_cart_item.sql`）
- 配置：`src/main/resources/application.yaml`（flyway enabled） + `src/main/resources/application-dev.yaml`（baseline-on-migrate）
- 要求：新增表必须有迁移脚本；演示环境允许 `docker compose down -v` 清库重来

Verify（可复检）
- `./mvnw test`
- `docker compose up -d`
- `SPRING_PROFILES_ACTIVE=dev ./mvnw spring-boot:run`
- MySQL：`mysql -h 127.0.0.1 -P 3306 -u hoe -phoe -e "USE hoe; SHOW TABLES LIKE 'cart_item'; SELECT installed_rank,version,description,success FROM flyway_schema_history ORDER BY installed_rank;"`
```
