-- 1. Seed 6 Membership Plans (3 ONE_TIME + 3 AUTO_RENEW)
INSERT INTO tc_membership_plan
(id, plan_code, plan_name, description, billing_mode, period_type, duration_days, list_price_cents, sale_price_cents, renew_price_cents, currency, status, sort_order, version, created_at, updated_at)
VALUES
(1, 'VIP_MONTH_ONCE', '普通月卡', '单次购买 30 天全站会员权益，到期不自动扣费', 'ONE_TIME', 'MONTHLY', 30, 3000, 2500, NULL, 'CNY', 'ON_SALE', 10, 0, '2026-12-01 10:00:00', '2026-12-01 10:00:00'),
(2, 'VIP_QUARTER_ONCE', '普通季卡', '单次购买 90 天全站会员权益，性价比推荐', 'ONE_TIME', 'QUARTERLY', 90, 9000, 6800, NULL, 'CNY', 'ON_SALE', 20, 0, '2026-12-01 10:00:00', '2026-12-01 10:00:00'),
(3, 'VIP_YEAR_ONCE', '普通年卡', '单次购买 365 天全站会员权益，尊享全年特权', 'ONE_TIME', 'YEARLY', 365, 36000, 22800, NULL, 'CNY', 'ON_SALE', 30, 0, '2026-12-01 10:00:00', '2026-12-01 10:00:00'),
(4, 'VIP_MONTH_AUTO', '连续包月卡', '首期特惠 15 元，到期按 19 元/月自动续费，随时可取消', 'AUTO_RENEW', 'MONTHLY', 30, 3000, 1500, 1900, 'CNY', 'ON_SALE', 40, 0, '2026-12-01 10:00:00', '2026-12-01 10:00:00'),
(5, 'VIP_QUARTER_AUTO', '连续包季卡', '首期特惠 48 元，到期按 58 元/季自动续费，随时可取消', 'AUTO_RENEW', 'QUARTERLY', 90, 9000, 4800, 5800, 'CNY', 'ON_SALE', 50, 0, '2026-12-01 10:00:00', '2026-12-01 10:00:00'),
(6, 'VIP_YEAR_AUTO', '连续包年卡', '首期特惠 168 元，到期按 198 元/年自动续费，全年省心', 'AUTO_RENEW', 'YEARLY', 365, 36000, 16800, 19800, 'CNY', 'ON_SALE', 60, 0, '2026-12-01 10:00:00', '2026-12-01 10:00:00');

-- 2. Seed 4 Channel Configurations
INSERT INTO tc_channel_config
(channel, display_name, enabled, sandbox_mode, supports_auto_renew, app_id, merchant_or_bundle_id, notify_url, extra_config_json, updated_by, updated_at)
VALUES
('ALIPAY', '支付宝 Alipay', 1, 1, 1, '2026001122334455', '2088102199887766', '/api/trade/v1/webhooks/alipay', '{"signType":"RSA2","gateway":"https://openapi-sandbox.dl.alipaydev.com/gateway.do","productCode":"GENERAL_WITHHOLDING"}', 'system', '2026-12-01 10:00:00'),
('WECHAT_PAY', '微信支付 WeChat Pay', 1, 1, 1, 'wx8899aabbccddeeff', '1600008899', '/api/trade/v1/webhooks/wechat', '{"apiVersion":"v3","entrustTemplateId":"12889901","currency":"CNY"}', 'system', '2026-12-01 10:00:00'),
('APPLE_IAP', 'Apple App Store IAP', 1, 1, 1, 'com.kapp.membership', '6478123456', '/api/trade/v1/webhooks/apple', '{"environment":"Sandbox","assnVersion":"v2","bundleId":"com.kapp.membership"}', 'system', '2026-12-01 10:00:00'),
('GOOGLE_PLAY', 'Google Play Billing', 1, 1, 1, 'com.kapp.membership', 'gp-pubsub-rtdn-topic', '/api/trade/v1/webhooks/google', '{"packageName":"com.kapp.membership","rtdnSubscription":"projects/kapp/subscriptions/play-rtdn"}', 'system', '2026-12-01 10:00:00');

