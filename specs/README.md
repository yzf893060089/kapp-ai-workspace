# Specs 规格管理说明

本目录采用 **Spec-Driven Development（规格驱动开发）**，把模糊需求先沉淀为可执行、可验证的文字契约，再交由 AI 或人类实现。

## 目录结构

- `_templates/`：标准模板（`feature-spec.md`、`task-plan.md`）。
- `active/`：当前进行中的 Spec。
- `archive/`：已完成并验收归档的历史 Spec。

## 命名规范

- 文件名格式：`YYYY-MM-DD-<short-slug>.md`，例如 `2026-12-07-user-auth-flow.md`。
- 若单独拆出任务计划，可用 `YYYY-MM-DD-<short-slug>.plan.md`。

## 何时需要写 Spec

- **需要写**：新功能模块、跨多文件改动、存在设计权衡或接口约定的任务。
- **可跳过**：错别字修正、单文件局部 Bug 修复、纯注释补充。

## 生命周期

1. 从 `_templates/feature-spec.md` 复制到 `active/` 并补全内容。
2. 确认无歧义后进入开发与测试。
3. 全部验收标准通过后，将文件移入 `archive/` 留存上下文历史。
