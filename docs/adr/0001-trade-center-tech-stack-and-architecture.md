# ADR-0001: 交易中心技术栈选型与多渠道架构设计

- **状态**：Accepted
- **日期**：2026-12-07

## 背景与问题（Context）

需要从零构建一套支持 **6 种会员卡（普通月/季/年卡 + 连续包月/包季/包年卡）** 与 **4 种支付渠道（支付宝、微信支付、Apple IAP、Google Play）** 的交易中心后台与前端管理台。系统需满足：
1. 明确要求：后端采用 Spring Boot + MyBatis + MySQL，前端采用 React + Ant Design。
2. 交易资金与权益涉及强一致性、幂等性，以及传统直连支付（支付宝/微信）与海外应用商店内购（Apple/Google）在“下单-验单-续费-退款”流程上的显著差异。

## 备选方案（Options Considered）

1. **方案 A（采用）**：Spring Boot 3.3.5 (Java 17) + MyBatis 3.0.3 + Flyway + MySQL 8.0（附带 `h2` 兼容 Profile），网关层采用策略模式 `PaymentChannelGateway`，金额统一使用 `BIGINT` 分（cents），前后端以 OpenAPI 3.1 契约驱动。
2. **方案 B**：在控制层/Service 中按渠道 `if/else` 编写逻辑，使用 `DECIMAL` 传递金额，或强依赖外部真实商户沙箱才能运行测试。

## 最终决策（Decision）

采用 **方案 A**：

1. **后端栈**：Spring Boot 3.3.5 + Java 17 + MyBatis 3.0.3 + Flyway + MySQL 8.0；使用 Java 17 `record` 作为 DTO、显式 Getter/Setter 实体类，规避注解处理器兼容性风险。
2. **前端栈**：React 18 + TypeScript + Vite 6 + Ant Design 5 + Axios + Day.js；金额在前端表单按“元”输入，提交时统一转为整数“分”，杜绝浮点精度误差。
3. **四渠道策略抽象（`PaymentChannelGateway`）**：将 `ALIPAY`、`WECHAT_PAY`、`APPLE_IAP`、`GOOGLE_PLAY` 统一抽象为下单参数构造、回调验签解析、IAP 票据核销、退款执行与自动续费解约 5 个标准能力；支持 `sandbox_mode` 开关，使系统在无真实商户证书时即可完成全链路验证，生产接入只需替换签名校验与 HTTP 客户端实现。
4. **事务与幂等**：下单基于 `idempotency_key` 唯一索引防重；回调基于 `(channel, event_id)` 唯一索引防重；支付履约与权益顺延、订阅激活在同一数据库事务中完成。
5. **契约先行与双数据库 Profile**：以 [contracts/trade-center-openapi.yaml](../../contracts/trade-center-openapi.yaml) 为单一事实来源；默认 Profile 对接 MySQL 8.0（配合根目录 `docker-compose.yml`），并配置 `h2` Profile 运行同一套 Flyway SQL，保障离线/CI 自动化测试零外部依赖运行。

## 影响与后果（Consequences）

- **正面收益**：架构边界清晰，新增支付渠道只需新增一个 `PaymentChannelGateway` 实现类与渠道配置记录；B端后台可直接在沙箱模式下完成下单、回调、续费、退款全流程演示与回归验证。
- **代价与风险**：为保持 Flyway DDL 与 MyBatis SQL 同时兼容 MySQL 8.0 和 H2 `MODE=MySQL`，扩展字段采用 `TEXT` 存储 JSON 文本而非 MySQL 原生 `JSON` 列类型；生产对接真实四渠道网关时需按需补齐 RSA2/AEAD_AES_256_GCM/JWS/Google OAuth2 验签与远程调用细节。
