# Next Handoff（由 Agent 覆盖更新）

CurrentBranch: main
NextRole: Architect
GeneratedAt: 2025-12-22T20:52:00+0800

## Next USER Prompt
```text
<allow_assumptions>true</allow_assumptions>

目标：为课程作业做“可部署版本（VPS/Docker）”：补齐 demo profile 的支付/发货闭环（替代 dev-only），并输出可直接照做的 Docker 部署文档（含 Nginx 反代/静态托管）。你会在新分支完成后发 PR，我将手动合并。

P0（必须）
1) demo profile：在服务器上不用 dev 也能跑通闭环（支付→发货→邮件/报表）
- Evidence（当前实现）：`src/main/java/com/ho/hoecommerce/payment/api/PaymentMockController.java` 与 `src/main/java/com/ho/hoecommerce/auth/seed/DevSeedRunner.java` 都是 `@Profile("dev")`
- DoD：
  - 新增 `demo` profile（例如 `application-demo.yaml`）
  - `demo` 下允许：创建/确保管理员账号、启用 mock 支付确认（课程演示用）
  - `prod`/默认下必须禁用：mock 支付确认、自动 seed 管理员（避免公开环境越权风险）
  - 文档明确：部署演示用 `SPRING_PROFILES_ACTIVE=demo`（而不是 `dev`/`prod`）

2) Docker 化部署（VPS 一套命令起全栈）
- DoD：
  - 后端：新增 `Dockerfile`（构建 jar + 运行，Java 21）
  - 前端：新增 `frontend-customer/Dockerfile`、`frontend-admin/Dockerfile`（`npm ci && npm run build`，产物由 Nginx 提供）
  - 新增 `deploy/nginx.conf`（或同等位置）：静态托管 customer/admin，并反代 `/api/` 到后端容器（同域，避免 CORS）
  - 新增 `docker-compose.prod.yml`（或同等命名）：`mysql + backend + nginx(+mailhog 可选)`；所有密码/密钥用 env 注入
  - 明确 `.env.example`（仅示例，不含真实密钥）；`JWT_SECRET` 必填

3) 公开 GitHub 的文档整理（只保留必要文档与代码）
- DoD：
  - 移除或迁移内部 prompt/交接物（至少不进入 public main）：`docs/prompt/`、本机生成的 `NextUserPrompt.md`
  - 修复 `docs/index.md` 的 `docs/my_docs/prompt_engineering.md` 断链（`docs/my_docs` 已被忽略）
  - 新增根目录 `README.md`：面向公开读者的最小入口（部署、环境变量、回归点、SoT）

P1（可选）
- 在 `docs/deploy-docker.md` 增补“部署前检查清单”：端口、healthcheck、Flyway、回滚方式（课程场景可 `docker compose down -v`）

Verify（最小复检）
- `./mvnw test`
- `docker compose -f docker-compose.prod.yml up -d`（或你定义的生产 compose 文件）
- `SPRING_PROFILES_ACTIVE=demo ...`（无 dev）
- （文档复检）新同学按 `README.md` + `docs/deploy-docker.md` 能从 0 跑起来

TODO.md
- 把上述 P0 任务写入 `TODO.md` 的 This Week（粒度 0.5–2 天 + DoD + 关联 docs），Status 的 NextRole=Architect。
```
