# 跨端接口契约（contracts/）

本目录是 `apps/server`（服务端）、`apps/admin`（B端管理后台）与 `apps/mobile`（APP端）之间接口协议的**单一事实来源（SSoT）**，支持 OpenAPI、JSON Schema、Protobuf 等格式。

## Contract-First 协作流

1. 涉及跨端新功能或接口变更时，先在 `specs/active/` 确认需求，再在 `contracts/` 定义或更新请求/响应结构、错误码与鉴权要求。
2. `apps/server` 按契约实现接口；`apps/admin` 与 `apps/mobile` 基于同一份契约对接或生成类型定义。
3. 接口发生破坏性变更时，须评估对已发布 APP 版本的兼容性，必要时采用版本化路径或保留过渡字段。
