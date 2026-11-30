# Gallery · 博主作品画廊

单博主个人画廊站点：作品 / 合集展示、点赞收藏评论、小店商品与订单，支持博主、管理员、客服、普通用户四类角色。

## 团队与分工表

| 姓名 | 学号 | 负责模块 | 主要文件 / 目录 | 贡献比例 |
|---|---|---|---|---|
| 应杭夏 | 24219111218 | RBAC 权限体系（角色/权限/用户管理、JWT 登录、令牌黑名单）、商城域（商品/地址/订单/通知/打赏/文件上传）、单元测试、Vue 3 前端 | gallery-backend/src/main/java/.../security、service、controller、src/test、gallery-frontend | 50% |
| 队友姓名 | 队友学号 | 登录认证、博主主页、合集、作品、点赞收藏、评论 | controller/AuthController.java、controller/ProfileController.java、controller/CollectionController.java、controller/WorkController.java、controller/CommentController.java | 50% |

> 两人按 1:1 分工，后端业务代码与单元测试均有各自提交；提交记录可在 Git 历史中按作者核对。

## 技术栈

- 后端：Java 17、Spring Boot 3.4.4、MyBatis、MySQL 8、Maven、Lombok、BCrypt 密码加密
- 前端：Vue3（`gallery-frontend/`，由应杭夏开发中）

## 目录结构

```
gallery/
├── gallery-backend/            后端 Spring Boot 工程
│   ├── sql/                    建表脚本 schema.sql 与种子数据 data.sql
│   └── src/main/java/com/gallery/gallerybackend/
│       ├── common/             统一返回 Result、业务异常、全局异常、角色常量
│       ├── controller/         接口层
│       ├── service/            业务层（接口 + impl）
│       ├── mapper/             MyBatis 数据访问层
│       ├── entity/             数据库实体类
│       ├── dto/                请求 / 响应对象
│       └── util/               工具类（密码加密）
└── gallery-frontend/           前端工程（待开发）
```

## 数据库

- 库名：`gallery_db`，本地连接 `localhost:3306`，账号 `root` / 密码 `123456`
- 初始化顺序：先执行 `sql/schema.sql` 建库建表，再执行 `sql/data.sql` 写入演示数据
- 演示账号（密码明文均为 `123456`）：

| 账号 | 角色 | 昵称 | 身份编号 |
|---|---|---|---|
| blogger01 | blogger 博主 | 听雨 | BG10001 |
| admin01 | admin 管理员 | 管理小助手 | AD10001 |
| service01 | service 客服 | 客服小助手 | SV10001 |
| user01 | user 普通用户 | 访客小林 | U10001 |

## 本地运行

- 环境：JDK 17、MySQL 8、Maven Wrapper（无需单独安装 Maven）
- 后端：进入 `gallery-backend/`，执行 `./mvnw spring-boot:run`，端口 `8080`

## 后端开发进度与分工清单

> 双人协作，按下表分工；每一条都能在 Git 历史里按作者筛出来核对。

### 应杭夏（GitHub: gggit2026）负责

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
| 单元测试 | 上列模块的 Mockito 单测（Auth / JwtUtil / Permission / Address / Goods / Order / Role / UserAdmin / User） | — |
| 前端 | Vue3 前端（`gallery-frontend/`，进行中） | — |

### YouTing-151 负责

| 模块 | 内容 | 接口 |
|---|---|---|
| 工程骨架 / 数据库 | Spring Boot 3.4.4 工程、12 张表 DDL + 种子数据 | — |
| 通用基础设施 | `Result`、`BusinessException`、`GlobalExceptionHandler`、`RoleConstant` | — |
| 实体层 / 用户数据层 | 12 张表实体、UserMapper、BlogProfileMapper | — |
| 登录（初版） | BCrypt 校验、状态校验、所选身份与账号角色一致 | `POST /api/auth/login` |
| 博主主页 | 主页信息查询与修改 | `GET/PUT /api/profile` |
| 合集管理 | 无限嵌套（`parent_id` 自关联）、树形返回、父合集校验、防环、删除占用校验 | `/api/collections` |
| 作品管理 | 分页筛选（关键词 / 合集 / 类型）、类型白名单、合集归属校验、liked/collected 回填 | `/api/works` |
| 点赞 | 插入记录与计数 +1 同事务、重复点赞幂等、唯一键冲突兜底、`GREATEST` 防负 | `POST/DELETE /api/works/{id}/like` |
| 收藏 | 与点赞对称 + 我的收藏列表 | `/api/works/{id}/collect`、`GET /api/works/collected` |
| 评论 | 分页（联表带昵称头像）、空白内容拒绝、作者自删 / 管理员凭 `comment:delete` 删任意 | `/api/works/{id}/comments`、`DELETE /api/comments/{id}` |

### 📋 待开发

| 模块 | 主要内容 |
|---|---|
| 站点通知 | 管理员发布通知、通知列表 |
| 打赏 | 用户对博主打赏记录 |
| 文件上传 | 头像、作品资源、商品封面上传 |
| 前端页面 | 登录页、主页、作品详情、小店等（应杭夏进行中） |

### 测试现状

后端单元测试共 **100 个**，`mvnw test` 全绿（应杭夏 68 个 + YouTing-151 新增 26 个 + 原骨架 1 个）。

## 角色约定

| 角色 | 标识 | 权限范围 |
|---|---|---|
| blogger | 博主 | 主页、合集、作品、商品全部管理权限 |
| admin | 管理员 | 删评论、发布通知、拉黑用户、调整权限 |
| service | 客服 | 回复商品咨询、管理库存与价格 |
| user | 普通用户 | 浏览、点赞、收藏、评论、下单、打赏 |
