# 后端服务端（apps/server）— 5 分钟看懂 DDD 代码结构

基于 **Spring Boot 3.3.5 + Java 17 + MyBatis 3.0.3 + Flyway + MySQL 8.0** 构建，全端（B端管理后台 + C端客户端 + 渠道回调）已统一收口到一套标准的**四层六边形 DDD 架构**。

---

## 1. 四层目录导航（从外到内）

```text
com.kapp.trade
├── interfaces/                 # 【第1层：接入层】极薄 HTTP Controller，只做参数解析与响应封装
│   ├── admin/                  # B端管理后台接口（/api/admin/v1/**）
│   └── client/                 # C端收银台 & 渠道异步回调接口（/api/capp/v1/**, /api/trade/v1/**）
│
├── application/                # 【第2层：应用层】业务用例编排、事务边界、定时调度
│   ├── dto/                    # AdminDtos（B端）与 ClientDtos（C端）
│   ├── service/                # 7 个内聚应用服务（下单/履约/订阅/退款/回调/商品/概览）
│   └── job/                    # 定时任务（OrderTimeoutJob 超时关单）
│
├── domain/                     # 【第3层：纯领域层】零 Spring/MyBatis/Web 依赖，守护业务不变式
│   ├── enums/                  # 13 个领域枚举（渠道、订单状态、计费模式等）
│   ├── model/                  # 值对象(Money)、异常(TradeException)、事件、三大聚合根
│   ├── service/                # 纯领域策略（首期特惠防薅、定价计算、平台渠道合规过滤）
│   └── port/                   # 依赖倒置端口（仓储接口 + 三方支付防腐层 ThirdPartyPaymentPort）
│
└── infrastructure/             # 【第4层：基础设施层】实现 domain/port 定义的端口
    ├── payment/                # 四大三方支付 ACL 空实现适配器（支付宝/微信/Apple/Google）
    ├── event/                  # OutboxEventPublisher（事务性发件箱写 tc_trade_event_outbox）
    └── persistence/
        ├── po/                 # MyBatis 数据库实体（与 tc_* 表一一对应）
        ├── mapper/             # MyBatis @Mapper 接口（对应 resources/mapper/*.xml）
        └── repository/         # 实现 domain/port 仓储接口，完成 PO ↔ 聚合根 转换
```

---

## 2. 想改某个功能，直接看哪个文件？

| 我想了解 / 修改什么 | 直接打开哪个文件 |
| :--- | :--- |
| **下单流程、幂等防重、防重复订阅** | [TradeOrderAppService.java](src/main/java/com/kapp/trade/application/service/TradeOrderAppService.java) → `checkout()` |
| **支付成功后的权益发放 & 订阅激活** | [FulfillmentAppService.java](src/main/java/com/kapp/trade/application/service/FulfillmentAppService.java) → `fulfillPaidOrder()` |
| **首期特惠防薅规则 / 平台渠道限制** | [IntroOfferPolicy.java](src/main/java/com/kapp/trade/domain/service/IntroOfferPolicy.java) / [PlatformChannelPolicy.java](src/main/java/com/kapp/trade/domain/service/PlatformChannelPolicy.java) |
| **订单状态机与归属权校验** | [TradeOrderAggregate.java](src/main/java/com/kapp/trade/domain/model/TradeOrderAggregate.java) |
| **连续包期续费 / 解约规则** | [SubscriptionAggregate.java](src/main/java/com/kapp/trade/domain/model/SubscriptionAggregate.java) |
| **接入真实支付宝/微信/Apple/Google SDK** | `infrastructure/payment/` 下对应的 `*PaymentClient.java`（搜索 `// TODO`） |
| **退款与权益扣减** | [RefundAppService.java](src/main/java/com/kapp/trade/application/service/RefundAppService.java) |
| **渠道回调幂等去重** | [WebhookAppService.java](src/main/java/com/kapp/trade/application/service/WebhookAppService.java) |

---

## 3. 常用命令

- **零依赖运行单测与打包**：`mvn clean test package`
- **零依赖 H2 本地启动**：`mvn spring-boot:run -Dspring-boot.run.profiles=h2`
- **连接 MySQL 8.0 启动**：先在根目录启动 MySQL，再运行 `mvn spring-boot:run`
