---
trigger: always_on
description: Core engineering quality, minimal-diff, and verification rules for this workspace.
---

# 核心编码与交付规范

1. **最小改动（Minimal Diff）**：严格围绕当前需求修改相关文件，不做无依据的跨模块重构；保留与当前任务无关的已有注释和文档。
2. **模块化与可读性**：优先复用已有工具函数或模式，避免重复逻辑；函数保持单一职责与浅层嵌套，对非显而易见的设计权衡补充简短中文或英文注释说明“为什么”。
3. **先验证再交付**：在宣称任务完成前，必须运行与改动匹配的测试、Lint 或检查命令并确认通过；若当前尚无对应检查环境，须如实说明已验证与未验证的边界。
4. **安全与凭证卫生**：严禁硬编码 API Key、密码、私钥或敏感配置；统一通过环境变量（如 `.env.local`）注入，并确保敏感文件被 `.gitignore` 排除。
5. **文档同步**：当目录结构、对外接口或领域术语发生变化时，顺手更新 `docs/architecture.md` 或 `docs/glossary.md`。
