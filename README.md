# Gallery · 博主作品画廊

## 项目简介

- **题目**：单博主个人作品画廊（Gallery），一个前后端分离、带 RBAC 权限管理与完整登录体系的 Web 系统。
- **解决什么问题**：为创作者提供一个展示作品/合集、与访客互动（点赞、收藏、评论、私信、举报）、并通过小店售卖周边商品与处理订单的线上站点；同时支撑管理员、客服对内容、商品、订单与用户进行后台运营。
- **目标用户**：博主（内容与商品运营）、管理员（用户/权限/内容治理）、客服（订单发货与咨询）、普通访客（浏览、互动、下单、打赏）四类角色。
- **界面风格**：黑白赛博朋克（等宽字标签、直角面板、细网格与扫描线、图片默认灰度）。

## 团队与分工表

| 姓名 | 学号 | GitHub | 负责模块 | 主要文件 / 目录 | 贡献比例 |
|---|---|---|---|---|---|
| 应杭夏 | 24219111218 | — | RBAC 权限体系（角色/权限/用户管理、JWT 认证、令牌黑名单）、商城域（商品/地址/订单/打赏/站点通知/文件上传）、操作审计日志、单元测试、Docker 部署与文档；Vue3 前端工程初版与基础页面骨架、验证码前端接入、标题字体样式 | `gallery-backend/.../{security,service,controller,mapper,dto}`、`gallery-backend/src/test`、`gallery-frontend/` 初版页面、`docs/` | 50% |
| 代庆婷 | 24219111225 | YouTing-151 | 工程骨架与数据库、登录初版、博主主页、合集、作品、点赞/收藏、评论、私信、举报、站内通知、统计、退货退款与身份编号；前端接口对接、全站视觉改版、分身份界面与新增页面 | `controller/{Profile,Collection,Work,Like,Collect,Comment,Message,Report,Notification,Stats}Controller.java`、`gallery-frontend/` 对接与改版页面 | 50% |

> 两人按 1:1 分工，贡献比例合计 100%；上表模块归属以 Git 提交历史为准，每条都可在 Git 历史里按作者筛出来核对。

## 功能概览

- 游客/访客：浏览作品与合集、点赞收藏、评论、下单购买、给博主打赏
- 博主：管理作品与合集、维护小店商品、发货、查看打赏与通知
- 管理员：用户与角色权限维护、商品运营、站点通知发布、订单发货
- 客服：改价改库存、订单发货、处理咨询

## 技术栈

- 后端：Java 17、Spring Boot 3.4.4、Spring Security + JWT、MyBatis、MySQL 8、Redis 7（黑名单 + 授权缓存，可降级）、Maven、Lombok、BCrypt
- 前端：Vue 3、Vite 5、Pinia、Vue Router 4、Axios、Element Plus
- 部署：Docker 多阶段构建 + Docker Compose（app / MySQL / Redis 一键起）
- 测试：JUnit 5、Mockito、H2、MockMvc、JaCoCo（当前 **205 个用例全部通过**，含 H2/MockMvc 全链路集成测试；整体指令覆盖率 69%、Service 层行覆盖率 70.4%，报告在 `target/site/jacoco/index.html`，存档截图见 [docs/coverage/](docs/coverage/)）

## 第三方依赖与代码声明

- 本项目**未使用**若依（RuoYi）、JeecgBoot、Pig 等现成全栈后台脚手架；RBAC 权限、登录认证、业务接口均为本项目自行实现，仅参考其设计思路。
- 后端开源依赖（`gallery-backend/pom.xml`）：

| 依赖 | 版本 | 用途 |
|---|---|---|
| Spring Boot Starter Web / Validation / AOP | 3.4.4（随父工程） | Web 框架、参数校验、审计切面 |
| Spring Security + spring-security-crypto | 随父工程 | 过滤器链、方法级鉴权、BCrypt 密码哈希 |
| MyBatis Spring Boot Starter | 3.0.4 | 数据访问层，手写 XML SQL |
| MySQL Connector/J | 随父工程 | MySQL 8 驱动 |
| Spring Data Redis | 随父工程 | Token 黑名单与授权缓存（可降级数据库） |
| JJWT | 0.12.6 | JWT 签发与解析 |
| Lombok | 随父工程 | 实体/VO 样板代码简化 |
| H2 / spring-security-test / spring-boot-starter-test | test | 内存库集成测试、MockMvc、Mockito、JUnit 5 |
| JaCoCo | 0.8.12 | 覆盖率统计 |

- 前端开源依赖（`gallery-frontend/package.json`）：

