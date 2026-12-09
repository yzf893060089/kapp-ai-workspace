# ADR-0004: C端 Web 运动健身端（apps/web）技术栈与交易闭环架构

- **状态**：Accepted
- **日期**：2026-12-08

## 背景与问题（Context）

在服务端交易中心（`apps/server` `/api/capp/v1/**`）、B端管理后台（`apps/admin`）和 iOS 原生健身客户端（`apps/mobile/ios`）就绪后，需要构建一套符合业界主流标准的 **C 端 Web 运动健身应用（`apps/web`）**，覆盖健身训练内容、跟练计时体验，以及 Web 端的会员购买、扫码收银台、订单查询与订阅退订闭环。

## 最终决策（Decision）

1. **主流 C 端 Web 技术栈**：
   - **React 18 + TypeScript 5.7 + Vite 6 + Tailwind CSS 3.4**：构建响应迅速、兼容桌面与移动端 H5 自适应的运动暗黑视觉界面（Athletic Dark Luxury 风格与 iOS 端保持一致）。
   - **TanStack Query v5 + Zustand v5**：服务端会员/套餐/订单状态与轮询由 TanStack Query 管理（按 `userId` 隔离缓存并自动失效），用户身份切换、训练打卡日志与收藏由 Zustand `persist` 持久化。
   - **Vitest + React Testing Library**：提供快速单测覆盖。
2. **契约与 Web 平台合规**：
   - 统一通过 `httpClient` 请求头注入 `X-Client-Platform: WEB`、`X-User-Id` 与 `encodeURIComponent(X-User-Nickname)`（防止浏览器 XHR 发送中文请求头报错）。
   - 依据服务端 `PlatformChannelPolicy`，Web 端仅开放 `ALIPAY`（支付宝）与 `WECHAT_PAY`（微信支付），不展示 `APPLE_IAP` / `GOOGLE_PLAY`。
   - Web 收银台采用**确定性 SVG 付款矩阵 + `GET /api/capp/v1/orders/{orderNo}` 自动轮询 + 沙盒 Webhook 一键模拟回调**，实现零外部依赖的本地全链路闭环验收。
3. **开发端口隔离**：
   - `apps/web` 开发服务运行于 `5174` 端口，代理 `/api` 至 `http://127.0.0.1:8080`，与 B 端后台（`5173`）并发运行互不冲突。

## 影响与后果（Consequences）

- 三端产品矩阵形成：**后端 `apps/server`** + **B端后台 `apps/admin`** + **C端 iOS `apps/mobile/ios`** + **C端 Web `apps/web`**，共用单一后端事实来源 `/api/capp/v1/**`。
- 当前 `apps/web` 的健身课程、周期计划与训练打卡以本地静态目录 + `localStorage` 持久化为主；未来若需多端同步运动记录，仅需新增 `/api/capp/v1/workouts/**` 契约并在 `useWorkoutStore` 替换为 TanStack Query。
