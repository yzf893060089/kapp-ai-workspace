# AGENTS.md — 后端服务端（apps/server）局部规范

本文件继承根目录 [AGENTS.md](../../AGENTS.md)，仅补充 `apps/server` 的端内约束。

## 1. 技术栈与常用命令

- **技术栈**：Java 17 + Spring Boot 3.3.5 + MyBatis 3.0.3 + Flyway + MySQL 8.0（含 `h2` 本地内存兼容 Profile）
- **启动开发（MySQL 8）**：`mvn spring-boot:run`
- **启动开发（零依赖 H2 演示）**：`mvn spring-boot:run -Dspring-boot.run.profiles=h2`
- **构建检查**：`mvn -q compile`
- **运行测试**：`mvn test`

## 2. 边界与协作约束

- **契约同步**：新增或修改对外 API 时，必须先更新 `contracts/trade-center-openapi.yaml`，再修改控制器实现。
- **金额与并发安全**：所有金额一律使用整数“分（cents）”，严禁浮点运算；状态流转采用条件更新与幂等唯一键保护。
- **端别隔离与鉴权**：明确区分 B端管理端（`/api/admin/v1/**`）与交易端/回调（`/api/trade/v1/**`）路由边界。
- **SQL 双方言兼容**：Flyway DDL 与 MyBatis XML 避免使用特定方言函数和原生 `JSON` 列类型，保证 MySQL 8.0 与 H2 `MODE=MySQL` 一致运行。
