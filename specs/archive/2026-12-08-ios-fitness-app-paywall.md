# Feature Spec: iOS 原生健身 App（KappFit）与真实会员卡购买闭环

- **Status**: Done
- **Date**: 2026-12-08
- **Owner**: iOS / Trade Team
- **Target Apps**: `apps/mobile/ios`（联调 `apps/server` `/api/capp/v1/**`）

---

## 1. 背景与目标

在已有 `apps/mobile/ios/` 骨架（`KappCore` 契约网络层 + `KappAppUI` + `Package.swift` + `project.yml`）基础上，构建一套结构清晰、可直接用 Xcode 打开运行、体验完整的 **KappFit 原生 iOS 健身 App**：
1. **健身静态内容模块**：包含今日训练看板、今日燃脂/本周时长/打卡统计、8 节覆盖 4 大类目（减脂 HIIT / 力量增肌 / 瑜伽拉伸 / 核心塑形）的静态健身课程（含免费与 VIP 专属课程）、课程动作详情与模拟训练计时器、个人档案页面。
2. **真实会员卡购买闭环**：100% 对接后端 `/api/capp/v1/**`（`GET /plans`、`GET /membership`、`POST /orders`、`POST /iap/apple/verify`、`POST /iap/restore`、`GET /orders`、`POST /orders/{orderNo}/cancel`、`POST /orders/{orderNo}/sync-status`、`POST /subscriptions/{subscriptionNo}/cancel`），通过真实 `StoreKit2IAPBridge` + 本地 `KappMobile.storekit`（预置 6 个苹果商品 ID）+ 可选本地沙盒回退完成端到端购买、首期特惠变更与恢复购买，并在购买后实时解锁 VIP 专属健身课程。
3. **可直接打开运行的 Xcode 工程**：生成并配置 `KappMobile.xcodeproj`（含 `KappMobile.xcscheme` 自动绑定 `App/KappMobile.storekit`、`Info.plist`、`Assets.xcassets`），同时保持 `swift build && swift test` 在 macOS 主机 0 报错通过。

## 2. 非目标（Non-Goals）

- 不开发健身课程、训练打卡记录、体脂体重的后端持久化接口（本阶段全部采用静态课程目录与模拟统计）。
- 不在 iOS 端引入支付宝、微信支付或 Google Play 支付渠道（严格遵循 `PlatformChannelPolicy`，iOS 仅允许 `APPLE_IAP`）。
- 不改动 `apps/server`、`apps/admin` 或 `contracts/`（完全复用既有契约与 6 个预置商品）。

## 3. 核心架构与端内边界

- **`Sources/KappCore/`**（纯 Foundation + StoreKit，不依赖 SwiftUI）：
  - `MutableClientSessionProvider`：线程安全可变用户会话，支持切换演示账号。
  - `StoreKit2IAPBridge`：真实 StoreKit 2 购买与恢复实现（`Product.products(for:)`、`product.purchase(options:)`、JWS 提取、`Transaction.currentEntitlements`），支持无 `.storekit` 时的本地沙盒回退开关。
  - `MembershipPurchaseCoordinator`：编排「创建订单 -> StoreKit 2 支付 -> 苹果凭证验签 -> 刷新会员权益」与「恢复购买」的纯领域协调器。
- **`Sources/KappAppUI/`**（SwiftUI 界面 + MVVM ViewModels + Theme + Static Fitness Models）：
  - 全量兼容 iOS 17+ 与 macOS 14+（SwiftPM 宿主机编译）并满足 Swift 6 严格并发。
- **`App/` & `KappMobile.xcodeproj/`**：
  - Bundle ID 对齐服务端种子数据：`com.kapp.membership`。
  - `KappMobile.storekit` 对齐服务端 6 个 Product ID（`com.kapp.vip.{month,quarter,year}.{once,auto}`）与订阅组 `sub_group_vip`。

## 4. 验收标准

- [x] `cd apps/mobile/ios && swift build && swift test` 全部通过（含已有测试与新增 `MembershipPurchaseCoordinatorTests`）。
- [x] `xcodebuild -project apps/mobile/ios/KappMobile.xcodeproj -scheme KappMobile -sdk iphonesimulator -destination 'generic/platform=iOS Simulator' CODE_SIGNING_ALLOWED=NO build` 构建成功（`** BUILD SUCCEEDED **`）。
- [x] 静态健身课程与训练计时器交互完整，VIP 课程随真实购买状态即时解锁。
- [x] 更新 `apps/mobile/ios/README.md` 提供前后端联调、StoreKit 2 调试与测试说明。
