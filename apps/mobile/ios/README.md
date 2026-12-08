# KappFit iOS 客户端（`apps/mobile/ios`）

基于 **Swift 6 + SwiftUI + Swift Package Manager + StoreKit 2** 的原生 iOS 健身客户端，健身训练内容采用静态数据展示，**会员卡购买、首期特惠、恢复购买、自动续费订阅与订单记录**已 100% 对接 `apps/server`（`/api/capp/v1/**`）。

## 目录结构

```text
apps/mobile/ios/
├── Package.swift                               # SwiftPM 包定义（KappCore / KappAppUI / KappCoreTests）
├── KappMobile.xcodeproj/                       # 可直接用 Xcode 打开的 iOS 应用工程（已绑定 .storekit）
├── project.yml                                 # XcodeGen 同步描述文件
├── App/
│   ├── KappMobileApp.swift                     # @main App 入口
│   ├── Info.plist                              # KAPP_API_BASE_URL (127.0.0.1:8080) 与本地 ATS 放行
│   ├── Assets.xcassets/                        # AppIcon 与 AccentColor (#C8FF2E)
│   └── KappMobile.storekit                     # StoreKit 2 本地配置（含 6 个 Apple 商品及首期特惠）
├── Sources/
│   ├── KappCore/                               # 纯网络、契约模型、StoreKit 2 购买桥接与交易协调器
│   └── KappAppUI/
│       ├── Theme/                              # Athletic Dark Luxury 暗黑视觉令牌
│       ├── Models/                             # 静态健身课程目录与统计模型
│       ├── ViewModels/                         # FitnessSessionStore / PaywallViewModel / OrdersViewModel
│       ├── Views/                              # 训练看板 / 课程库 / 课程详情计时器 / 会员购买 / 订单 / 我的
│       └── HomeView.swift                      # KappRootView（4 Tab 主框架）
└── Tests/
    └── KappCoreTests/                          # 契约模型、Endpoint、购买流程编排单元测试
```

## 快速在 Xcode 运行

1. **启动后端服务**（在仓库根目录执行，提供 `/api/capp/v1/**` 真实会员接口）：
   ```bash
   cd apps/server
   mvn spring-boot:run
   ```
2. **用 Xcode 打开工程**：
   ```bash
   open apps/mobile/ios/KappMobile.xcodeproj
   ```
   - `KappMobile` Scheme 已自动绑定 `App/KappMobile.storekit`（包含 `com.kapp.vip.{month,quarter,year}.{once,auto}` 与连续包期首期特惠）。
   - 若本机 Xcode 尚未下载 iOS Simulator 运行时，请在 **Xcode -> Settings -> Components** 下载 iOS Simulator（或连接真机并将「我的 -> 联调设置」中的后端地址改为主机局域网 IP）。
3. **测试场景推荐**：
   - 在「我的 -> 联调与 StoreKit 2 沙盒设置」中可一键切换 `u_ios_fit_01`（新用户，享连续包月首月 ¥15.00 特惠）与 `u_1003`（后端预置苹果年卡 VIP）。
   - 开通 VIP 后，「今日训练」与「课程库」中的 5 节 `VIP 专属` 课程会立即解锁，可进入「开始训练」计时器。

## 命令行构建与测试

```bash
# 1. SwiftPM 构建与单元测试（macOS 宿主即可执行，无需模拟器）
cd apps/mobile/ios
swift build && swift test

# 2. Xcode iOS Simulator 构建验证
xcodebuild -project apps/mobile/ios/KappMobile.xcodeproj \
  -scheme KappMobile \
  -sdk iphonesimulator \
  -destination 'generic/platform=iOS Simulator' \
  CODE_SIGNING_ALLOWED=NO \
  build
```
