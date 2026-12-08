# ADR-0002: C端交易后端四层 DDD 架构与三方支付防腐层（ACL）设计

- **状态**：Accepted
- **日期**：2026-12-08

## 背景与问题（Context）

随着交易中心从 B端运营管理向 **C端多平台客户端（iOS / Android / Web）** 延伸，交易链路面临更复杂的核心业务不变式与外部集成风险：
1. **领域规则复杂**：包括多币种/整数分计算、首期特惠防薅资格（每用户每周期限 1 次）、同款连续包期防重购、订单状态机与跨用户越权隔离、权益顺延与订阅生命周期一致。
2. **三方支付高度异构且暂不接真实生产密钥**：支付宝、微信支付、Apple IAP、Google Play 的协议差异巨大，直接把渠道 SDK 模型渗入业务层会导致强耦合与难以测试。

## 备选方案（Options Considered）

1. **方案 A（采用）**：采用 **四层六边形 DDD（`interfaces` / `application` / `domain` / `infrastructure`）** + **防腐层 `ThirdPartyPaymentPort`** + **事务性 Outbox（`tc_trade_event_outbox`）**，并在 `infrastructure/payment/` 提供四个职责完备、内部留白 TODO 接入点的标准空实现客户端。
2. **方案 B**：继续沿用扁平 Transaction Script（在 Controller/Service 中直接拼装 SQL 与渠道参数），把三方支付参数直接耦合到应用服务中。

## 最终决策（Decision）

采用 **方案 A**：

1. **严格依赖倒置（Clean DDD）**：`com.kapp.trade.domain.*` 保持纯 Java 17，零引入 Spring、MyBatis 或 Servlet API；仓储接口与三方支付接口均定义为领域端口，由 `infrastructure` 实现。
2. **聚合根守护不变式**：`TradeOrderAggregate`、`SubscriptionAggregate`、`UserEntitlementAggregate` 封装所有状态流转与归属权校验，防止非法跨态更新。
3. **防腐层标准空实现（ACL Stubs）**：`AlipayThirdPartyClient`、`WechatPayThirdPartyClient`、`AppleIapThirdPartyClient`、`GooglePlayThirdPartyClient` 统一实现 `ThirdPartyPaymentPort`（预下单、查单、关单、IAP 验单、Webhook 解析、解约、退款），返回规范化沙箱/桩结构并标注 `// TODO [...]` SDK 挂载点，后续只需替换对应 Client 内部实现即可无感切换生产通道。
4. **事务性 Outbox**：每次状态变更产生的领域事件通过 `OutboxDomainEventPublisher` 在同一本地事务中落盘 `tc_trade_event_outbox`，为后续接入 Kafka/RocketMQ 提供可靠投递基础。

## 影响与后果（Consequences）

- **正面收益**：核心交易规则可脱离 Spring 容器直接进行毫秒级纯 Java 单元测试；三方支付渠道替换与后续客户端（iOS/Android）接入成本极低。
- **代价与风险**：短期内仓库同时存在既有 B端服务包（`service`/`controller`）与新 C端 DDD 包（`domain`/`application`/`infrastructure`/`interfaces`），需通过清晰边界约束逐步向 DDD 统一演进。
