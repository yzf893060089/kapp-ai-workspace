# Architecture Decision Records (ADR)

用于记录仓库中重要、长期且变更成本较高的技术与架构决策（如技术栈选型、数据模型、模块划分、协议规范等）。

## 使用方式

1. 复制 [0000-template.md](./0000-template.md) 为 `NNNN-<short-slug>.md`（序号递增，如 `0001-choose-backend-stack.md`）。
2. 如实写明决策背景、备选方案与取舍后果。
3. 在下方索引表登记，状态更新后保持历史文件可追溯（替代旧决策时新建 ADR 并将旧 ADR 标为 `Superseded by NNNN`）。

## 决策索引

| 编号 | 标题 | 状态 | 日期 |
| :--- | :--- | :--- | :--- |
| `0000` | [ADR 模板](./0000-template.md) | Template | — |
| `0001` | [交易中心技术栈选型与多渠道架构设计](./0001-trade-center-tech-stack-and-architecture.md) | Accepted | 2026-12-07 |
| `0002` | [C端交易后端四层 DDD 架构与三方支付防腐层（ACL）设计](./0002-capp-ddd-architecture-and-payment-acl.md) | Accepted | 2026-12-08 |
| `0003` | [APP 端（apps/mobile）双原生技术栈选型与契约防腐层设计](./0003-mobile-dual-native-architecture.md) | Deprecated (Removed) | 2026-12-08 |
| `0004` | [C端 Web 运动健身端（apps/web）技术栈与交易闭环架构](./0004-c-end-web-fitness-architecture.md) | Accepted | 2026-12-08 |
