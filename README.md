# kapp-ai-workspace

一个面向多端研发的 Vibe Coding 工程化 Monorepo 工作区（覆盖 **B端管理后台**、**APP端** 与 **后端服务端**），采用 **Spec 驱动开发 + 契约优先（Contract-First）+ AI 原生上下文规范**。

## 目录结构

```text
.
├── AGENTS.md                 # AI 协作主契约（全局工作流、多端边界与上下文规范）
├── .agents/                  # Antigravity 原生规则与技能
│   ├── rules/                # 自动加载的编码与流程约束
│   └── skills/               # 按需触发的标准作业流（SOP）
├── apps/                     # 多端应用源码目录（每端内含局部 AGENTS.md）
│   ├── admin/                # B端管理后台页面（Web Admin）
│   ├── web/                  # C端 Web 健身应用（KappFit Web）
│   ├── mobile/               # APP端客户端（Mobile Client）
│   └── server/               # 后端服务端（Backend Server）
├── contracts/                # 跨端接口契约单一事实来源（OpenAPI / Schema 等）
├── packages/                 # 跨端共享模块（契约类型、公共工具、设计 Token 等）
├── specs/                    # 需求规格与任务拆解（Spec-Driven Development）
│   ├── _templates/           # Feature Spec 与 Task Plan 模板
│   ├── active/               # 进行中的需求规格
│   └── archive/              # 已完成归档的规格
├── docs/                     # 长期演进的工程知识库
│   ├── architecture.md       # 多端架构、技术栈矩阵与模块边界
│   ├── glossary.md           # 领域术语表
│   ├── conventions.md        # 工程与提交规范
│   └── adr/                  # 架构决策记录（Architecture Decision Records）
├── prompts/                  # 可复用的高质量提示词模板
├── tests/                    # 跨端集成测试、契约校验与 E2E 测试
└── scripts/                  # 工程自动化脚本
```

## 快速工作流

1. **Idea → Spec & Contract**：用 `prompts/explore-idea.md` 或激活 `new-feature-spec` 技能，在 `specs/active/` 沉淀需求规格；涉及跨端接口时，同步在 `contracts/` 定义接口契约。
2. **Plan → Multi-End Build**：按端拆解任务，分别在 `apps/server/`、`apps/admin/`、`apps/mobile/` 实现并补充端内测试。
3. **Verify → Review**：运行对应端测试及 `tests/` 跨端校验，并结合 `code-review-checklist` 技能完成自检。
4. **Archive → Sync**：将完成的 Spec 移入 `specs/archive/`，重大技术选型在 `docs/adr/` 记录，并同步更新 `docs/architecture.md`。
