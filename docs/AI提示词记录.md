# AI 使用与提示词记录

> 按课程要求记录本项目开发过程中 AI 工具的使用情况。
>
> **使用的 AI 工具**：豆包（Doubao）大模型，用于需求梳理、数据库与表结构设计思路、后端样板代码生成、测试骨架与排错辅助；未使用若依（RuoYi）、JeecgBoot、Pig 等现成后台脚手架。
>
> **覆盖模块**：需求与角色归类、数据库与 RBAC 表结构、认证与鉴权、订单事务与状态流转、单元测试、文件上传安全、前端骨架，以及开发排错。
>
> **使用边界**：AI 仅用于辅助方案设计、生成样板代码与排查问题；最终代码均由本人阅读、调试、修改后提交，答辩时可逐段解释。下文每条均给出场景、核心 Prompt 原文、对应代码文件，以及本人在 AI 产出基础上做的修改与落地。

## 1. 需求解析与角色归类

**使用场景**：拿到课程任务书后，先把评分点转成可落地的功能清单。

**核心 Prompt 原文**：
> 把任务书的评分点提炼成功能清单，标出「必做 / 附加分」，并按博主、管理员、客服、普通用户四类角色归类每个功能的操作者；指出哪些是后端接口、哪些是前端页面。

**对应代码 / 文档**：`docs/架构设计.md` 第 4.2 节角色能力矩阵、`README.md` 功能概览与角色约定。

**本人修改**：AI 给出的角色分工初稿把若干后台功能混在一起，本人按实际接口权限码重新拆分，确定每类角色可访问的接口范围，并补上台语化的中文说明。

## 2. 数据库与 RBAC 表结构设计

**使用场景**：设计用户—角色—权限多对多模型与全部建表脚本。

**核心 Prompt 原文**：
> 为「单博主画廊 + 4 种角色 + 一个用户可拥有多个角色」设计数据库表结构：给出每张表的字段、类型、主键、唯一约束与索引；说明为什么角色和权限要用多对多而不是单 role 字段；列出权限码的命名规则（如模块:操作）。

**对应代码文件**：
- `gallery-backend/sql/schema_rbac.sql`（role / permission / user_role / role_permission / token_blacklist 5 张 RBAC 表）
- `gallery-backend/sql/schema.sql`（业务表）
- `gallery-backend/.../entity/`（Role、Permission、UserRole、RolePermission 等实体）

**本人修改与落地**：AI 初稿沿用单 `role` 字段，无法满足「一人多角色」，本人改为 5 张表的多对多 RBAC；在 `PermissionService` 中实现 `@perm.has('权限码')` 的方法级判定；权限码按 `模块:操作` 规则整理成 51 条种子数据写入 `permission` 表。

## 3. 认证与鉴权（核心）

**使用场景**：实现 Spring Security + JWT 无状态认证过滤器链、退出黑名单与 403/401 处理。

**核心 Prompt 原文**：
> 用 Spring Security 6 + JWT 实现无状态认证：登录成功签发带过期时间的 token，返回当前用户与权限集合；后续请求由过滤器解析 Bearer token 并装配登录用户；退出登录要在服务端把 token 拉黑，旧 token 再用必须返回 401；接口权限不足返回 403 而不是被兜底异常吞成 500。给出过滤器链、过滤器、登录用户对象、工具类的写法。

**对应代码文件**：
- `security/SecurityConfig.java`：过滤器链、放行白名单、401/403 处理器接入
- `security/JwtAuthenticationFilter.java`：解析 token、装配 `LoginUser`、校验黑名单
- `security/JwtUtil.java`：JWT 签发/解析/过期判断（`gallery.jwt.expire-seconds`，默认 7200 秒）
- `security/LoginUser.java`、`security/SecurityUtils.java`：登录用户封装与当前用户取数
- `security/PermissionService.java`：`@perm.has(...)` 权限判定 Bean
- `security/RestAuthenticationEntryPoint.java`、`security/RestAccessDeniedHandler.java`：401 / 403 响应
- `service/impl/UserServiceImpl.java`、`controller/AuthController.java`：注册、登录、退出、`/me`
- `service/impl/DbTokenBlacklistStore.java`、`service/impl/RedisTokenBlacklistStore.java`：退出黑名单（数据库兜底 / Redis）

**本人修改与落地**：AI 样板只给了过滤器骨架，本人补全了验证码校验、登录失败锁定、身份一致性（账号绑定角色与所选身份比对）；单独捕获 `AccessDeniedException` 返回 403、`AuthenticationException` 返回 401；密码用 `PasswordUtil` 的 BCrypt 哈希，`User.password` 加 `@JsonIgnore` 不随接口返回。

## 4. 订单事务与状态流转（核心业务流程）

