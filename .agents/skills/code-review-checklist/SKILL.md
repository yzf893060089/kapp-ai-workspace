---
name: code-review-checklist
description: Use before finishing a task or committing changes to run a structured self-review against the active Spec, code quality, security, and tests.
---

# Code Review Checklist

在准备交付改动或提交代码前，按以下清单逐项自检。

## 检查步骤

1. **Spec 与契约对齐度**：
   - 对照 `specs/active/` 中对应的 Spec，确认所有“验收标准”均已满足，未超出“非目标”范围，且无遗留的临时调试代码。
   - 若本次涉及对外 API 变更，确认 `contracts/` 中的契约已与 `apps/server`、`apps/admin`、`apps/mobile` 实现保持一致。
2. **代码质量与边界条件**：
   - 无重复代码块；函数短小清晰；空值、异常输入、超时/错误分支均有合理处理。
   - 修改范围收敛，未意外改动无关文件。
3. **安全与配置卫生**：
   - 运行差异检查（如 `git diff`），确认无硬编码密钥、Token、绝对本机路径或误提交的临时文件。
4. **测试与验证**：
   - 新增或修改逻辑已在对应的 `apps/<目标端>/` 端内测试目录覆盖单测，跨端主链路已在根目录 `tests/` 覆盖联调/契约测试；实际运行验证命令并确认全部通过。
5. **文档与归档**：
   - 若目录结构、技术栈或架构变化，已更新 `docs/architecture.md` 或 `docs/glossary.md`；若对应 Spec 已全部完成，提醒或协助归档至 `specs/archive/`。
