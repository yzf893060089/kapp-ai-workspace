# KappFit Web（`apps/web` — C端运动健身 Web 应用）

基于 **React 18 + TypeScript + Vite + Tailwind CSS + TanStack Query + Zustand** 的 C 端运动健身 Web 应用（支持桌面端与移动端 H5 自适应），健身课程、周期计划与互动跟练计时器结合本地持久化打卡统计，**VIP 会员卡购买、支付宝 / 微信支付沙盒收银台、订单管理与连续包期取消续费**已 100% 联调 `apps/server`（`/api/capp/v1/**`）。

## 目录结构

```text
apps/web/
├── AGENTS.md
├── package.json
├── vite.config.ts               # 端口 5174 + /api 代理至 127.0.0.1:8080
├── src/
│   ├── api/                     # httpClient (X-Client-Platform: WEB) / tradeApi
│   ├── hooks/                   # TanStack Query 缓存与自动失效 hooks
│   ├── store/                   # Zustand 会话身份与健身打卡持久化状态
│   ├── types/                   # 对齐后端 ClientDtos 与健身领域类型
│   ├── utils/                   # 整数分金额格式化与日期倒计时工具
│   ├── data/                    # 10 节健身课程 + 3 套周期训练计划静态目录
│   ├── components/              # AppShell / ActivityRing / CourseCard / WorkoutPlayerModal / CashierModal
│   └── pages/                   # Home / Courses / CourseDetail / Plans / Membership / Profile
└── src/__tests__/               # Vitest 单元测试
```

## 快速启动

```bash
# 1. 启动后端 C 端服务（默认 8080 端口，支持 h2 零依赖演示模式）
cd apps/server
mvn spring-boot:run -Dspring-boot.run.profiles=h2

# 2. 启动 C 端 Web 应用（http://127.0.0.1:5174）
cd apps/web
npm install
npm run dev
```

## 检查与测试

```bash
cd apps/web
npm run typecheck
npm run test
npm run build
```
