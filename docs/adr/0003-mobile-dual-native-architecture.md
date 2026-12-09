# ADR-0003: APP 端（apps/mobile）双原生技术栈选型与契约防腐层设计

- **状态**：Deprecated（2026-12-08 移除 Android，2026-12-09 清空 iOS；移动端代码已全部移除，当前聚焦服务端 `apps/server`、B端后台 `apps/admin` 与 C端 Web `apps/web`）
- **日期**：2026-12-08

## 背景与问题（Context）

继 `apps/server` C端交易服务（`/api/capp/v1/**`）与 `apps/admin` 管理后台落地后，需要初始化 `apps/mobile/` 目录以承接后续 Android 与 iOS 终端开发。核心技术约束如下：
1. **深度原生支付能力**：iOS 强制要求仅使用 Apple IAP（StoreKit 2），Android 需并行集成支付宝、微信支付与 Google Play Billing（见 `PlatformChannelPolicy`）。
2. **契约一致性**：双端共享同一份后端接口契约（`contracts/trade-center-openapi.yaml`），且涉及整数“分（cents）”金额、幂等键与订单状态机校验，需在工程初始化阶段建立强类型 DTO 与隔离的支付桥接层。

## 备选方案（Options Considered）

1. **方案 A（采用）**：**双原生目录结构**——`apps/mobile/android`（Kotlin 2.0 + Jetpack Compose + Gradle Kotlin DSL 多模块）与 `apps/mobile/ios`（Swift 6.0 + SwiftUI + SwiftPM / XcodeGen）。优势是零桥接损耗接入 StoreKit 2 / Play Billing / 支付宝 / 微信 SDK，且符合各自平台工程习惯；代价是 UI 与端内逻辑需维护两套代码。
2. **方案 B**：React Native（Expo + TypeScript）。可与 `apps/admin` 共享 TS 类型，但原生支付 SDK、IAP 掉单补偿与应用商店合规审核仍需大量原生桥接模块。
3. **方案 C**：Flutter（Dart）。跨端 UI 一致性强，但本机与团队后续更倾向直接接入原生平台支付生态与 Xcode/Android Studio 原生工具链。

## 最终决策（Decision）

采用 **方案 A（双原生独立子工程）**：

1. **Android 端（`apps/mobile/android/`）**：
   - 采用多模块划分：`:core:network`（纯 JVM：配置、会话头、统一信封）、`:core:trade`（纯 JVM：`/api/capp/v1/**` Retrofit 接口、强类型 DTO、`MoneyFormatter` 与 `AndroidPaymentRouter` 支付防腐桩）、`:app`（Jetpack Compose 宿主应用）。
   - 请求统一注入 `X-Client-Platform: ANDROID`；支付路由层显式拒绝 `APPLE_IAP`，仅允许 `ALIPAY` / `WECHAT_PAY` / `GOOGLE_PLAY`。
2. **iOS 端（`apps/mobile/ios/`）**：
   - 采用 SwiftPM 模块化划分：`KappCore`（网络核心、`/api/capp/v1/**` 契约模型、`CappTradeClient` 与 `AppleIAPBridge` StoreKit 2 防腐桩）、`KappAppUI`（SwiftUI 界面模块）、`App/KappMobileApp.swift`（`@main` 入口，配合 `project.yml` 生成 Xcode 工程）。
   - `Package.swift` 同时声明 `.iOS(.v17)` 与 `.macOS(.v14)`，使 `KappCore` 与 `KappAppUI` 能在 macOS 主机直接执行 `swift build` 与 `swift test`。
   - 请求统一注入 `X-Client-Platform: IOS`；仅对接 `APPLE_IAP`。
3. **跨端契约与精度约定**：
   - 金额统一使用 64 位整数分（Kotlin `Long` / Swift `Int64`），禁止使用浮点类型存储或传输。
   - 时间戳以 ISO-8601 字符串接收（匹配 Spring Boot Jackson `LocalDateTime`）。

## 影响与后果（Consequences）

- **正面收益**：双端均可独立演进并直接接入原生 StoreKit 2 / Google Play Billing / 国内三方支付 SDK；核心契约与网络层与 UI 完全解耦，可脱离真机或模拟器进行本地单元测试。
- **代价与风险**：后续新增跨端功能时需同时在 `apps/mobile/android` 与 `apps/mobile/ios` 同步维护 DTO、接口定义与页面交互，需严格以 `contracts/trade-center-openapi.yaml` 为单一事实来源。
- **后续动作**：待接入真实支付商户参数时，分别在 `StoreKit2IAPBridgeStub` 与 `AlipayBridgeStub` / `WechatPayBridgeStub` / `GooglePlayBillingBridgeStub` 的 `// TODO [...]` 标记处替换真实 SDK 调用。