| 依赖 | 版本 | 用途 |
|---|---|---|
| Vue | 3.4.21 | 视图框架（组合式 API） |
| Vue Router | 4.3.0 | 路由与守卫 |
| Pinia | 2.1.7 | 登录状态管理 |
| Axios | 1.6.8 | HTTP 客户端封装 |
| Element Plus | 2.6.3 | UI 组件库 |
| Vite | 5.2.8 | 构建与开发服务器 |

- AI 工具使用情况、核心提示词原文与本人修改说明见 [docs/AI提示词记录.md](docs/AI提示词记录.md)。

## AI 使用说明

- **使用工具**：豆包（Doubao）大模型；未使用若依（RuoYi）、JeecgBoot、Pig 等现成后台脚手架，RBAC、登录认证与业务代码均为自行实现。
- **使用模块**：需求与角色归类、数据库/RBAC 表结构设计、认证与鉴权、订单事务与状态流转、单元测试、文件上传安全、前端骨架及开发排错。
- **核心 Prompt 留存**：认证、RBAC 权限校验、核心业务流程（订单）等关键模块的 Prompt 原文、对应代码文件与本人修改落地，逐条记录在 [docs/AI提示词记录.md](docs/AI提示词记录.md)。

## 目录结构

```
gallery/
├── gallery-backend/                后端 Spring Boot 工程
│   ├── sql/                        schema.sql / schema_rbac.sql / data.sql
│   ├── src/main/java/com/gallery/gallerybackend/
│   │   ├── common/                 统一返回 Result、业务异常、全局异常
│   │   ├── config/                 安全配置、Web 静态资源映射
│   │   ├── controller/             接口层（19 个控制器）
│   │   ├── service/                业务层（接口 + impl）
│   │   ├── mapper/                MyBatis 数据访问层
│   │   ├── entity/ dto/           实体与请求响应对象
│   │   └── security/               JWT、登录用户、权限判定
│   └── src/test/                   单元测试（各模块 Mockito 用例）
├── gallery-frontend/               前端 Vue 3 工程
│   ├── index.html  vite.config.js  package.json
│   └── src/
│       ├── api/                    axios 封装与各模块接口
│       ├── stores/                 用户登录状态（Pinia）
│       ├── router/                 路由与守卫
│       └── views/                  登录、主页、作品、合集、小店、订单、地址、后台 5 页
└── docs/                           架构设计、接口文档、两份开发任务清单、AI 提示词记录
```

## 数据库

- 库名：`gallery_db`，本地连接 `localhost:3306`，账号 `root` / 密码 `123456`
- 初始化顺序：`sql/schema.sql` → `sql/schema_rbac.sql` → `sql/data.sql`
- 共 23 张表：业务 18 张 + RBAC 5 张（role / permission / user_role / role_permission / token_blacklist）
- 演示账号（密码明文均为 `123456`）：

| 账号 | 角色 | 昵称 | 身份编号 |
|---|---|---|---|
| blogger01 | blogger 博主 | 听雨 | BG0000001 |
| admin01 | admin 管理员 | 管理小助手 | AD0000001 |
| service01 | service 客服 | 客服小助手 | SV0000001 |
| user01 | user 普通用户 | 访客小林 | USER0000001 |

## 本地运行

后端（端口 8080）：

```bash
cd gallery-backend
./mvnw spring-boot:run          # 或 mvn package 后 java -jar target/gallery-backend-0.0.1-SNAPSHOT.jar
```

> 双人协作，按下表分工；每一条都能在 Git 历史里按作者筛出来核对。

### 应杭夏（24219111218）负责

| 模块 | 内容 | 接口 |
|---|---|---|
| Spring Security + JWT | 无状态认证，登录签发 token，退出登录进黑名单 | `POST /api/auth/logout` 等 |
| 注册 | 普通用户注册 | `POST /api/auth/register` |
| RBAC 权限体系 | `role` / `permission` / `user_role` / `role_permission` / `token_blacklist` 五张表 + 51 条权限编码，`@PreAuthorize("@perm.has(...)")` 接口级鉴权 | — |
| 用户管理 | 用户分页、新增、改信息、启停用、分配角色、删除 | `/api/admin/users` 系列 |
| 角色管理 | 角色增删改查、权限矩阵维护 | `/api/admin/roles` 系列 |
| 商品管理 | 分页搜索、详情、上下架、改价改库存 | `/api/goods` 系列 |
| 收货地址 | 地址增删改查、默认地址、水平越权防护 | `/api/addresses` 系列 |
| 订单 | 下单事务扣库存防超卖、状态流转条件更新防并发覆盖 | `/api/orders` 系列 |
| 打赏 | 打赏对象由服务端按角色解析、禁止自赏、金额校验、博主查总额 | `/api/rewards` 系列 |
| 站点通知 | 管理员发布 / 删除、全员查看、分页搜索 | `/api/notices` 系列 |
| 文件上传 | 类型白名单、5MB 上限、防路径穿越、静态资源映射 | `POST /api/files/upload` |
| 操作审计日志 | `@Audit` 切面记录、敏感信息脱敏、管理员分页查询 | `/api/admin/audit-logs` 系列 |
| 单元测试 | 上列模块 Mockito 单测 + H2/MockMvc 全链路集成测试，全套 205 用例全部通过 | — |
| Docker 部署 | 多阶段 Dockerfile、Compose 编排 MySQL/Redis、免登录健康检查、部署文档 | `GET /api/health`、`Dockerfile`、`docker-compose.yml` |
| 前端初版与样式 | Vue3 工程初版与 14 个基础页面骨架（登录选身份/主页/小店/订单/地址/管理后台）、登录注册页图形验证码前端接入、标题 Orbitron 艺术字体与全局加粗 | — |

