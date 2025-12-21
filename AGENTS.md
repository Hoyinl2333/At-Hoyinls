# AGENTS.md（团队协作约定｜HoECommerce）

本仓库使用 4 个角色协作：Architect / Backend / Frontend / Reviewer。

## 事实来源（Source of Truth）
- 文档与契约：`docs/*`
- 任务看板：根目录 `TODO.md`
- 任何对实现/契约/验收有影响的变更，必须落盘到上述文件；避免仅在对话里口头约定。

## 文档更新规范
- 以 `docs/doc-update-policy.md` 为准（API/DB/状态机/验收等变更应更新哪些文档）。

## 工作流与最小输出
- 以 `docs/my_docs/workflow.md` 为准（最小输出、交接块模板、分支协作）。
- 每次任务结束，输出必须保持最小化：
  - `ChangedFiles:`（本次修改/新增的文件）
  - `Verify:`（应运行命令/回归步骤）
  - `TODO:`（本次如何更新 `TODO.md`，含 Status）
  - 交接块（必须）

## 交接块（必须）
任务完成后，必须追加：
```text
CurrentBranch: <branch>
NextRole: <Architect|Backend|Frontend|Reviewer>
NextUserPrompt:
<下一位角色可直接复制的 USER 段，包含：目标、相关 docs/文件路径、验收/验证步骤>
```

## 分支策略（避免分叉）
- 默认：一个切片（slice）对应一个工作分支（`feat/<slice>`），4 个角色在同一分支串行协作。
- 禁止：按角色开分支（例如 `review/*`）。
- 仅当人类明确要求“开新切片/新里程碑”时才新建分支，并同步更新 `TODO.md` 的 Status 区 `CurrentBranch`。

