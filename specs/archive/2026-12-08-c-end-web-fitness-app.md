# Feature Spec: C端 Web 运动健身应用（apps/web — KappFit Web）

- **Status**: Done
- **Date**: 2026-12-08
- **Owner**: Web / Trade Team
- **Target Apps**: `apps/web`（联调 `apps/server` `/api/capp/v1/**`）

---

## 1. 背景与目标

基于既有 C 端交易服务（`apps/server` `/api/capp/v1/**`）、B 端后台（`apps/admin`）与原生 iOS 客户端（`apps/mobile/ios`），新增符合业界主流标准（React 18 + TypeScript + Vite + Tailwind CSS + TanStack Query + Zustand + Vitest）的 **C 端 Web 运动健身应用 `apps/web`（KappFit Web）**：
1. **完整健身内容与跟练闭环**：训练看板（SVG 活跃环 + 连续打卡统计）、可搜索与多维筛选的健身课程库（10 节课程，免费与 VIP 专属分层）、结构化周期训练计划、全功能互动训练计时器播放器（支持暂停/切换动作/完课打卡并实时同步至本地训练统计）。
2. **真实 Web 端会员卡交易闭环**：严格携带 `X-Client-Platform: WEB` 与 `X-User-Id`（`X-User-Nickname` 做 URI 编码规避中文请求头编码异常），仅开放服务端策略允许的 `ALIPAY`（支付宝）与 `WECHAT_PAY`（微信支付）。内置标准 Web 收银台弹窗（确定性 SVG 付款码、订单到期倒计时、订单状态轮询与沙盒模拟扫码支付 Webhook 回调），支付成功实时激活 VIP 并解锁全站专属课程。
3. **个人中心与订阅治理**：多测试账号切换、本地训练日志、真实订单流水过滤/待支付继续支付/同步状态/取消订单、连续包期取消自动续费。

## 2. 非目标（Non-Goals）

- 不在 Web 端引入 `APPLE_IAP` 或 `GOOGLE_PLAY` 渠道（严格遵守 `PlatformChannelPolicy` 对 `WEB` 平台的限制）。
- 不修改 `apps/server` 服务端业务代码与 `contracts/trade-center-openapi.yaml` 既定协议。
- 不依赖外部图床或 CDN 二维码服务（收银台二维码完全本地 SVG 确定性生成）。

## 3. 验收标准

- [x] `cd apps/web && npm run typecheck && npm run test && npm run build` 全部通过且无报错。
- [x] 全栈 E2E 验证（本地启动 `apps/server` + `apps/web`，通过真实浏览器访问 `http://127.0.0.1:5174`）：
  - [x] 首页看板、课程筛选、VIP 锁定态展示正常且控制台零报错。
  - [x] 会员中心拉取真实套餐（`连续包月 ¥15.00 首期特惠`）与 Web 渠道（仅 `支付宝`、`微信支付`），发起下单后弹窗展示二维码收银台，触发沙盒扫码支付成功回调后实时升级为 VIP 并解锁专属课程及训练播放器。
  - [x] 个人中心查看已支付订单与生效中订阅，并可成功取消自动续费。
- [x] 更新 `docs/architecture.md`、`docs/adr/`，并将本 Spec 归档至 `specs/archive/`。
