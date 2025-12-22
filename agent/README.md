# agent/（内部协作资料）

本目录用于存放“AI Agent 协作/提示词/交接模板/协作规范”等内部资料（**不属于课程作业的公开交付物**）。

为了避免在公开 GitHub 时泄露内部协作内容，本仓库约定：
- **仅提交本 README 与 `agent/.gitignore`**（目录结构说明）。
- 其余实际内容放在 `agent/private/`（默认被 git 忽略，不会推送到 GitHub）。

推荐结构（本机）：
- `agent/private/prompts/`：各角色 Prompt（Architect/Backend/Frontend/Reviewer）
- `agent/private/policy/`：协作规范（文档更新口径、验收口径补充等）
- `agent/private/handoff/`：交接模板与本机交接文件（如 `NextUserPrompt.md`）
- `agent/private/workflow.md`：协作工作流（内部版）

迁移说明：
- 原 `docs/workflow.md` / `docs/doc-update-policy.md` / `NextUserPrompt.template.md` / `docs/prompt/*` 已迁移为内部资料，不再作为公开 docs pack 的一部分。

