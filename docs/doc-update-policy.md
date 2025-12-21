# 设计文档更新规范（轻量版）

目标：让 Architect/Backend/Frontend/Reviewer 用同一套“事实来源”协作，减少口头约定与返工。

## 1. 文档优先级（Source of Truth）
1) **API 契约（基线策略：手工维护 OpenAPI；运行时导出用于对齐）**
   - Source of Truth（契约）：`docs/openapi.yaml`（作为跨端对齐与开发实现的唯一契约来源）
   - 运行时对齐（验证）：`/v3/api-docs.yaml`（实现输出），用于和 `docs/openapi.yaml` 做差异对比，发现实现漂移
   - 导出方式：`OUT_FILE=docs/openapi.runtime.yaml BASE_URL=http://localhost:8080 scripts/export-openapi.sh`
   - `docs/api.md`：可选的人类友好摘要（不得与 `docs/openapi.yaml` 冲突；仅补充解释/示例/边界条件）
2) **数据模型**：`src/main/resources/db/migration/**`（Flyway）> `docs/data-model.md`（说明与索引/约束口径）
3) **系统约束/决策**：`docs/architecture.md`
4) **验收与质量门槛**：`docs/quality-gates.md`
5) **协作任务看板**：根目录 `TODO.md`

## 1.1 契约基线口径（P1）
- 任何接口/鉴权/错误码/状态码变更：必须先更新 `docs/openapi.yaml`（契约先行），再由 Backend 按契约实现并补测试。
- Reviewer 验收优先看 `docs/openapi.yaml`：若实现与契约不一致，必须二选一修复（改实现或改契约），并在 `docs/quality-gates.md` 补可复检步骤。
- 运行时导出仅用于“对齐检查”，不作为替代契约：导出文件建议落为 `docs/openapi.runtime.yaml`，避免覆盖 `docs/openapi.yaml`。

## 2. 什么时候必须更新哪些文档
### API/鉴权/错误码变更
- 触发：新增/修改接口、字段、分页规则、鉴权方式、错误码、状态枚举
- 必须更新：
  - `docs/openapi.yaml`（或明确“以 Swagger 输出为准”的导出方式与命令）
  - 如保留 `docs/api.md`：必须同步（只写摘要，不要与 OpenAPI 冲突）
  - `docs/quality-gates.md`：新增对应回归点/验收步骤（含最小用例）

### 数据库变更
- 触发：新增/修改表、字段、索引、唯一约束、外键
- 必须更新：
  - `src/main/resources/db/migration/**`（新增迁移，不改历史迁移）
  - `docs/data-model.md`（关键字段/约束/索引/幂等落点）
  - `docs/quality-gates.md`（必要的回归点：迁移可跑、核心查询可用）

### 业务规则/状态机/幂等等核心约束变更
- 触发：订单状态流转、幂等策略、事务边界、Outbox 语义、权限边界
- 必须更新：
  - `docs/architecture.md`（规则与约束）
  - `docs/quality-gates.md`（必须可验证：测试/最小复现步骤）
  - 视影响更新 `docs/api.md` / `docs/openapi.yaml` / `docs/data-model.md`

### 前端 UI/交互规范变更（减少“AI 感”）
- 触发：新增/修改页面布局、主要交互模式、文案风格、全局组件使用约定
- 必须更新：
  - `docs/ui-guidelines.md`
  - `docs/quality-gates.md`（补充对应页面/流程的回归点）

## 3. 更新方式（最小化原则）
- 文档只写“对齐实现必须的信息”：规则、契约、验收；避免堆无关背景。
- `docs/api.md` 只作为摘要：不要写与 OpenAPI/Swagger 冲突的字段或状态码。
- 每个 PR/切片应包含：
  - 代码/迁移/测试变更
  - 对应的文档同步（或在 `TODO.md` 建 P0/P1 任务并解释为什么延期）

## 4. Reviewer 验收口径（文档侧）
- 若实现与文档冲突：必须二选一修复（改实现或改文档），并给出最小一致性路径。
- 若缺少可重复验证：至少在 `docs/quality-gates.md` 给出命令/用例/回归点（不宣称已运行）。