-- 3. Seed Channel SKU Mappings (6 Plans x 4 Channels = 24 Mappings)
INSERT INTO tc_plan_channel_mapping
(plan_id, channel, external_product_id, external_base_plan_id, external_offer_id, channel_price_cents, currency, enabled, created_at, updated_at)
VALUES
(1, 'ALIPAY', 'VIP_MONTH_ONCE', NULL, NULL, 2500, 'CNY', 1, '2026-12-01 10:00:00', '2026-12-01 10:00:00'),
(1, 'WECHAT_PAY', 'VIP_MONTH_ONCE', NULL, NULL, 2500, 'CNY', 1, '2026-12-01 10:00:00', '2026-12-01 10:00:00'),
(1, 'APPLE_IAP', 'com.kapp.vip.month.once', NULL, NULL, 2500, 'CNY', 1, '2026-12-01 10:00:00', '2026-12-01 10:00:00'),
(1, 'GOOGLE_PLAY', 'vip_once_month', NULL, NULL, 2500, 'CNY', 1, '2026-12-01 10:00:00', '2026-12-01 10:00:00'),

(2, 'ALIPAY', 'VIP_QUARTER_ONCE', NULL, NULL, 6800, 'CNY', 1, '2026-12-01 10:00:00', '2026-12-01 10:00:00'),
(2, 'WECHAT_PAY', 'VIP_QUARTER_ONCE', NULL, NULL, 6800, 'CNY', 1, '2026-12-01 10:00:00', '2026-12-01 10:00:00'),
(2, 'APPLE_IAP', 'com.kapp.vip.quarter.once', NULL, NULL, 6800, 'CNY', 1, '2026-12-01 10:00:00', '2026-12-01 10:00:00'),
(2, 'GOOGLE_PLAY', 'vip_once_quarter', NULL, NULL, 6800, 'CNY', 1, '2026-12-01 10:00:00', '2026-12-01 10:00:00'),

(3, 'ALIPAY', 'VIP_YEAR_ONCE', NULL, NULL, 22800, 'CNY', 1, '2026-12-01 10:00:00', '2026-12-01 10:00:00'),
(3, 'WECHAT_PAY', 'VIP_YEAR_ONCE', NULL, NULL, 22800, 'CNY', 1, '2026-12-01 10:00:00', '2026-12-01 10:00:00'),
(3, 'APPLE_IAP', 'com.kapp.vip.year.once', NULL, NULL, 22800, 'CNY', 1, '2026-12-01 10:00:00', '2026-12-01 10:00:00'),
(3, 'GOOGLE_PLAY', 'vip_once_year', NULL, NULL, 22800, 'CNY', 1, '2026-12-01 10:00:00', '2026-12-01 10:00:00'),

(4, 'ALIPAY', 'VIP_MONTH_AUTO', 'ALIPAY_AGREEMENT_MONTH', NULL, 1500, 'CNY', 1, '2026-12-01 10:00:00', '2026-12-01 10:00:00'),
(4, 'WECHAT_PAY', 'VIP_MONTH_AUTO', 'WX_ENTRUST_MONTH', NULL, 1500, 'CNY', 1, '2026-12-01 10:00:00', '2026-12-01 10:00:00'),
(4, 'APPLE_IAP', 'com.kapp.vip.month.auto', 'sub_group_vip', 'intro_month_15', 1500, 'CNY', 1, '2026-12-01 10:00:00', '2026-12-01 10:00:00'),
(4, 'GOOGLE_PLAY', 'vip_subscription', 'month-auto', 'intro-first-month', 1500, 'CNY', 1, '2026-12-01 10:00:00', '2026-12-01 10:00:00'),

(5, 'ALIPAY', 'VIP_QUARTER_AUTO', 'ALIPAY_AGREEMENT_QUARTER', NULL, 4800, 'CNY', 1, '2026-12-01 10:00:00', '2026-12-01 10:00:00'),
(5, 'WECHAT_PAY', 'VIP_QUARTER_AUTO', 'WX_ENTRUST_QUARTER', NULL, 4800, 'CNY', 1, '2026-12-01 10:00:00', '2026-12-01 10:00:00'),
(5, 'APPLE_IAP', 'com.kapp.vip.quarter.auto', 'sub_group_vip', 'intro_quarter_48', 4800, 'CNY', 1, '2026-12-01 10:00:00', '2026-12-01 10:00:00'),
(5, 'GOOGLE_PLAY', 'vip_subscription', 'quarter-auto', 'intro-first-quarter', 4800, 'CNY', 1, '2026-12-01 10:00:00', '2026-12-01 10:00:00'),

