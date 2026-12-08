#!/usr/bin/env bash
set -euo pipefail

BASE_URL="${BASE_URL:-http://127.0.0.1:18081}"
USER_ID="u_capp_e2e_01"

echo "1. Checking C-end catalog for IOS (APPLE_IAP only) and ANDROID (3 channels)..."
IOS_CAT=$(curl -fsS -H "X-User-Id: ${USER_ID}" -H "X-Client-Platform: IOS" "${BASE_URL}/api/capp/v1/plans")
echo "${IOS_CAT}" | grep -q '"clientPlatform":"IOS"'
echo "${IOS_CAT}" | grep -q '"APPLE_IAP"'
if echo "${IOS_CAT}" | grep -q '"ALIPAY"'; then
  echo "ERROR: IOS catalog should not expose ALIPAY" && exit 1
fi

AND_CH=$(curl -fsS -H "X-Client-Platform: ANDROID" "${BASE_URL}/api/capp/v1/channels")
echo "${AND_CH}" | grep -q '"ALIPAY"'
echo "${AND_CH}" | grep -q '"WECHAT_PAY"'
echo "${AND_CH}" | grep -q '"GOOGLE_PLAY"'

echo "2. C-end idempotent checkout (VIP_MONTH_AUTO via WECHAT_PAY)..."
CHK=$(curl -fsS -X POST "${BASE_URL}/api/capp/v1/orders" \
  -H "Content-Type: application/json" \
  -H "X-User-Id: ${USER_ID}" \
  -H "X-User-Nickname: E2E-C端用户" \
  -H "X-Client-Platform: ANDROID" \
  -d '{"planCode":"VIP_MONTH_AUTO","channel":"WECHAT_PAY","idempotencyKey":"capp_e2e_wx_01"}')
echo "${CHK}" | grep -q '"STUB_EMPTY_IMPL"'
ORD_NO=$(python3 -c 'import json,sys; print(json.loads(sys.stdin.read())["data"]["order"]["orderNo"])' <<< "${CHK}")
echo "   Created C-end order: ${ORD_NO}"

echo "3. Triggering C-end WeChat webhook -> fulfills order, subscription & entitlement..."
WH=$(curl -fsS -X POST "${BASE_URL}/api/capp/v1/webhooks/wechat" \
  -H "Content-Type: application/json" \
  -d "{\"eventId\":\"EVT_CAPP_E2E_WX_01\",\"orderNo\":\"${ORD_NO}\",\"trade_state\":\"SUCCESS\"}")
echo "${WH}" | grep -q '"PROCESSED"'
SUB_NO=$(python3 -c 'import json,sys; print(json.loads(sys.stdin.read())["data"]["subscriptionNo"])' <<< "${WH}")

echo "4. Verifying C-end membership & user self-cancel subscription (${SUB_NO})..."
MEM=$(curl -fsS -H "X-User-Id: ${USER_ID}" "${BASE_URL}/api/capp/v1/membership")
echo "${MEM}" | grep -q '"vip":true'

CANCEL_SUB=$(curl -fsS -X POST -H "X-User-Id: ${USER_ID}" -H "Content-Type: application/json" \
  -d '{"reason":"E2E自助关闭自动续费"}' "${BASE_URL}/api/capp/v1/subscriptions/${SUB_NO}/cancel")
echo "${CANCEL_SUB}" | grep -q '"status":"CANCELLED"'

echo "5. Verifying intro-offer single-use enforcement after cancellation (price switches 1500 -> 1900)..."
CAT_AFTER=$(curl -fsS -H "X-User-Id: ${USER_ID}" -H "X-Client-Platform: ANDROID" "${BASE_URL}/api/capp/v1/plans")
python3 - <<PY
import json
data = json.loads('''${CAT_AFTER}''')["data"]["plans"]
month_auto = [p for p in data if p["planCode"] == "VIP_MONTH_AUTO"][0]
assert month_auto["eligibleForIntroPrice"] is False, month_auto
assert month_auto["displayPriceCents"] == 1900, month_auto
print("   Verified intro price switched to renew price 1900 cents!")
PY

echo "6. Verifying Apple IAP checkout, verify & restore..."
AP_CHK=$(curl -fsS -X POST "${BASE_URL}/api/capp/v1/orders" \
  -H "Content-Type: application/json" \
  -H "X-User-Id: ${USER_ID}" \
  -H "X-Client-Platform: IOS" \
  -d '{"planCode":"VIP_YEAR_AUTO","channel":"APPLE_IAP","idempotencyKey":"capp_e2e_ap_01"}')
AP_NO=$(python3 -c 'import json,sys; print(json.loads(sys.stdin.read())["data"]["order"]["orderNo"])' <<< "${AP_CHK}")
curl -fsS -X POST "${BASE_URL}/api/capp/v1/iap/apple/verify" \
  -H "Content-Type: application/json" -H "X-User-Id: ${USER_ID}" \
  -d "{\"orderNo\":\"${AP_NO}\",\"productId\":\"com.kapp.vip.year.auto\",\"transactionId\":\"AP_E2E_TX_01\",\"originalTransactionId\":\"AP_E2E_ORIG_01\"}" | grep -q '"orderStatus":"PAID"'
curl -fsS -X POST "${BASE_URL}/api/capp/v1/iap/restore" \
  -H "Content-Type: application/json" -H "X-User-Id: ${USER_ID}" \
  -d '{"channel":"APPLE_IAP","externalAgreementOrToken":"AP_E2E_ORIG_01"}' | grep -q '"restored":true'

echo "All C-end DDD E2E checks passed!"
