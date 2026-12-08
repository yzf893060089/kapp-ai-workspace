# AGENTS.md — iOS 端（apps/mobile/ios）局部规范

本文件继承根目录 [AGENTS.md](../../../AGENTS.md) 与 [apps/mobile/AGENTS.md](../AGENTS.md)，仅补充 iOS 端内约束。

## 1. 技术栈与常用命令

- **技术栈**：Swift 6.0 + SwiftUI + Swift Package Manager (`KappCore` / `KappAppUI`) + XcodeGen (`project.yml`)
- **最低系统要求**：iOS 17.0+（SwiftPM 同时声明 `.macOS(.v14)` 以支持在 macOS 本地无模拟器执行 `swift build` / `swift test`）
- **构建包检查**：`swift build`（在 `apps/mobile/ios/` 下执行）
- **运行单元测试**：`swift test`（在 `apps/mobile/ios/` 下执行）
- **生成 Xcode 工程**：`xcodegen generate`（需安装 `xcodegen`，读取 `project.yml` 生成 `KappMobile.xcodeproj`）

## 2. 端内模块与开发约束

- **分层边界**：
  - `Sources/KappCore/`：纯网络、契约 DTO 与支付桥接接口，禁止依赖 SwiftUI 视图代码。
  - `Sources/KappAppUI/`：SwiftUI 界面模块，仅依赖 `KappCore`；跨平台兼容修饰符（iOS-only API）需使用 `#if os(iOS)` 隔离，确保 `swift build` 在 macOS 主机可编过。
  - `App/`：应用入口（`@main`）独立于 SwiftPM library target 之外，由 `project.yml` 挂载。
- **契约与金额规范**：
  - 所有 `/api/capp/v1/**` 模型字段严格对齐 `contracts/trade-center-openapi.yaml` 与 `apps/server` 的 `ClientDtos`。
  - 所有请求统一携带 `X-Client-Platform: IOS`，鉴权接口通过 `ClientSessionProvider` 注入 `X-User-Id`。
  - 金额一律使用整数分 `Int64`，展示时通过 `MoneyFormatter` 格式化，严禁使用 `Float`/`Double` 传参或运算。
- **支付渠道合规**：依据服务端 `PlatformChannelPolicy`，iOS 端仅允许接入 `APPLE_IAP`（通过 `AppleIAPBridge` 对接 StoreKit 2），禁止在 iOS 端发起支付宝、微信或 Google Play 支付请求。
