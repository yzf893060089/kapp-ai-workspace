# Feature Spec: C端会员卡交易后端服务（DDD 架构）

- **状态**：Done
- **日期**：2026-12-08
- **涉及端 / 模块**：`[x] apps/server` | `[ ] apps/admin` | `[ ] apps/mobile` | `[x] contracts/` | `[ ] packages/`

## 1. 背景与目标

基于标准 **四层六边形 DDD（Domain-Driven Design）** 架构，为后续 Android / iOS / Web 等 C端客户端建设高内聚、强不变式保护、与三方支付 SDK 完全解耦的会员卡交易后端服务（`/api/capp/v1/**`），同时保持既有 B端管理后台（`/api/admin/v1/**`）100% 兼容运行。

- **目标 1（标准 DDD 分层与纯领域模型）**：建立 `interfaces` -> `application` -> `domain` <- `infrastructure` 四层结构，`domain` 层零框架依赖，沉淀 `Money` 值对象、`TradeOrderAggregate`、`SubscriptionAggregate`、`UserEntitlementAggregate` 及 `IntroOfferEligibilityPolicy`。
- **目标 2（防首期特惠反复薅羊毛）**：通过 `tc_user_intro_offer_usage` 与 `IntroOfferEligibilityPolicy`，保障同一用户在同一周期（月/季/年）仅可享受一次连续包期首期特惠价，之后自动展示与结算标准续费价。
- **目标 3（三方支付防腐层 ACL 与空实现封装）**：定义纯领域接口 `ThirdPartyPaymentPort` 与 `ThirdPartyPaymentRouter`，在基础设施层封装支付宝、微信支付、Apple IAP、Google Play 四个标准空实现适配器（`AlipayThirdPartyClient`、`WechatPayThirdPartyClient`、`AppleIapThirdPartyClient`、`GooglePlayThirdPartyClient`），清晰标注真实 SDK 接入点，并保证当前联调与单测确定性运行。
- **目标 4（事务性 Outbox 与超时闭环）**：引入 `tc_trade_event_outbox` 保证业务状态变更与领域事件持久化原子性；提供订单超时自动关闭定时任务、主动查单补偿（`sync-status`）与恢复购买（`restore`）能力。

## 2. 非目标（Non-Goals）

- 不包含原生 Android / iOS 客户端代码实现。
- 不接入真实商户私钥、微信 APIv3 证书、Apple App Store Server 私钥或 Google Service Account（保留清晰 TODO 接入点与空实现桩）。
- 不改造既有 B端 `/api/admin/v1/**` 已有页面与交互。

## 3. 用户场景与验收标准

- [x] **场景 1（平台感知商品目录与首期特惠策略）**：`GET /api/capp/v1/plans` 根据 `X-Client-Platform`（如 `IOS` 仅返回 `APPLE_IAP`，`ANDROID` 返回 `ALIPAY` / `WECHAT_PAY` / `GOOGLE_PLAY`）与 `X-User-Id` 过滤渠道并计算用户是否仍享首期特惠价；一旦用户使用过某周期的连续包期首期价，再次查询同周期自动切换为续费价。
- [x] **场景 2（C端幂等下单与防越权取消）**：`POST /api/capp/v1/orders` 支持 `idempotencyKey` 防重并防止同一用户重复开通同款有效连续包期；`POST /api/capp/v1/orders/{orderNo}/cancel` 校验归属权（跨用户返回 403 `FORBIDDEN`）并关闭待支付订单。
- [x] **场景 3（四渠道 ACL 空实现联调与幂等履约）**：四渠道 ACL 均完整实现 `prepay` / `queryOrder` / `closeOrder` / `verifyIapReceipt` / `parseWebhook` / `cancelAgreement` / `refund`；支付成功后事务性更新订单、权益、连续包期订阅、首期资格记录并落盘 `tc_trade_event_outbox` 事件。
- [x] **场景 4（Apple / Google IAP 核销与恢复购买）**：支持 `/api/capp/v1/iap/apple/verify`、`/api/capp/v1/iap/google/verify` 及 `/api/capp/v1/iap/restore`。
- [x] **场景 5（自助取消自动续费与主动状态同步）**：用户可通过 `/api/capp/v1/subscriptions/{subscriptionNo}/cancel` 取消自己的连续包期订阅（跨用户拒绝）；支持 `/api/capp/v1/orders/{orderNo}/sync-status` 查单同步及超时订单自动关单。

## 4. 技术方案与边界

- **分层包结构**：`com.kapp.trade.{domain, application, infrastructure, interfaces}`。
- **新增表结构（`V3__add_capp_ddd_tables.sql`）**：`tc_trade_event_outbox`、`tc_user_intro_offer_usage`。
- **OpenAPI 契约**：同步更新 [contracts/trade-center-openapi.yaml](../../contracts/trade-center-openapi.yaml)。

## 5. 风险与开放问题

- **与既有 B端 Service 共存**：既有 B端代码位于 `com.kapp.trade.mapper` / `service` / `controller`，新 C端 DDD 分层共用底层 `tc_*` 表且通过 `@MapperScan` 扫描两套 Mapper 包，互不干扰。
