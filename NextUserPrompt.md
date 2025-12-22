# Next Handoff（由 Agent 覆盖更新）

CurrentBranch: main
NextRole: Architect
GeneratedAt: 2025-12-22T20:45:00+0800

## Next USER Prompt
```text
<allow_assumptions>true</allow_assumptions>

目标：做“公开 GitHub + 云服务器部署”前的文档与仓库公开面整理（不改业务代码，优先文档与忽略/模板），产出一个可合并到 main 的 docs-only PR。

P0（必须）
1) 公开仓库清理（避免把内部 prompt/评审交接物发布到 GitHub）
- Evidence（当前存在且被跟踪）：`docs/prompt/*.prompt.md`、`NextUserPrompt.md`
- DoD：
  - 从公开仓库移除 `docs/prompt/`（或迁移到仓库外/私有仓库；至少不出现在 public main）
  - `NextUserPrompt.md` 不应作为 public 交接物：改为 `NextUserPrompt.template.md`（可公开模板）+ `.gitignore` 忽略本机生成的 `NextUserPrompt.md`
  - 修复文档断链：`docs/index.md` 当前引用 `docs/my_docs/prompt_engineering.md`，但 `docs/my_docs` 被忽略；公开版应移除该链接或提供公开替代文档

2) 部署前文档最小集（公开 README + 部署文档）
- DoD：
  - 新增根目录 `README.md`：项目介绍、架构入口（指向 `docs/index.md`）、本地启动（compose + dev run）、回归点（指向 `docs/quality-gates.md`）、SoT（`docs/openapi.yaml`）
  - 新增 `docs/deploy-vps.md`（或同等命名）：云服务器部署最小步骤
    - 建议路径：前端 `npm ci && npm run build` 产物由 Nginx 静态托管；Nginx 反代 `/api/` 到后端，避免 CORS
    - 后端：Java 21 运行（或容器化），`SPRING_PROFILES_ACTIVE`、`JWT_SECRET`、MySQL 连接、邮件（生产不使用 MailHog）写清楚
    - 明确“不要提交任何 .env / 真实密钥 / 服务器地址到 GitHub”，提供 `.env.example`

P1（可选）
- 增补一个“部署前检查清单”小节：端口/环境变量/数据库迁移/Flyway/健康检查/回滚（课程场景可 `docker compose down -v`）

Verify（最小复检）
- `./mvnw test`
- `docker compose up -d`
- `SPRING_PROFILES_ACTIVE=dev ./mvnw spring-boot:run`
- （文档复检）新同学按 `README.md` + `docs/deploy-vps.md` 能从 0 跑起来（不依赖内部 prompt 文件）

TODO.md
- 把上述 P0 任务写入 `TODO.md` 的 This Week（粒度 0.5–2 天 + DoD + 关联 docs），并把 Status 的 NextRole 更新为 Architect。
```