### 代庆婷（GitHub: YouTing-151，24219111225）负责

| 模块 | 内容 | 接口 |
|---|---|---|
| 工程骨架 / 数据库 | Spring Boot 3.4.4 工程、业务表 DDL + 种子数据 | — |
| 通用基础设施 | `Result`、`BusinessException`、`GlobalExceptionHandler`、`RoleConstant` | — |
| 实体层 / 用户数据层 | 业务表实体、UserMapper、BlogProfileMapper | — |
| 登录（初版） | BCrypt 校验、状态校验、所选身份与账号角色一致 | `POST /api/auth/login` |
| 博主主页 | 主页信息查询与修改 | `GET/PUT /api/profile` |
| 合集管理 | 无限嵌套（`parent_id` 自关联）、树形返回、父合集校验、防环、删除占用校验 | `/api/collections` |
| 作品管理 | 分页筛选（关键词 / 合集 / 类型）、类型白名单、合集归属校验、liked/collected 回填 | `/api/works` |
| 点赞 | 插入记录与计数 +1 同事务、重复点赞幂等、唯一键冲突兜底、`GREATEST` 防负 | `POST/DELETE /api/works/{id}/like` |
| 收藏 | 与点赞对称 + 我的收藏列表 | `/api/works/{id}/collect`、`GET /api/works/collected` |
| 评论 | 分页（联表带昵称头像）、空白内容拒绝、作者自删 / 管理员凭 `comment:delete` 删任意、评论评分 | `/api/works/{id}/comments`、`DELETE /api/comments/{id}` |
| 私信 | 会话与私信消息、一键私信博主、私信中心 | `/api/messages/**` |
| 举报 | 作品 / 评论举报提交、举报后台查看与处理 | `/api/reports/**` |
| 站内通知 | Notification 实体 / 服务 / 控制器与前端展示 | `/api/notifications/**` |
| 站点统计 | 首页与后台数据汇总统计 | `/api/stats/**` |
| 交易增强 | 退货退款、订单支付退款、身份编号、头像昵称修改、博主内容权限保护 | `/api/orders/**`、`/api/profile` |
| 前端对接与改版 | 合集树/作品列表/详情/收藏的 API 封装与页面对接；黑白赛博朋克全站视觉改版；登录改版、分身份界面、评论区私信举报、私信中心、订单支付退款、角色权限只读；反馈中心、站内通知、身份编号等新增页面与演示种子图片 | — |

前端（端口 5173，已配置 `/api` 与 `/uploads` 代理到 8080）：

```bash
cd gallery-frontend
npm install
npm run dev                     # 浏览器打开 http://localhost:5173
```

测试与覆盖率：

```bash
cd gallery-backend
mvn test                        # 205 个用例全部通过；报告：target/site/jacoco/index.html
```

覆盖率报告（JaCoCo 0.8.12）存档截图：

| 整体覆盖率 | Service 层覆盖率 |
|---|---|
| ![整体覆盖率](docs/coverage/coverage-overall.png) | ![Service 层覆盖率](docs/coverage/coverage-service.png) |

- 整体指令覆盖率 69%，整体行覆盖率 71.1%；**Service 层行覆盖率 70.4%**（≥60% 达标线）。
- 覆盖场景：注册（含重复账号）、登录成功/失败/锁定、退出后旧 Token 失效、无权限 403、数据归属越权拦截、订单状态流转与库存扣减、文件上传白名单与路径穿越。
- 含 3 个 Controller 层测试（Auth / AuditLog / Health）与 H2 + MockMvc 全链路集成测试。

## Docker 部署

```bash
cp .env.example .env            # 改掉数据库密码与 JWT 密钥
docker compose up -d --build    # 起 app + mysql + redis
curl http://localhost:8080/api/health
```

