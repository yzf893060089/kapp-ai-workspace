# AGENTS.md — B端管理后台（apps/admin）局部规范

本文件继承根目录 [AGENTS.md](../../AGENTS.md)，仅补充 `apps/admin` 的端内约束。

## 1. 技术栈与常用命令

- **技术栈**：React 18 + TypeScript 5 + Vite 6 + Ant Design 5 + Axios + Day.js
- **安装依赖**：`npm install`
- **启动开发**：`npm run dev`
- **类型检查**：`npm run typecheck`
- **构建检查**：`npm run build`

## 2. 边界与协作约束

- **契约消费**：所有接口定义对齐 `contracts/trade-center-openapi.yaml` 与 `src/types/trade.ts`，不硬编码未定义字段。
- **金额精度**：后端接口使用整数“分（cents）”；前端展示转为“元（¥X.XX）”，表单提交使用 `Math.round(yuan * 100)` 转换。
- **目录隔离**：禁止直接引用 `apps/server` 或 `apps/mobile` 的内部源码。
