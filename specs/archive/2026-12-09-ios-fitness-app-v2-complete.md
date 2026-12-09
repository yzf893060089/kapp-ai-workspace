# Feature Spec: iOS 原生健身应用 v2 完整升级（KappFit iOS）

- **Status**: Done
- **Date**: 2026-12-09
- **Owner**: iOS / Trade Team
- **Target Apps**: `apps/mobile/ios`（联调 `apps/server` `/api/capp/v1/**`）

---

## 1. 背景与目标

在已有 `apps/mobile/ios/` 第一版骨架与基础功能上，将 **KappFit iOS** 升级至业界主流生产级体验：
1. **持久化健身打卡与 7 日数据可视化**：新增 `WorkoutProgressStore`（`UserDefaults` 持久化完课日志、收藏课程、加入计划、每日燃脂目标），升级首页为原生环形进度环（Activity Rings）+ 7 日燃脂柱状图，完课后实时更新数据并支持 iOS 触觉反馈。
2. **完整 5-Tab 课程与周期训练体系**：课程库扩展至 10 节（5 大类目、`.searchable` 实时搜索、权限/收藏过滤），新增「计划」Tab 提供 3 套结构化多周训练营并与 VIP 权益实时联动解锁。
3. **StoreKit 2 进阶能力与底层加固**：`CappTradeEndpoint` 对中文 `X-User-Nickname` 做安全 Percent 编码；`StoreKit2IAPBridge` 新增本地商品实时标价获取与 `Transaction.updates` 后台交易监听，并在 iOS 订单订阅管理页接入系统订阅管理弹窗入口。
4. **真机模拟器运行验收与单测扩展**：新增 `KappAppUITests` 测试目标并在本机已就绪的 `iOS 27.2` Simulator（`iPhone 18 Pro`）完成构建、安装、启动与联调验证。

## 2. 验收标准

- [x] `cd apps/mobile/ios && swift build && swift test` 通过全部 `KappCoreTests` 与 `KappAppUITests`。
- [x] `xcodebuild` 针对 `iOS 27.2 Simulator (iPhone 18 Pro)` 构建成功（`** BUILD SUCCEEDED **`）。
- [x] 在真实启动的 `iPhone 18 Pro` 模拟器中安装并启动 `KappMobile.app`（`com.kapp.membership`），连同本地 `apps/server`（H2 模式）验证进程存活且发起真实会员请求无崩溃。
- [x] 更新 [README.md](file:///Users/kyu/projects/kapp-ai-workspace/apps/mobile/ios/README.md) 并将本 Spec 归档至 `specs/archive/`。