(6, 'ALIPAY', 'VIP_YEAR_AUTO', 'ALIPAY_AGREEMENT_YEAR', NULL, 16800, 'CNY', 1, '2026-12-01 10:00:00', '2026-12-01 10:00:00'),
(6, 'WECHAT_PAY', 'VIP_YEAR_AUTO', 'WX_ENTRUST_YEAR', NULL, 16800, 'CNY', 1, '2026-12-01 10:00:00', '2026-12-01 10:00:00'),
(6, 'APPLE_IAP', 'com.kapp.vip.year.auto', 'sub_group_vip', 'intro_year_168', 16800, 'CNY', 1, '2026-12-01 10:00:00', '2026-12-01 10:00:00'),
(6, 'GOOGLE_PLAY', 'vip_subscription', 'year-auto', 'intro-first-year', 16800, 'CNY', 1, '2026-12-01 10:00:00', '2026-12-01 10:00:00');

-- 4. Seed Sample Subscriptions
INSERT INTO tc_subscription
(id, subscription_no, user_id, plan_id, plan_code, plan_name, period_type, channel, external_agreement_no, status, auto_renew_enabled, current_period_start, current_period_end, next_billing_at, renew_price_cents, currency, renewal_count, cancel_reason, cancelled_at, version, created_at, updated_at)
VALUES
(1, 'SUB202612020001', 'u_1001', 4, 'VIP_MONTH_AUTO', '连续包月卡', 'MONTHLY', 'ALIPAY', 'ALI_AGR_202612020001', 'ACTIVE', 1, '2026-12-02 11:00:00', '2027-01-01 11:00:00', '2027-01-01 11:00:00', 1900, 'CNY', 1, NULL, NULL, 0, '2026-12-02 11:00:00', '2026-12-02 11:00:00'),
(2, 'SUB202612040002', 'u_1003', 6, 'VIP_YEAR_AUTO', '连续包年卡', 'YEARLY', 'APPLE_IAP', 'APPLE_ORIG_TX_900012', 'ACTIVE', 1, '2026-12-04 16:30:00', '2027-12-04 16:30:00', '2027-12-04 16:30:00', 19800, 'CNY', 0, NULL, NULL, 0, '2026-12-04 16:30:00', '2026-12-04 16:30:00'),
(3, 'SUB202612050003', 'u_1004', 5, 'VIP_QUARTER_AUTO', '连续包季卡', 'QUARTERLY', 'GOOGLE_PLAY', 'GP_TOKEN_88776655', 'CANCELLED', 0, '2026-12-05 09:20:00', '2027-03-05 09:20:00', NULL, 5800, 'CNY', 0, '用户主动关闭自动续费', '2026-12-06 18:00:00', 0, '2026-12-05 09:20:00', '2026-12-06 18:00:00');

-- 5. Seed Sample Orders across all 4 Channels
INSERT INTO tc_trade_order
(id, order_no, user_id, user_nickname, plan_id, plan_code, plan_name, billing_mode, period_type, duration_days, order_type, subscription_id, channel, amount_cents, currency, order_status, channel_trade_no, idempotency_key, paid_at, expire_at, closed_at, remark, version, created_at, updated_at)
VALUES
(1, 'ORD202612020001', 'u_1001', '林晓峰', 4, 'VIP_MONTH_AUTO', '连续包月卡', 'AUTO_RENEW', 'MONTHLY', 30, 'INITIAL_PURCHASE', 1, 'ALIPAY', 1500, 'CNY', 'PAID', '202612022200140001', 'seed_idem_001', '2026-12-02 11:00:05', '2026-12-02 11:30:00', NULL, '沙箱首单连续包月', 0, '2026-12-02 11:00:00', '2026-12-02 11:00:05'),
(2, 'ORD202612030002', 'u_1002', '陈思涵', 2, 'VIP_QUARTER_ONCE', '普通季卡', 'ONE_TIME', 'QUARTERLY', 90, 'INITIAL_PURCHASE', NULL, 'WECHAT_PAY', 6800, 'CNY', 'PAID', '4200002401202612030002', 'seed_idem_002', '2026-12-03 14:15:10', '2026-12-03 14:45:00', NULL, '微信支付购买普通季卡', 0, '2026-12-03 14:15:00', '2026-12-03 14:15:10'),
(3, 'ORD202612040003', 'u_1003', 'Alex Chen', 6, 'VIP_YEAR_AUTO', '连续包年卡', 'AUTO_RENEW', 'YEARLY', 365, 'INITIAL_PURCHASE', 2, 'APPLE_IAP', 16800, 'CNY', 'PAID', 'APPLE_TX_900012', 'seed_idem_003', '2026-12-04 16:30:12', '2026-12-04 17:00:00', NULL, 'iOS StoreKit2 订阅购买', 0, '2026-12-04 16:30:00', '2026-12-04 16:30:12'),
(4, 'ORD202612050004', 'u_1004', 'Grace Liu', 5, 'VIP_QUARTER_AUTO', '连续包季卡', 'AUTO_RENEW', 'QUARTERLY', 90, 'INITIAL_PURCHASE', 3, 'GOOGLE_PLAY', 4800, 'CNY', 'PAID', 'GPA.3311-2244-5566-77889', 'seed_idem_004', '2026-12-05 09:20:08', '2026-12-05 09:50:00', NULL, 'Google Play Billing 购买', 0, '2026-12-05 09:20:00', '2026-12-05 09:20:08'),
(5, 'ORD202612060005', 'u_1005', '王志远', 1, 'VIP_MONTH_ONCE', '普通月卡', 'ONE_TIME', 'MONTHLY', 30, 'INITIAL_PURCHASE', NULL, 'WECHAT_PAY', 2500, 'CNY', 'REFUNDED', '4200002401202612060005', 'seed_idem_005', '2026-12-06 10:10:05', '2026-12-06 10:40:00', NULL, '误购退款示例单', 0, '2026-12-06 10:10:00', '2026-12-06 11:05:00'),
(6, 'ORD202612070006', 'u_1006', '周雨晴', 3, 'VIP_YEAR_ONCE', '普通年卡', 'ONE_TIME', 'YEARLY', 365, 'INITIAL_PURCHASE', NULL, 'ALIPAY', 22800, 'CNY', 'PENDING_PAY', NULL, 'seed_idem_006', NULL, '2026-12-08 23:00:00', NULL, '待支付订单', 0, '2026-12-07 20:00:00', '2026-12-07 20:00:00');

