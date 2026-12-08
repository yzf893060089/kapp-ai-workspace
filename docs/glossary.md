# 领域术语表（Glossary）

统一业务概念、代码命名与文档表述，避免同一概念在代码和对话中出现多种叫法。

| 术语（中文） | 英文 / 代码标识 | 定义与边界说明 |
| :--- | :--- | :--- |
| 需求规格 | `Spec` | 位于 `specs/` 的需求与验收契约文档 |
| 架构决策记录 | `ADR` | 位于 `docs/adr/` 的不可变关键技术决策文档 |
| B端管理后台 | `apps/admin` | 面向运营与管理员的 Web 管理后台应用 |
| APP端 | `apps/mobile` | 面向终端用户的移动端应用 |
| 后端服务端 | `apps/server` | 核心业务逻辑、数据存储与 API 提供方 |
| 接口契约 | `Contract` / `contracts/` | 服务端与各客户端共同遵循的 API/Schema 单一事实来源 |
| 会员卡商品 | `MembershipPlan` / `SKU` | 对应 `tc_membership_plan`，区分 `ONE_TIME` 与 `AUTO_RENEW` |
| 计费模式 | `BillingMode` | `ONE_TIME`（普通单次购买）或 `AUTO_RENEW`（连续自动续费） |
| 会员权益 | `Entitlement` | 对应 `tc_user_entitlement`，记录用户有效 VIP 等级与起止有效期 |
| 幂等键 | `IdempotencyKey` | 下单防重键或 `(channel, event_id)` 回调事件去重键 |
| 渠道异步回调 | `Webhook` / `ASSN v2` / `RTDN` | 支付宝/微信异步通知、Apple App Store Server Notifications v2、Google Play Real-time Developer Notifications |
| 聚合根 | `Aggregate` | DDD 中守护业务不变式的一致性边界对象（如 `TradeOrderAggregate`、`SubscriptionAggregate`） |
| 值对象 | `Value Object` | 无独立标识的不可变业务对象（如 `Money`） |
| 防腐层 | `ACL` / `ThirdPartyPaymentPort` | 隔离外部支付宝/微信/Apple/Google 异构协议的领域适配边界 |
| 事务性发件箱 | `Transactional Outbox` | 位于 `tc_trade_event_outbox`，与业务表同事务落盘的领域事件表 |
| 首期特惠资格 | `IntroOfferEligibility` | 控制同一用户同一计费周期仅可享受 1 次连续包期首期优惠价的领域策略 |