**使用场景**：实现下单防超卖、订单状态机、取消回补库存。

**核心 Prompt 原文**：
> 下单不能「先查库存再扣减」，给出基于条件更新的扣库存方案，说明事务边界；订单状态流转要防止并发覆盖，重复支付/重复取消要被拒绝；取消或退款时回补库存。给出 Service 层方法与状态条件更新写法。

**对应代码文件**：
- `service/impl/OrderServiceImpl.java`：下单、扣库存、状态流转、取消/退款、库存回补、归属校验
- `mapper/GoodsMapper.java`：`deductStock`（`WHERE stock >= ?` 条件更新）、`restoreStock`
- `controller/OrderController.java`：下单、支付、发货、完成、取消、退款接口

**本人修改与落地**：AI 建议了条件更新思路，本人落地为 `UPDATE goods SET stock = stock - ? WHERE id = ? AND stock >= ?`，影响行数为 0 即库存不足并抛业务异常回滚；状态流转用 `updateStatus(id, expectStatus, targetStatus)` 前置状态条件更新，抢不到前置状态返回「订单状态已变更」；金额 `total_amount` 由服务端按单价×数量计算，不采信前端传入金额；归属校验限制普通用户只能操作本人订单。

## 5. 单元测试

**使用场景**：为业务 Service 与认证链路补 Mockito / MockMvc 测试，统计覆盖率。

**核心 Prompt 原文**：
> 给订单服务写单元测试，覆盖库存不足、非法状态跳变、越权访问、金额计算四类边界；说明 Mockito 中 `MockedStatic` 打桩静态方法要注意什么；再给出 H2 + MockMvc 的全链路集成测试写法（注册 → 登录 → 带 token 访问 → 退出失效）。

**对应代码文件**：`gallery-backend/src/test/`（`OrderServiceImplTest`、`UserServiceImplTest`、`AdminOrderFlowIntegrationTest`、`FullChainIntegrationTest`、`AuthControllerTest` 等 33 个测试类）。

**本人修改与落地**：AI 给了测试骨架与 Mockito 打桩要点，本人补齐断言与边界用例；排查出 `MockedStatic` 下未 stub 的 `SecurityUtils.currentUserId()` 返回 0 而非 null，必须显式打桩；最终 `mvn test` 共 205 个用例全部通过，Service 层行覆盖率 70.4%。

## 6. 文件上传安全

**使用场景**：实现带安全校验的本地文件上传与静态资源映射。

**核心 Prompt 原文**：
> Spring Boot 上传接口如何防路径穿越和非法类型？给出扩展名白名单、大小上限、随机文件名、落盘前目录归属校验，以及 `/uploads/**` 静态资源映射的完整实现。

**对应代码文件**：`service/impl/FileStorageServiceImpl.java`、`controller/FileController.java`、`config/WebMvcConfig.java`。

**本人修改与落地**：白名单限定 jpg/jpeg/png/gif/webp、单文件 ≤5MB、UUID 重命名按 `yyyy/MM` 分目录；落盘前用 `target.startsWith(uploadDir)` 校验防路径穿越；静态映射到 `/uploads/**`。

## 7. 前端骨架

**使用场景**：搭建 Vue3 + Element Plus 前端骨架与接口封装。

**核心 Prompt 原文**：
> 用 Vue 3 + Element Plus 搭一个画廊站前端骨架：登录页可选四种身份，后台按角色显示入口，订单页可按状态操作；接口未就绪时页面要优雅降级；Axios 统一处理 401/403。

**对应代码文件**：`gallery-frontend/`（`request.js`、`api/index.js`、`stores/user.js`、`router/index.js`、`views/` 各页面）。

**本人修改与落地**：AI 生成初版页面结构，本人接入真实后端接口、补充空态与错误提示、按角色控制导航与后台入口；后续全站黑白赛博朋克视觉改版、私信/举报/反馈等新增页面由组员在该骨架上对接完成。

## 8. 排错记录

| 现象 | 原因 | 处理 |
|---|---|---|
| 越权访问返回 `{code:500}` | `AccessDeniedException` 被兜底 `Exception` 处理器先接住 | 单独捕获 `AccessDeniedException` 返回 403 |
| 参数校验失败仍返回 HTTP 200 | 只设置了 body 里的 code | 校验处理器加 `@ResponseStatus(BAD_REQUEST)` |
| `mvn -o package` 报找不到 maven-jar-plugin | 本地仓库缺插件 | 联网执行一次 package |
| 前端 build 报 “Element is missing end tag” | 模板里 `router-link` 写成了 `</div>` 闭合 | 改为 `</router-link>` |
| 前端 build 报 “default is not exported” | 从 `api/index.js` 默认导入 `request` | 改为使用具名导出的接口对象 |