-- 6. Seed Payment Transactions
INSERT INTO tc_payment_transaction
(tx_no, order_no, channel, tx_type, amount_cents, currency, tx_status, channel_trade_no, channel_buyer_id, raw_request, raw_response, fail_reason, completed_at, created_at, updated_at)
VALUES
('TX202612020001', 'ORD202612020001', 'ALIPAY', 'PAY', 1500, 'CNY', 'SUCCESS', '202612022200140001', '2088002003004001', '{"method":"alipay.trade.app.pay"}', '{"trade_status":"TRADE_SUCCESS"}', NULL, '2026-12-02 11:00:05', '2026-12-02 11:00:00', '2026-12-02 11:00:05'),
('TX202612030002', 'ORD202612030002', 'WECHAT_PAY', 'PAY', 6800, 'CNY', 'SUCCESS', '4200002401202612030002', 'oUpF8uMuAJO_M2pxb1Q9zNjWeS6o', '{"mchid":"1600008899"}', '{"trade_state":"SUCCESS"}', NULL, '2026-12-03 14:15:10', '2026-12-03 14:15:00', '2026-12-03 14:15:10'),
('TX202612040003', 'ORD202612040003', 'APPLE_IAP', 'IAP_VERIFY', 16800, 'CNY', 'SUCCESS', 'APPLE_TX_900012', 'appAccountToken_u1003', '{"productId":"com.kapp.vip.year.auto"}', '{"status":0,"environment":"Sandbox"}', NULL, '2026-12-04 16:30:12', '2026-12-04 16:30:00', '2026-12-04 16:30:12'),
('TX202612050004', 'ORD202612050004', 'GOOGLE_PLAY', 'IAP_VERIFY', 4800, 'CNY', 'SUCCESS', 'GPA.3311-2244-5566-77889', 'obf_u1004', '{"productId":"vip_subscription","basePlanId":"quarter-auto"}', '{"subscriptionState":"SUBSCRIPTION_STATE_ACTIVE"}', NULL, '2026-12-05 09:20:08', '2026-12-05 09:20:00', '2026-12-05 09:20:08'),
('TX202612060005', 'ORD202612060005', 'WECHAT_PAY', 'PAY', 2500, 'CNY', 'SUCCESS', '4200002401202612060005', 'oUpF8uMuAJO_M2pxb1Q9zNjWeS99', '{"mchid":"1600008899"}', '{"trade_state":"SUCCESS"}', NULL, '2026-12-06 10:10:05', '2026-12-06 10:10:00', '2026-12-06 10:10:05'),
('TX202612060006', 'ORD202612060005', 'WECHAT_PAY', 'REFUND', 2500, 'CNY', 'SUCCESS', 'RF4200002401202612060005', NULL, '{"refundAmount":2500}', '{"status":"SUCCESS"}', NULL, '2026-12-06 11:05:00', '2026-12-06 11:04:55', '2026-12-06 11:05:00'),
('TX202612070007', 'ORD202612070006', 'ALIPAY', 'PAY', 22800, 'CNY', 'INIT', NULL, NULL, '{"out_trade_no":"ORD202612070006"}', NULL, NULL, NULL, '2026-12-07 20:00:00', '2026-12-07 20:00:00');

