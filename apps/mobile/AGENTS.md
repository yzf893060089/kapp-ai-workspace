# AGENTS.md — APP端（apps/mobile）局部规范

本文件继承根目录 [AGENTS.md](../../AGENTS.md)，仅补充 `apps/mobile` 的端内约束。

## 1. 技术栈与子端目录

`apps/mobile` 当前聚焦 **iOS 原生单端**结构（已移除早期初始化的 Android 子工程，详见 [ADR-0003](../../docs/adr/0003-mobile-dual-native-architecture.md)）：

- **iOS（[`ios/`](./ios/AGENTS.md)）**：Swift 6.0 + SwiftUI + StoreKit 2 + SwiftPM (`KappCore` / `KappAppUI`) + Xcode 工程 (`KappMobile.xcodeproj`)
  - 构建检查：`cd apps/mobile/ios && swift build`
  - 单元测试：`cd apps/mobile/ios && swift test`
  - Simulator 构建：`xcodebuild -project apps/mobile/ios/KappMobile.xcodeproj -scheme KappMobile -sdk iphonesimulator -destination 'generic/platform=iOS Simulator' CODE_SIGNING_ALLOWED=NO build`

## 2. 边界与协作约束

- **契约消费**：仅调用 `contracts/trade-center-openapi.yaml` 中已约定的 `/api/capp/v1/**` 接口，请求头固定注入 `X-Client-Platform: IOS`，鉴权接口注入 `X-User-Id`。
- **金额与时间**：金额统一使用 64 位整数分（`Int64`），禁止浮点运算；时间戳字段按 ISO-8601 字符串解析。
- **平台支付合规**：iOS 端仅允许 `APPLE_IAP`（StoreKit 2），禁止接入支付宝、微信支付或 Google Play。
- **目录隔离**：禁止直接引用 `apps/server` 或 `apps/admin` 的内部源码；跨端共享内容通过 `contracts/` 或 `packages/` 暴露。
- **测试就近**：端内单元与契约编解码测试统一放在 `apps/mobile/ios/Tests/` 目录。
