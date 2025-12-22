# AGENTS.md（团队协作约定｜HoECommerce）

本仓库使用 4 个角色协作：Architect / Backend / Frontend / Reviewer。

## 事实来源（Source of Truth）
- 文档与契约：`docs/*`
- 任务看板：根目录 `TODO.md`
- 任何对实现/契约/验收有影响的变更，必须落盘到上述文件；避免仅在对话里口头约定。

## Agent 内部资料（不进入公开交付物）
- 目录：`agent/`（仅提交 `agent/README.md` 与 `agent/.gitignore`）
- 实际内容：`agent/private/**`（本机维护；默认被 git 忽略，不会推送到 GitHub）

## 文档更新规范
- 以 `agent/private/policy/doc-update-policy.md` 为准（内部协作口径；不进入公开 docs pack）。

## 工作流与最小输出
- 以 `agent/private/workflow.md` 为准（内部协作工作流；不进入公开 docs pack）。
- 每次任务结束，输出必须保持最小化：
  - `ChangedFiles:`（本次修改/新增的文件）
  - `Verify:`（应运行命令/回归步骤）
  - `TODO:`（本次如何更新 `TODO.md`，含 Status）
  - `NextRole:`（下一位角色；不打印 Next USER Prompt 正文）
  - `agent/private/handoff/NextUserPrompt.md` 已更新（本机交接文件；不推送）

## 交接资产（必须）
- 不在控制台打印 Next USER Prompt 正文。
- 必须覆盖更新 `agent/private/handoff/NextUserPrompt.md`，并包含：
  - `CurrentBranch`
  - `NextRole`
  - `GeneratedAt`
  - `Next USER Prompt`（代码块）

## 分支策略（避免分叉）
- 默认：一个切片（slice）对应一个工作分支（`feat/<slice>`），4 个角色在同一分支串行协作。
- 禁止：按角色开分支（例如 `review/*`）。
- 仅当人类明确要求“开新切片/新里程碑”时才新建分支，并同步更新 `TODO.md` 的 Status 区 `CurrentBranch`。