-- 7. Seed User Entitlements
INSERT INTO tc_user_entitlement
(user_id, vip_level, status, effective_start_at, effective_end_at, total_days_granted, last_order_no, version, created_at, updated_at)
VALUES
('u_1001', 'VIP', 'ACTIVE', '2026-12-02 11:00:05', '2027-01-01 11:00:05', 30, 'ORD202612020001', 0, '2026-12-02 11:00:05', '2026-12-02 11:00:05'),
('u_1002', 'VIP', 'ACTIVE', '2026-12-03 14:15:10', '2027-03-03 14:15:10', 90, 'ORD202612030002', 0, '2026-12-03 14:15:10', '2026-12-03 14:15:10'),
('u_1003', 'VIP', 'ACTIVE', '2026-12-04 16:30:12', '2027-12-04 16:30:12', 365, 'ORD202612040003', 0, '2026-12-04 16:30:12', '2026-12-04 16:30:12'),
('u_1004', 'VIP', 'ACTIVE', '2026-12-05 09:20:08', '2027-03-05 09:20:08', 90, 'ORD202612050004', 0, '2026-12-05 09:20:08', '2026-12-05 09:20:08'),
('u_1005', 'VIP', 'REVOKED', '2026-12-06 10:10:05', '2026-12-06 11:05:00', 0, 'ORD202612060005', 0, '2026-12-06 10:10:05', '2026-12-06 11:05:00');

-- 8. Seed Sample Refund Order
INSERT INTO tc_refund_order
(refund_no, order_no, channel, refund_amount_cents, currency, refund_status, reason, operator, revoke_entitlement, channel_refund_no, fail_reason, refunded_at, created_at, updated_at)
VALUES
('RF202612060001', 'ORD202612060005', 'WECHAT_PAY', 2500, 'CNY', 'SUCCESS', '用户反馈重复购买，申请全额退卡', 'admin', 1, 'RF4200002401202612060005', NULL, '2026-12-06 11:05:00', '2026-12-06 11:04:55', '2026-12-06 11:05:00');

-- 9. Seed Sample Webhook Logs
INSERT INTO tc_channel_webhook_log
(event_id, channel, event_type, order_no, subscription_no, verify_status, process_status, payload, error_message, received_at, processed_at)
VALUES
('EVT_ALI_20261202_01', 'ALIPAY', 'PAYMENT_SUCCEEDED', 'ORD202612020001', 'SUB202612020001', 'PASSED', 'PROCESSED', '{"eventId":"EVT_ALI_20261202_01","orderNo":"ORD202612020001","tradeStatus":"TRADE_SUCCESS"}', NULL, '2026-12-02 11:00:04', '2026-12-02 11:00:05'),
('EVT_WX_20261203_01', 'WECHAT_PAY', 'PAYMENT_SUCCEEDED', 'ORD202612030002', NULL, 'PASSED', 'PROCESSED', '{"eventId":"EVT_WX_20261203_01","orderNo":"ORD202612030002","tradeState":"SUCCESS"}', NULL, '2026-12-03 14:15:09', '2026-12-03 14:15:10'),
('EVT_APPLE_20261204_01', 'APPLE_IAP', 'SUBSCRIBED', 'ORD202612040003', 'SUB202612040002', 'PASSED', 'PROCESSED', '{"notificationUUID":"EVT_APPLE_20261204_01","notificationType":"SUBSCRIBED","originalTransactionId":"APPLE_ORIG_TX_900012"}', NULL, '2026-12-04 16:30:11', '2026-12-04 16:30:12'),
('EVT_GP_20261206_01', 'GOOGLE_PLAY', 'SUBSCRIPTION_CANCELED', NULL, 'SUB202612050003', 'PASSED', 'PROCESSED', '{"messageId":"EVT_GP_20261206_01","notificationType":3,"purchaseToken":"GP_TOKEN_88776655"}', NULL, '2026-12-06 17:59:59', '2026-12-06 18:00:00');
