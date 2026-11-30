# AI 使用与提示词记录

> 按要求记录本项目开发过程中与 AI 协作的主要提示词与产出，便于复现与答辩说明。AI 只用于辅助设计、生成样板代码与排查问题，最终代码均由本人理解、修改并提交。

## 1. 需求解析

**提示词**：把任务书的评分点提炼成功能清单，标出“必须/加分”，并按 4 类角色归类每个功能的操作者。

**产出**：角色权限矩阵雏形、模块清单（作品域 / 商城域 / 权限域 / 文件与通知）、加分项清单（登录失败锁定、图形验证码、审计日志、Redis、集成测试、部署）。

## 2. 数据库与 RBAC 设计

**提示词**：为“单博主画廊 + 4 角色 + 一人可多角色”设计表结构，要求给出每张表的字段、主外键与索引，说明为什么角色权限要用多对多。

**产出**：`schema.sql`（12 张业务表）+ `schema_rbac.sql`（role/permission/user_role/role_permission/token_blacklist 5 张），51 条权限码种子。

**人工修订**：队友初版只有单 `role` 字段，无法满足“多角色”，改为 5 张表的 RBAC，并在 `PermissionService` 里做 `@perm.has('code')` 判定。

## 3. 认证与鉴权

**提示词**：Spring Security 6 + JWT 无状态认证的过滤器链怎么写？要求：登录返回 token 与权限集合、退出把 token 拉黑、越权返回 403 而不是 500。

**产出**：`SecurityConfig`、`JwtAuthenticationFilter`、`LoginUser`、`SecurityUtils`；`GlobalExceptionHandler` 增加 `AccessDeniedException → 403`、`AuthenticationException → 401`（此前越权被兜底异常吞成 500）。

## 4. 订单事务（重点）

**提示词**：下单要防超卖，不能用“先查库存再扣减”，请给出基于条件更新的方案，并说明事务边界；同时要处理“重复支付/重复取消”。

**产出**：`deductStock` 用 `WHERE stock >= ?` 的 UPDATE，影响行数为 0 抛业务异常回滚；状态流转用 `updateStatus(id, expect, target)` 条件更新；取消走 `restoreStock` 回补。

## 5. 单元测试

**提示词**：给订单服务写单元测试，覆盖库存不足、状态跳变、越权、金额计算四类边界；Mockito 里 MockedStatic 静态方法打桩要注意什么。

**产出**：`OrderServiceImplTest`（14 个用例）等共 85 个用例；踩坑记录：`MockedStatic` 下未 stub 的 `SecurityUtils.currentUserId()` 返回 0 而非 null，必须显式打桩。

## 6. 文件上传

**提示词**：Spring Boot 上传接口如何防路径穿越与非法类型？给出白名单、大小限制、随机文件名与静态映射的完整实现。

**产出**：`FileStorageServiceImpl`（白名单 + 5MB + UUID + `startsWith(uploadDir)` 校验）、`FileController`、`WebMvcConfig` 映射 `/uploads/**`。

## 7. 前端

**提示词**：用 Vue 3 + Element Plus 搭一个画廊站的前端骨架，要求登录页能选身份、后台按角色显示入口、订单页能按状态操作，接口未就绪时页面要优雅降级。

**产出**：`gallery-frontend/`（Vite + Pinia + Router + Axios 封装 + 14 个页面/布局），`request.js` 统一处理 401/403，作品/合集接口未就绪时显示空态。

## 8. 排错记录

| 现象 | 原因 | 处理 |
|---|---|---|
| 越权访问返回 `{code:500}` | `AuthorizationDeniedException` 被兜底 `Exception` 处理器先接住 | 单独捕获 `AccessDeniedException` 返回 403 |
| 参数校验失败仍返回 HTTP 200 | 只设置了 body 里的 code | 校验处理器加 `@ResponseStatus(BAD_REQUEST)` |
| `mvn -o package` 报找不到 maven-jar-plugin | 本地仓库缺插件 | 联网执行一次 package |
| 前端 build 报 “Element is missing end tag” | 模板里 `router-link` 写成了 `</div>` 闭合 | 改为 `</router-link>` |
| 前端 build 报 “default is not exported” | 从 `api/index.js` 默认导入 `request` | 改为使用具名导出的 `workApi` |