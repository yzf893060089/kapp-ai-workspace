---
name: new-feature-spec
description: Use when starting a new feature, module, or significant refactor to turn an idea into a structured Spec and executable task plan in specs/active/.
---

# New Feature Spec

将模糊想法转化为清晰、可执行、可验收的需求规格（Spec）和任务清单。

## 执行步骤

1. **需求澄清**：向用户确认（或从上下文提取）核心目标、非目标（Explicit Non-Goals）、主要使用场景、约束条件与验收标准。若存在关键分歧，先用简短问题对齐再落盘。
2. **创建 Spec 文件**：
   - 读取 [feature-spec.md](../../../specs/_templates/feature-spec.md)。
   - 在 `specs/active/` 下创建 `YYYY-MM-DD-<short-slug>.md`（使用当天日期与英文短横线 slug）。
   - 完整填写背景与目标、非目标、用户场景与验收标准、技术方案与边界、风险与开放问题。
3. **拆解任务计划（可选但推荐）**：
   - 若任务包含 3 个以上明显阶段，参考 [task-plan.md](../../../specs/_templates/task-plan.md) 在 Spec 末尾补充或单独生成可勾选的任务清单与验证命令。
4. **确认与交接**：
   - 给出 Spec 文件路径与关键待确认项，待用户确认后再进入编码阶段。

## 完成检查

- `specs/active/YYYY-MM-DD-<short-slug>.md` 已生成且无未替换的模板占位符。
- 验收标准具体可测（避免“更好”、“更快”等模糊表述）。
