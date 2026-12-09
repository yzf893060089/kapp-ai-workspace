# 系统架构概览（Architecture）

> 本文档随代码演进持续更新，作为 AI 与开发者快速建立全局心智模型的单一事实来源。

## 1. 项目定位与多端技术栈

- **当前状态**：交易中心已落地 `apps/server`、`apps/admin` 与 **C端 Web 健身应用 `apps/web/`** 全链路闭环（详见 [ADR-0001](./adr/0001-trade-center-tech-stack-and-architecture.md) 与 [ADR-0004](./adr/0004-c-end-web-fitness-architecture.md)）；`apps/mobile/` 当前为空置预留目录。

| 端 / 模块 | 目录 | 职责说明 | 技术栈 / 契约格式 |
| :--- | :--- | :--- | :--- |
| B端管理后台 | `apps/admin/` | 运营、管理与配置 Web 后台 | React 18 + TypeScript + Vite 6 + Ant Design 5 |
| C端 Web 健身端 | `apps/web/` | 面向终端用户的运动健身与会员购买 Web 端 | React 18 + TypeScript + Vite 6 + Tailwind CSS + TanStack Query + Zustand |
| APP端（预留） | `apps/mobile/` | 移动端客户端预留目录（原客户端代码已清空） | 暂未启用 |
| 后端服务端 | `apps/server/` | 领域逻辑、权限认证、持久化与 API | Spring Boot 3.3.5 + Java 17 + MyBatis 3.0.3 + MySQL 8.0 + Flyway |
| 跨端接口契约 | `contracts/` | 三端接口协议单一事实来源 | OpenAPI 3.1 (`contracts/trade-center-openapi.yaml`) |

## 2. 模块边界与依赖方向

| 路径 | 职责 | 依赖方向 |
| :--- | :--- | :--- |
| `apps/admin/` | B端管理后台页面与端内测试 | 仅消费 `contracts/`，可复用 `packages/` |
| `apps/web/` | C端 Web 运动健身与会员购买端 | 仅消费 `contracts/`，可复用 `packages/` |
| `apps/mobile/` | APP端页面逻辑与端内测试 | 仅消费 `contracts/`，可复用 `packages/` |
| `apps/server/` | 服务端业务、数据访问与端内测试 | 实现 `contracts/`，可复用 `packages/` |
| `contracts/` | 对外 API 契约与 Schema 定义 | 零运行时业务依赖 |
| `packages/` | 跨端共享代码、生成类型或配置 | 禁止反向依赖 `apps/*` |
| `tests/` | 跨端集成测试、契约校验与 E2E 测试 | 验证 `apps/*` 与 `contracts/` 一致性 |
| `scripts/` | 构建、校验、初始化与运维脚本 | 独立于业务运行时 |

## 3. 多端交互架构与服务端 DDD 分层

```mermaid
flowchart LR
    Admin["B端管理后台 (apps/admin)"] -->|遵循契约调用| Contracts["接口契约 (contracts/)"]
    Mobile["APP端 (apps/mobile)"] -->|遵循契约调用| Contracts
    Contracts -->|服务端实现| Server["后端服务端 (apps/server)"]
```

C端交易服务（`/api/capp/v1/**`）采用四层六边形 DDD 架构（详见 [ADR-0002](./adr/0002-capp-ddd-architecture-and-payment-acl.md)）：

```mermaid
flowchart TD
    Interfaces["interfaces/capp (REST Controllers & UserContext)"] --> Application["application (Services, Commands, Queries, Scheduler)"]
    Application --> Domain["domain (Aggregates, Money, Policies, Ports)"]
    Infrastructure["infrastructure (MyBatis Repos, Outbox, Stub Payment ACLs)"] -->|依赖倒置实现 Ports| Domain
```

## 4. 相关决策

重大技术选型与架构变更见 [docs/adr/README.md](./adr/README.md)。