- 健康检查 `GET /api/health` 免登录，返回 `status=UP` 与当前黑名单/缓存模式；
- 容器里 `GALLERY_BLACKLIST_MODE=redis`、`GALLERY_CACHE_MODE=redis`，Redis 不可用时自动降级数据库；
- 数据库初始化脚本按 `01-schema.sql` → `02-rbac.sql` → `03-data.sql` 挂载执行；
- 详细步骤、环境变量、公网 Nginx 与排错见 [docs/部署文档.md](docs/部署文档.md)。

## 文档索引

| 文档 | 内容 |
|---|---|
| [docs/架构设计.md](docs/架构设计.md) | 技术栈、分层架构图、ER 图、RBAC 矩阵、关键业务设计 |
| [docs/接口文档.md](docs/接口文档.md) | 全部接口的方法、路径、入参、权限码 |
| [docs/开发拆分清单1.md](docs/开发拆分清单1.md) | 应杭夏模块：核心项 22 批 + 附加分项 A1–A6 的提交规划 |
| [docs/开发拆分清单2.md](docs/开发拆分清单2.md) | 代庆婷模块：合集/作品/点赞/收藏/评论/私信/举报/通知/统计/交易增强与前端对接改版 |
| [docs/AI提示词记录.md](docs/AI提示词记录.md) | 与 AI 协作的主要提示词、产出与排错记录 |
| [docs/部署文档.md](docs/部署文档.md) | Docker Compose 一键部署、环境变量、公网 Nginx 与排错 |

## 开发进度

已完成（本仓库当前代码）：

| 模块 | 内容 | 接口 |
|---|---|---|
| 工程骨架 | Spring Boot 3.4.4 工程、依赖、application.yml | — |
| 数据库设计 | 23 张表 DDL + 演示种子数据 | — |
| 通用基础设施 | 统一返回 `Result`、业务异常、全局异常（400/401/403） | — |
| RBAC | 角色/权限/用户管理、角色权限矩阵维护 | `/api/admin/**` |
| 登录认证 | JWT 签发与校验、退出令牌黑名单、所选身份一致性校验 | `/api/auth/**` |
| 博主主页 | 主页信息查询、头像/签名修改 | `/api/profile` |
| 合集 | 无限嵌套树、父合集校验、防环、占用校验 | `/api/collections/**` |
| 作品 | 分页筛选、类型白名单、点赞收藏状态回填 | `/api/works/**` |
| 点赞 / 收藏 | 事务内计数、幂等、唯一键兜底、我的收藏列表 | `/api/works/{id}/like`、`/api/works/{id}/collect` |
| 评论 | 分页查询、作者/管理员两种删除权限 | `/api/works/{id}/comments` |
| 商品 | 增删改查、上下架、改价改库存 | `/api/goods/**` |
| 收货地址 | CRUD、默认地址、归属校验 | `/api/addresses/**` |
| 订单 | 下单原子扣库存、状态机流转、取消回补 | `/api/orders/**` |
| 站点通知 | 发布 / 列表 / 删除 | `/api/notices/**` |
| 打赏 | 打赏、记录、总额 | `/api/rewards/**` |
| 文件上传 | 白名单、5MB 限制、防路径穿越、静态映射 | `/api/files/upload` |
| 前端 | 登录、主页、作品详情、合集、小店、订单、地址、管理后台 | 全部页面可运行 |

两人分工的代码均已合入主干，按作者筛选 Git 历史即可核对。

### 附加分项（A1–A6）

| 项 | 内容 | 状态 |
|---|---|---|
| A1 | 登录失败 5 次锁定 15 分钟（内存计数 + 剩余解锁时间提示） | 已完成 |
| A2 | 图形验证码（JDK2D 绘制算式图、2 分钟过期、一次性消费、登录/注册接入） | 已完成 |
| A3 | 操作审计日志（`@Audit` 切面 + 敏感信息脱敏 + 管理员分页查询） | 已完成 |
| A4 | Redis：退出登录黑名单（到期自动回收 + 库兜底）、角色权限热点缓存（变更即时失效） | 已完成 |
| A5 | 自动化测试进阶：H2 + MockMvc 全链路集成测试，全套 205 用例全部通过 | 已完成 |
| A6 | 公网部署：多阶段 Dockerfile + Compose 编排 MySQL/Redis/应用 + 健康检查 + 部署文档 | 已完成 |

## 角色约定

| 角色 | 标识 | 权限范围 |
|---|---|---|
| blogger | 博主 | 主页、合集、作品、商品全部管理权限 |
| admin | 管理员 | 删评论、发布通知、拉黑用户、调整权限 |
| service | 客服 | 回复商品咨询、管理库存与价格 |
| user | 普通用户 | 浏览、点赞、收藏、评论、下单、打赏 |
