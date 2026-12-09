# AGENTS.md — C端 Web（apps/web）局部规范

本文件继承根目录 [AGENTS.md](../../AGENTS.md)，仅补充 `apps/web` 的端内约束。

## 1. 技术栈与常用命令

- **技术栈**：React 18 + TypeScript 5.7 + Vite 6 + Tailwind CSS 3.4 + TanStack Query v5 + Zustand v5 + Vitest
- **开发服务器**：`npm run dev`（端口 `5174`，代理 `/api` 至 `http://127.0.0.1:8080`）
- **类型检查**：`npm run typecheck`
- **单元测试**：`npm run test`
- **生产构建**：`npm run build`

## 2. 端内开发约束

- **契约消费**：仅调用 `contracts/trade-center-openapi.yaml` 约定的 `/api/capp/v1/**` 接口，所有请求通过 [httpClient.ts](./src/api/httpClient.ts) 自动注入 `X-Client-Platform: WEB`、`X-User-Id` 与 URI 编码后的 `X-User-Nickname`。
- **支付渠道合规**：依据服务端 `PlatformChannelPolicy`，`WEB` 端仅允许 `ALIPAY` 与 `WECHAT_PAY`，禁止发起 `APPLE_IAP` 或 `GOOGLE_PLAY` 交易。
- **金额与精度**：所有金额均为整数分（`number` cents），统一通过 [money.ts](./src/utils/money.ts) 格式化，严禁使用浮点算术计算价格。
- **端别隔离**：禁止直接引用 `apps/server`、`apps/admin` 或 `apps/mobile` 的内部源码。
