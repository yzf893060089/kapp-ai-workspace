# Feature Spec: 会员卡交易中心与后台管理（Trade Center）

- **状态**：Done
- **日期**：2026-12-07
- **涉及端 / 模块**：`[x] apps/server` | `[x] apps/admin` | `[ ] apps/mobile` | `[x] contracts/` | `[ ] packages/`

## 1. 背景与目标

为平台搭建一套生产级的**会员卡交易中心及 B端管理后台**，统一承载会员卡商品售卖、多渠道收单、连续包期订阅与自动续费、用户会员权益发放、退款逆向扣减以及渠道回调审计。

- **目标 1（商品与定价体系）**：支持 6 类标准会员卡 SKU（普通月卡/季卡/年卡 + 连续包月/包季/包年卡），支持原价、首期/售价、续费价及渠道差异化 SKU 映射。
- **目标 2（四渠道统一收单与回调）**：通过统一支付网关抽象层，支持支付宝（Alipay）、微信支付（WeChat Pay）、Apple IAP（StoreKit 2 / ASSN v2）、Google Play Billing（RTDN），并内置可切换的沙箱模拟联调模式。
- **目标 3（交易闭环与幂等一致性）**：实现下单防重（`idempotencyKey`）、回调验签与事件去重（`(channel, event_id)`）、事务性权益顺延、连续包期续费/解约、退款与权益逆向扣减。
- **目标 4（B端可视化管理后台）**：基于 React 18 + Ant Design 5 提供交易概览、会员卡管理与渠道映射、订单查询与沙箱下单模拟器、连续包期管理、会员权益台账、退款管理、支付渠道配置及回调审计日志。

## 2. 非目标（Non-Goals）

- 不包含 `apps/mobile` 原生 iOS/Android 客户端 UI 页面实现（但提供完整 `/api/trade/v1/**` 下单与 IAP 验单契约及接口）。
- 不在代码中硬编码真实商户私钥/证书；生产签名密钥由环境变量注入，本地/演示默认启用可配置的沙箱网关模式。
- 不包含复杂营销优惠券、分账或清结算对账文件导出功能（预留扩展点）。

## 3. 用户场景与验收标准

- [x] **场景 1（6 种会员卡初始化与管理）**：系统初始化后即预置普通月/季/年卡与连续包月/包季/包年卡共 6 个会员卡及 4 渠道映射；运营可在后台新增/编辑会员卡、切换上下架状态、配置各渠道外部 Product ID / Base Plan ID 与渠道价格。
- [x] **场景 2（幂等下单与四渠道支付参数生成）**：携带相同 `idempotencyKey` 重复下单返回同一笔订单号；分别使用 `ALIPAY`、`WECHAT_PAY`、`APPLE_IAP`、`GOOGLE_PLAY` 下单时返回对应渠道所需参数（orderStr/prepay_id/productId+appAccountToken/basePlanId）。
- [x] **场景 3（异步回调幂等履约与权益顺延）**：支付成功回调触发后，订单流转为 `PAID`，用户权益按当前有效期自动顺延对应天数；重复投递相同 `(channel, event_id)` 回调时返回 `IGNORED_DUPLICATE` 且不重复发放天数。
- [x] **场景 4（连续包期订阅与续期/解约）**：购买 `AUTO_RENEW` 会员卡支付成功后自动创建 `ACTIVE` 订阅；触发续期扣款生成 `AUTO_RENEWAL` 订单并累加 `renewalCount` 与权益天数；关闭自动续费后订阅转为 `CANCELLED` 且保留当前已购周期权益。
- [x] **场景 5（Apple IAP / Google Play 验单与通知）**：调用 `/api/trade/v1/iap/apple/verify` 与 `/api/trade/v1/iap/google/verify` 可完成端内购买核销履约，并支持 ASSN v2 / RTDN 通知处理。
- [x] **场景 6（退款与权益逆向回收）**：对已支付订单发起合法金额退款后生成退款单、订单更新为 `REFUNDED`（或部分退款），勾选回收权益时自动扣减对应天数；超额退款被拒绝。

## 4. 技术方案与边界

- **后端（`apps/server`）**：Spring Boot 3.3.5 + Java 17 + MyBatis 3.0.3 + MySQL 8.0 + Flyway（同步提供 `h2` 兼容内存库 Profile 便于零依赖单测与 E2E）。
- **前端（`apps/admin`）**：React 18 + TypeScript + Vite 6 + Ant Design 5。
- **契约（`contracts/trade-center-openapi.yaml`）**：OpenAPI 3.1 统一定义金额单位为整数“分（cents）”，响应统一信封 `ApiResponse<T>` 与 `PageResult<T>`。
- **核心表结构**：`tc_membership_plan`、`tc_plan_channel_mapping`、`tc_trade_order`、`tc_payment_transaction`、`tc_subscription`、`tc_user_entitlement`、`tc_refund_order`、`tc_channel_webhook_log`、`tc_channel_config`。

## 5. 风险与开放问题

- **跨渠道退款差异**：Apple IAP 不支持商户服务端主动调用退款 API（需用户在 Apple 侧申请并通过 ASSN v2 `REFUND` 事件通知服务端），后台在对接 Apple 通道时需明确提示或在沙箱模式下模拟退款通知。
- **MySQL 与 H2 SQL 方言兼容**：Flyway DDL 与 MyBatis XML 避免使用特定方言函数及 `JSON` 专用列类型，保证同一套 SQL 在 MySQL 8.0 与 H2 MySQL 模式下行为一致。
