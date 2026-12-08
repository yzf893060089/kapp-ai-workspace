---
trigger: model_decision
description: Enforce Spec-first workflow and ADR recording when starting non-trivial features or architectural changes.
---

# Spec 优先与决策记录规范

在以下场景触发时，先完善规格与决策记录，再开始写业务代码：

1. **何时必须先写 Spec**：
   - 新增独立功能模块、端到端流程或跨多个文件的行为修改；
   - 需求尚有歧义、边界条件不明确或存在多种技术方案需要权衡。
   - 操作方式：基于 `specs/_templates/feature-spec.md`，在 `specs/active/YYYY-MM-DD-<slug>.md` 建立规格文档并向用户确认。

2. **何时可跳过 Spec**：
   - 错别字修正、单文件局部 Bug 修复、纯注释补充或极简脚本调整（但仍需在修复复杂 Bug 时补充回归测试）。

3. **何时记录 ADR**：
   - 引入新的核心语言/框架/数据库、确定模块间通信方式、或做出长期难以逆转的架构取舍时，基于 `docs/adr/0000-template.md` 新增编号 ADR（如 `0001-<slug>.md`）并更新 `docs/adr/README.md` 索引。

4. **跨端接口契约优先（Contract-First）**：
   - 当需求同时涉及 `apps/server` 与 `apps/admin` 或 `apps/mobile` 时，先在 `contracts/`（或 Spec 内的契约章节）明确定义请求/响应结构、错误码与鉴权边界，再分别推进服务端与客户端实现。
