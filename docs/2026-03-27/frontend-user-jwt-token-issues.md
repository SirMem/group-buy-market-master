# frontend-user JWT token integration issues

日期：2026-03-27
范围：frontend-user 账号登录链路对后端 JWT token 的统一接入与使用
说明：后端当前返回字段名为 `token`，其语义即 JWT 产生的 token。本次不改后端，不处理微信登录协议，聚焦 frontend-user 的账号登录与后续鉴权使用链路。

## 背景

当前代码中，`frontend-user` 的账号登录链路只显式识别 `response.data.token`，而没有形成清晰的“后端 JWT token -> 前端统一 auth token -> 请求头 Authorization”的端到端兼容与约束。与此同时，用户侧本地登录态结构中 `userId` 在账号登录时被写成了 `username`，这会让“登录成功后的令牌使用”和“用户身份信息展示”耦合且含义不清。

根据当前代码现状：

- 后端 `AuthController` 返回 `Result<AuthResponse>`
- 后端 `AuthResponse` 当前字段为 `token / id / username / role / userStatus`
- `frontend-merchant` 已兼容 `token || jwtToken`
- `frontend-user` 登录页目前只校验并保存 `token`
- `frontend-user` 的请求拦截器、路由守卫、profile 页面都依赖本地 auth store 中的 `token`

因此，本地 issues 按“纵向切片”拆分如下。

---

## Issue 1：统一 frontend-user 的账号登录 token 标准化入口

- **Type**: AFK
- **Blocked by**: None - can start immediately
- **目标**: 让账号登录/注册返回的认证结果在进入前端时被统一标准化，兼容 `token` 语义，并为后续若出现 `jwtToken` 命名差异预留兼容空间。

### What to build

建立 frontend-user 账号认证结果的统一读取规则：前端内部继续统一使用 `token` 作为标准字段，但接口适配层应兼容后端认证返回中可能存在的 `token` / `jwtToken` 表达差异，避免页面直接散落读取原始响应字段。

### Acceptance criteria

- [ ] frontend-user 的认证服务类型定义能够表达 `token` 与可选 `jwtToken`
- [ ] 登录/注册成功后的 token 提取逻辑不再只依赖单一字段名
- [ ] 前端内部落库与后续消费统一使用标准化后的 `token`
- [ ] 页面层不直接承担字段兼容细节

### User stories addressed

- 作为账号登录用户，我希望登录成功后系统能正确识别后端返回的 JWT token，这样我才能真正进入已登录状态
- 作为前端开发者，我希望认证字段兼容逻辑集中处理，这样后续接口表达变化不会导致页面重复修改

---

## Issue 2：修正 frontend-user 本地登录态模型与身份字段落库

- **Type**: AFK
- **Blocked by**: Issue 1
- **目标**: 让账号登录成功后的本地 auth 信息语义清晰，token 与 userId/username 各自对应真实含义。

### What to build

调整 frontend-user 的 auth store 入参与持久化结构，使账号登录成功后：

- token 使用后端认证返回的 JWT token
- userId 优先使用后端返回的 id
- username 使用后端返回的 username
- loginType 继续区分 `account` 与 `wechat`

保留微信登录现有协议与行为，不在本次切片中改动。

### Acceptance criteria

- [ ] 账号登录成功后本地 auth store 保存的 token 为标准化后的认证 token
- [ ] 账号登录成功后本地 auth store 的 userId 不再错误复用 username
- [ ] profile 等依赖 auth store 的页面能展示更准确的账号身份信息
- [ ] 微信登录分支不受本次修改影响

### User stories addressed

- 作为已登录用户，我希望个人中心看到的用户标识与用户名是准确的，这样我能确认当前登录身份
- 作为前端开发者，我希望本地登录态字段语义清晰，这样后续鉴权与展示逻辑更容易维护

---

## Issue 3：打通 frontend-user 登录后鉴权使用链路验证

- **Type**: AFK
- **Blocked by**: Issue 2
- **目标**: 验证登录态在路由守卫、请求拦截器、登录后页面访问中的端到端行为是闭环的。

### What to build

围绕 frontend-user 的登录后使用路径完成端到端检查，确认标准化 token 被正确用于：

- 路由鉴权
- GBM 请求头 `Authorization: Bearer <token>` 注入
- PAY 请求头 `Authorization: Bearer <token>` 注入
- 登录后页面访问与退出登录后的状态清理

### Acceptance criteria

- [x] 登录成功后访问 requiresAuth 路由不再被错误重定向回登录页
- [x] GBM 与 PAY 请求客户端都能从统一存储中读取 token 并注入 Authorization 头
- [x] 清除登录态后，受保护页面访问会重新跳转到登录页
- [x] 本次验证覆盖账号登录主链路，不要求覆盖微信登录协议

### User stories addressed

- 作为登录用户，我希望登录后访问首页、订单页、个人中心时都保持已登录状态，这样我能连续使用系统
- 作为登录用户，我希望后续接口请求自动携带认证信息，这样不需要重复登录
- 作为开发者，我希望登录、鉴权、退出形成完整闭环，这样可以避免“登录成功但接口未授权”的隐性问题

---

## 建议实施顺序

1. Issue 1：先收口 token 标准化入口
2. Issue 2：再修正 auth store 的身份字段模型
3. Issue 3：最后验证路由、请求、退出登录等闭环

## 备注

- 当前没有现成的 GitHub PRD issue，因此这里先输出本地 issues 文档
- 如果你下一步要我继续，我可以基于这份 issues 直接开始实施代码修复
- 如果你希望更贴近 `/prd-to-issues` 的格式，我下一步也可以继续把它扩展成“父 PRD + 子 issue”结构草案
