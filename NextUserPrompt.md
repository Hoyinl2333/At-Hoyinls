# Next Handoff（由 Agent 覆盖更新）

CurrentBranch: main
NextRole: Reviewer
GeneratedAt: 2025-12-22T12:41:00+08:00

## Next USER Prompt
```text
<allow_assumptions>true</allow_assumptions>

背景：发生 merge 事故导致 `frontend-customer/` 与 `frontend-admin/` 在 main 消失；现已从历史提交恢复，并补齐“后端 dev 启动缺表”修复。

P0（必须）
1) 前端目录存在且被 git 跟踪（避免再次“目录消失”）
- 仓库根目录存在：`frontend-customer/`、`frontend-admin/`
- 关键文件示例：`frontend-customer/package.json`、`frontend-admin/package.json`

2) 后端 dev 启动可复现（Flyway 会建表/补表）
- 依赖：`docker compose up -d`
- 启动：`SPRING_PROFILES_ACTIVE=dev ./mvnw spring-boot:run`
- MySQL 验证：
  - `mysql -h 127.0.0.1 -P 3306 -u hoe -phoe -e "USE hoe; SHOW TABLES LIKE 'cart_item'; SELECT version,description,success FROM flyway_schema_history ORDER BY installed_rank;"`

3) 测试基线
- `./mvnw test`

建议合入的恢复提交（一起合入/发布）：
- `1b9acfa` fix(frontend): restore slice-1 apps
- `5754ccf` fix(backend): bootstrap flyway and backfill cart_item
- `2d5252a` docs: update demo steps and gates after recovery
- `bd107ee` chore: update board status for recovery

相关文档/看板：
- `TODO.md`（This Week：事故恢复条目 + MergePending）
- `docs/index.md`（5 分钟演示与缺表处理）
- `docs/quality-gates.md`（环境自检与回归点）
```
