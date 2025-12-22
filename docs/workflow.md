# Agent 团队协作工作流（最小可用）

## 核心原则
- 4 个角色：Architect / Backend / Frontend / Reviewer
- “事实来源”：`docs/*` + 根目录 `TODO.md`（对话只做最小摘要与交接）
- 默认 1 个切片（slice）= 1 条工作分支；所有角色在同一分支串行协作，避免分叉

## 分支与同步（建议）
- 工作分支：从 `main` 新建 `feat/<slice>`（例如 `feat/mvp-slice-1`）
- 角色不要按角色名开分支（禁止 `review/*`）
- 每次交接时必须在 `TODO.md` 的 Status 区更新：
  - `CurrentBranch` / `NextRole` / `LastUpdated` / `Verification`
- 想监控 `main` 的两种方式：
  1) PR 流程：工作分支 → GitHub PR → merge 到 `main`
  2) 无 PR：工作分支通过 Reviewer 后，本地 merge 到 `main` 并 push（`main` 始终保持可演示）

## 文档更新规范
- 统一规则见：`docs/doc-update-policy.md`

## 测试驱动（TDD）最小门槛
- 任何“行为变更”必须带至少 1 个可重复验证资产：
  - 后端：单测（Domain/Service）或最小集成测试
  - 前端：测试（若已配置）或固化到 `docs/quality-gates.md` 的回归脚本

## Codex CLI / CI 冷缓存（需要网络的前置说明）
`./mvnw` 在“冷缓存”（例如新 clone、CI 无缓存、或刻意清空 `~/.m2`）场景下，需要联网下载：
- Maven Wrapper 的 Maven 发行包（见 `.mvn/wrapper/maven-wrapper.properties` 的 `distributionUrl`）
- 依赖包（下载到 `~/.m2/repository`）

在 Codex CLI 中默认网络访问受限：当 `./mvnw` 需要下载依赖时，如果拒绝网络批准会失败；批准网络后会成功（这是预期行为，不是项目本身的构建问题）。

复现方式（强制模拟冷缓存）：
- `HOME=$(mktemp -d) ./mvnw -DskipTests package`
  - 预期：拒绝网络 → 下载失败；批准网络 → 构建成功

补充：测试阶段的权限批准（Mockito/ByteBuddy attach）
- `./mvnw test` 可能触发 JVM agent attach（Mockito inline mock maker）；在 Codex CLI 的 sandbox 下如果出现权限弹窗，需要批准，否则可能报 `AttachNotSupportedException`（非项目代码问题）。

CI 建议：
- 开启 `~/.m2`（以及 `~/.m2/wrapper/dists`）缓存，或确保 Runner 具备外网访问权限。

## 对话最小输出（所有角色统一）
每次任务结束，消息只需要包含：
1) `ChangedFiles:`（列出修改/新增的文件）
2) `Verify:`（列出应运行的命令/回归步骤）
3) `TODO:`（说明更新了 TODO.md 的哪些条目/Status）
4) `NextRole:`（下一位角色；不打印 Next USER Prompt 正文）
5) `NextUserPrompt.md`（本机交接文件）已更新（该文件在公共仓库中被 `.gitignore` 忽略；可参考 `NextUserPrompt.template.md`）

## 交接资产（必须）
- 覆盖更新根目录 `NextUserPrompt.md`（不要在对话里打印 Prompt 正文）。
- 公共仓库仅保留 `NextUserPrompt.template.md` 作为可公开模板；真实交接内容写入本机 `NextUserPrompt.md`。

## 角色顺序（建议）
1) Architect：更新 `docs/*` + `TODO.md`（切片拆解与 DoD），并在 `docs/quality-gates.md` 增补本切片 5–10 条最小回归点（含最小验证方式）
2) Reviewer：Gate 文档/口径，产出 P0/P1（写入 `TODO.md`）
3) Backend：按 `TODO.md` 做最小闭环实现 + 测试 + 同步文档
4) Frontend：按 OpenAPI/质量门槛联调页面 + 回归点落盘
5) Reviewer：Gate 变更，直到切片 PASS
