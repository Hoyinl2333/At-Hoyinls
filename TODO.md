# TODO（跨 Agent 共享）

本文件是 Architect/Backend/Frontend/Reviewer 的共享事实来源与任务看板（文档优先沟通）。

## Status（每次交接必须更新）
- CurrentBranch: feat/backend-foundation
- NextRole: Backend
- LastUpdated: 2025-12-21
- Verification (latest): `./mvnw -DskipTests package`（OK）；`./mvnw test`（本机 Java 25 失败：Mockito/ByteBuddy attach）

## 本轮评审范围
- backend PR（对比：`main..feat/backend-foundation`）

## P0（必须）
- [x] 修复错误响应被二次封装为 “OK” 的契约破坏
  - Evidence：`src/main/java/com/ho/hoecommerce/common/api/ApiResponseAdvice.java:15`、`src/main/java/com/ho/hoecommerce/common/api/ApiExceptionHandler.java:18`
  - DoD：
    - 所有异常响应只出现一层 `ApiResponse`（不再被 `ApiResponseAdvice` 再包一次）
    - 参数校验失败时返回 `HTTP 400` + `code=BIZ_VALIDATION_FAILED`
    - 未登录/越权时分别返回 `HTTP 401/403` + `code=AUTH_401_UNAUTHORIZED/AUTH_403_FORBIDDEN`

- [x] 确保 401/403 响应也有 traceId（含 `X-Trace-Id`）
  - Evidence：`src/main/java/com/ho/hoecommerce/common/trace/TraceIdFilter.java:1`、`src/main/java/com/ho/hoecommerce/common/security/RestAuthenticationEntryPoint.java:21`
  - DoD：
    - 未登录访问 `GET /api/v1/me` 返回 `HTTP 401`，响应体 `traceId` 非空且响应头包含 `X-Trace-Id`
    - 越权访问 `GET /api/v1/admin/**` 返回 `HTTP 403`，响应体 `traceId` 非空且响应头包含 `X-Trace-Id`

- [x] 落地最小可重复的自动化验证（TDD 门槛）
  - Evidence：`src/test/java/com/ho/hoecommerce/HoECommerceApplicationTests.java:6`
  - DoD：
    - 新增最小测试：Auth 注册/登录；`/api/v1/me` 的 401；`/api/v1/admin/**` 的 403；并断言响应 envelope 单层一致
    - `./mvnw test` 在干净环境可运行（不依赖本机已安装 MySQL；可选 Testcontainers）

- [ ] 修复 `./mvnw test` 在 Java 25 下不可运行（Mockito/ByteBuddy attach 失败）
  - Evidence：`src/test/java/com/ho/hoecommerce/HoECommerceApplicationTests.java:36`、`target/surefire-reports/TEST-com.ho.hoecommerce.HoECommerceApplicationTests.xml:156`
  - DoD（二选一即可）：
    - 明确并强制项目使用 Java 21（文档/工具链），保证 `./mvnw test` 可在“干净环境”复现；或
    - 在测试运行参数中加入 `-Djdk.attach.allowAttachSelf=true`（必要时再加 `-XX:+EnableDynamicAgentLoading`），使 `./mvnw test` 在 Java 25 也能通过

## P1（建议）
- [x] OpenAPI 契约落盘并作为跨端基线（当前为最小手工版本，导出脚本待在可运行环境复核）
  - Evidence：`docs/openapi.yaml`、`scripts/export-openapi.sh:1`
  - DoD：
    - 提交 `docs/openapi.yaml` 作为契约基线（当前覆盖 auth 最小集）
    - 后续在可运行环境执行 `scripts/export-openapi.sh` 复核/对齐（如有差异以 OpenAPI 为准）

- [x] 收窄匿名放行白名单，避免未来误开放
  - Evidence：`src/main/java/com/ho/hoecommerce/config/SecurityConfig.java:31`
  - DoD：不再使用 `/api/v1/auth/**` 前缀放行，改为仅放行 `register/login`（以及 swagger）；并有对应测试断言

- [x] 防止默认 JWT secret 被误用在非 dev 环境
  - Evidence：`src/main/resources/application.yaml:44`
  - DoD：非 dev 环境启动时若仍使用默认 secret 则 fail-fast 或强制要求外部注入（文档同步说明）

- [x] 角色初始化策略收敛（Flyway 预置或并发冲突显式处理）
  - Evidence：`src/main/java/com/ho/hoecommerce/auth/service/AuthService.java:59`、`src/main/java/com/ho/hoecommerce/auth/seed/DevSeedRunner.java:67`
  - DoD：避免并发下创建 role 的唯一约束冲突导致注册失败；建议 Flyway seed role 或 catch 后重查

- [ ] Outbox 发送避免“发送成功但事务回滚导致重复发送”
  - Evidence：`src/main/java/com/ho/hoecommerce/notification/service/EmailOutboxProcessor.java:32`
  - DoD：至少保证单实例下不会因事务回滚/重试导致重复邮件（可选：先落库状态变更再发送；或使用 after-commit）
