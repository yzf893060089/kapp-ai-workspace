# AGENTS.md — AI 协作主契约

本仓库是一个**面向多端研发（B端管理后台 + APP端 + 后端服务端）的 Vibe Coding 工程化 Monorepo 工作区**。所有 AI 编码助手（以及人类开发者）在本仓库中协作时，均需遵循以下规范。

## 1. 目录导航

| 目录 / 文件 | 职责说明 |
| :--- | :--- |
| `.agents/rules/` | Antigravity 项目规则（编码质量、Spec 优先等约束） |
| `.agents/skills/` | Antigravity 按需技能（需求规格生成、代码自检清单等 SOP） |
| `apps/admin/` | B端管理后台页面（含局部 `AGENTS.md`） |
| `apps/web/` | C端 Web 健身客户端（含局部 `AGENTS.md`） |
| `apps/mobile/` | APP端客户端（含局部 `AGENTS.md`） |
| `apps/server/` | 后端服务端（含局部 `AGENTS.md`） |
| `contracts/` | 跨端接口契约中心（API/Schema 单一事实来源） |
| `packages/` | 跨端共享模块（共享工具、生成类型、配置等） |
| `specs/active/` | 当前正在推进的 Feature Spec 与任务拆解 |
| `specs/archive/` | 已完成并归档的历史 Spec（只读参考） |
| `specs/_templates/` | 新建 Spec 与任务计划的标准模板 |
| `docs/architecture.md` | 系统整体架构、三端技术栈与模块边界 |
| `docs/glossary.md` | 业务与领域术语对照表（保持命名一致） |
| `docs/conventions.md` | 分支、提交信息、测试与目录约定 |
| `docs/adr/` | 架构决策记录（Architecture Decision Records） |
| `prompts/` | 可复用的探索、实现、排障提示词模板 |
| `tests/` | 跨端集成测试、契约校验与端到端（E2E）测试 |
| `scripts/` | 构建、校验、初始化等工程脚本 |

> **局部规则继承**：进入 `apps/admin/`、`apps/mobile/`、`apps/server/` 任意一端工作时，Antigravity 会自动结合本文件与对应端目录下的 `AGENTS.md` 执行端内约束与测试命令。

## 2. 标准开发闭环

非微小改动（跨端、跨多文件、引入新功能或修改核心行为）遵循五步闭环：

1. **Clarify & Spec**：先对齐目标、涉及端、非目标与验收标准，在 `specs/active/` 创建 `YYYY-MM-DD-<slug>.md`。
2. **Contract & Break Down**：跨端需求先在 `contracts/` 定义或更新接口契约，并拆解可验证的原子步骤。
3. **Build & Test**：在 `apps/<目标端>/` 编写最小内聚改动与端内单元测试；必要时在 `tests/` 补充跨端联调测试。
4. **Verify & Review**：执行对应端及跨端验证命令确认通过，并对照 `.agents/skills/code-review-checklist/SKILL.md` 自检。
5. **Archive & Sync**：交付完成后将 Spec 移至 `specs/archive/`；如有技术选型或结构变更，新增 `docs/adr/` 记录并更新 `docs/architecture.md`。

## 3. 多端边界与上下文卫生

- **严格端别隔离**：`apps/admin` 与 `apps/mobile` 禁止直接引用 `apps/server` 或彼此的内部代码；所有跨端通信通过 `contracts/` 约束，可复用纯代码沉淀至 `packages/`。
- **保持事实准确**：未实际运行或未验证通过的测试、构建、行为不得宣称完成。
- **最小改动原则**：专注当前任务涉及的端与模块，避免顺手重构无关代码。
- **信息单一来源**：接口协议以 `contracts/` 为准，架构变更更新 `docs/architecture.md`，术语新增更新 `docs/glossary.md`。
- **安全红线**：禁止在代码、文档、脚本、契约或 Spec 中写入真实密钥、Token、密码或内网敏感凭证。
