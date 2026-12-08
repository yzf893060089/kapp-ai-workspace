# APP端（apps/mobile）

移动端原生客户端工作区，服务于终端用户，当前聚焦 **iOS 原生端**（决策变更说明见 [ADR-0003](../../docs/adr/0003-mobile-dual-native-architecture.md)）。

## 子端目录

- **iOS**：[apps/mobile/ios/](./ios/README.md)（Swift 6.0 + SwiftUI + StoreKit 2 + SwiftPM / Xcode 工程）

## 契约与规范

- **接口依赖**：仅通过 `contracts/trade-center-openapi.yaml` 中定义的 `/api/capp/v1/**` 契约与 `apps/server` 对接。
- **局部规范**：全局端内约束见 [AGENTS.md](./AGENTS.md)，iOS 端细则见 [ios/AGENTS.md](./ios/AGENTS.md)。
