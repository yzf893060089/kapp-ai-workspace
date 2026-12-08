#!/usr/bin/env bash
set -euo pipefail

BASE_URL="${BASE_URL:-http://127.0.0.1:18080}"

echo "1. Checking dashboard overview & 6 seeded membership plans..."
curl -fsS "${BASE_URL}/api/admin/v1/dashboard/overview" | grep -q '"code":"OK"'
PLANS_JSON=$(curl -fsS "${BASE_URL}/api/admin/v1/plans")
echo "${PLANS_JSON}" | grep -q '"VIP_MONTH_ONCE"'
echo "${PLANS_JSON}" | grep -q '"VIP_QUARTER_ONCE"'
echo "${PLANS_JSON}" | grep -q '"VIP_YEAR_ONCE"'
echo "${PLANS_JSON}" | grep -q '"VIP_MONTH_AUTO"'
echo "${PLANS_JSON}" | grep -q '"VIP_QUARTER_AUTO"'
echo "${PLANS_JSON}" | grep -q '"VIP_YEAR_AUTO"'

echo "2. Creating idempotent ALIPAY VIP_MONTH_AUTO order..."
CREATE_PAYLOAD='{"userId":"u_e2e_01","userNickname":"E2E用户","planCode":"VIP_MONTH_AUTO","channel":"ALIPAY","idempotencyKey":"e2e_idem_001"}'
ORDER_RESP=$(curl -fsS -X POST "${BASE_URL}/api/trade/v1/orders" -H "Content-Type: application/json" -d "${CREATE_PAYLOAD}")
ORDER_NO=$(python3 -c 'import json,sys; print(json.loads(sys.stdin.read())["data"]["order"]["orderNo"])' <<< "${ORDER_RESP}")
echo "   Created order: ${ORDER_NO}"

echo "3. Triggering Alipay webhook & verifying idempotent replay..."
WEBHOOK_BODY="{\"eventId\":\"EVT_E2E_ALI_001\",\"orderNo\":\"${ORDER_NO}\",\"trade_status\":\"TRADE_SUCCESS\",\"trade_no\":\"ALI_E2E_9988\"}"
WEBHOOK_1=$(curl -fsS -X POST "${BASE_URL}/api/trade/v1/webhooks/alipay" -H "Content-Type: application/json" -d "${WEBHOOK_BODY}")
echo "${WEBHOOK_1}" | grep -q '"PROCESSED"'
SUB_NO=$(python3 -c 'import json,sys; print(json.loads(sys.stdin.read())["data"]["subscriptionNo"])' <<< "${WEBHOOK_1}")

WEBHOOK_2=$(curl -fsS -X POST "${BASE_URL}/api/trade/v1/webhooks/alipay" -H "Content-Type: application/json" -d "${WEBHOOK_BODY}")
echo "${WEBHOOK_2}" | grep -q '"IGNORED_DUPLICATE"'

echo "4. Simulating subscription renewal (${SUB_NO})..."
RENEW_RESP=$(curl -fsS -X POST "${BASE_URL}/api/admin/v1/subscriptions/${SUB_NO}/simulate-renewal")
echo "${RENEW_RESP}" | grep -q '"renewalCount":1'

echo "5. Testing Apple IAP order + receipt verify..."
APPLE_ORDER=$(curl -fsS -X POST "${BASE_URL}/api/trade/v1/orders" -H "Content-Type: application/json" \
  -d '{"userId":"u_e2e_apple","planCode":"VIP_YEAR_AUTO","channel":"APPLE_IAP","idempotencyKey":"e2e_apple_001"}')
APPLE_NO=$(python3 -c 'import json,sys; print(json.loads(sys.stdin.read())["data"]["order"]["orderNo"])' <<< "${APPLE_ORDER}")
APPLE_VERIFY=$(curl -fsS -X POST "${BASE_URL}/api/trade/v1/iap/apple/verify" -H "Content-Type: application/json" \
  -d "{\"orderNo\":\"${APPLE_NO}\",\"userId\":\"u_e2e_apple\",\"productId\":\"com.kapp.vip.year.auto\",\"transactionId\":\"TX_APPLE_E2E\"}")
echo "${APPLE_VERIFY}" | grep -q '"orderStatus":"PAID"'

echo "6. Testing Google Play order + purchaseToken verify..."
GP_ORDER=$(curl -fsS -X POST "${BASE_URL}/api/trade/v1/orders" -H "Content-Type: application/json" \
  -d '{"userId":"u_e2e_gp","planCode":"VIP_QUARTER_ONCE","channel":"GOOGLE_PLAY","idempotencyKey":"e2e_gp_001"}')
GP_NO=$(python3 -c 'import json,sys; print(json.loads(sys.stdin.read())["data"]["order"]["orderNo"])' <<< "${GP_ORDER}")
GP_VERIFY=$(curl -fsS -X POST "${BASE_URL}/api/trade/v1/iap/google/verify" -H "Content-Type: application/json" \
  -d "{\"orderNo\":\"${GP_NO}\",\"userId\":\"u_e2e_gp\",\"productId\":\"vip_once_quarter\",\"purchaseToken\":\"gp_tok_e2e_001\"}")
echo "${GP_VERIFY}" | grep -q '"orderStatus":"PAID"'

echo "7. Testing Refund & entitlement revocation..."
REFUND_RESP=$(curl -fsS -X POST "${BASE_URL}/api/admin/v1/refunds" -H "Content-Type: application/json" \
  -d "{\"orderNo\":\"${GP_NO}\",\"refundAmountCents\":6800,\"reason\":\"E2E退款测试\",\"revokeEntitlement\":true}")
echo "${REFUND_RESP}" | grep -q '"refundStatus":"SUCCESS"'

echo "All E2E Trade Center checks passed!"
