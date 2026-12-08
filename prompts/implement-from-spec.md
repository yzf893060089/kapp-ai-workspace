# Prompt: 基于 Spec 推进实现（Implement from Spec）

> 当 `specs/active/` 中的 Spec 已确认后，使用此模板指导高质量实现。

```markdown
请阅读并严格遵循 `specs/active/<spec-filename>.md` 与 `AGENTS.md` 的约束：

1. 先按 Spec 中的“用户场景与验收标准”列出你的实现计划与预计改动文件（涉及跨端接口时先确认 `contracts/`）。
2. 在对应的 `apps/<目标端>/`（以及必要的 `contracts/` / `packages/`）中以最小内聚改动实现功能，避免改动无关端代码。
3. 在对应 `apps/<目标端>/` 测试目录（以及必要时的根目录 `tests/`）中为每个核心场景与边界条件补充自动化测试。
4. 运行本地测试与检查命令，确认全部通过。
5. 对照 `.agents/skills/code-review-checklist/SKILL.md` 完成自检并汇报验证结果；若有架构或术语变更，同步更新 `docs/`。
```
