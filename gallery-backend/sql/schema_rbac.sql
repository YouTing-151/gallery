-- ============================================================
-- Gallery · RBAC 权限体系扩展脚本（在 schema.sql 之后执行）
-- 新增 5 张表：role（角色）、permission（权限）、user_role（用户-角色）、
--            role_permission（角色-权限）、token_blacklist（退出登录令牌黑名单）
-- 说明：原 user 表的 role 字段保留为「主角色」，用于登录时身份一致性校验；
--      真正的多角色授权以 user_role 表为准，权限以 role_permission 表为准。
-- ============================================================
CREATE DATABASE IF NOT EXISTS gallery_db DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
USE gallery_db;

DROP TABLE IF EXISTS `role_permission`;
DROP TABLE IF EXISTS `user_role`;
DROP TABLE IF EXISTS `permission`;
DROP TABLE IF EXISTS `role`;
DROP TABLE IF EXISTS `token_blacklist`;

-- 1. 角色表
CREATE TABLE `role` (
    `id`          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键ID',
    `code`        VARCHAR(30)     NOT NULL COMMENT '角色编码：blogger/admin/service/user',
    `name`        VARCHAR(50)     NOT NULL COMMENT '角色名称',
    `description` VARCHAR(200)    DEFAULT NULL COMMENT '角色说明',
    `create_time` DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_role_code` (`code`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT ='角色表';

-- 2. 权限表（细化到接口/操作级别，如 goods:create）
CREATE TABLE `permission` (
    `id`          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键ID',
    `code`        VARCHAR(60)     NOT NULL COMMENT '权限编码：模块:操作',
    `name`        VARCHAR(60)     NOT NULL COMMENT '权限名称',
    `module`      VARCHAR(30)     NOT NULL COMMENT '所属模块',
    `description` VARCHAR(200)    DEFAULT NULL COMMENT '权限说明',
    `create_time` DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_permission_code` (`code`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT ='权限表';

-- 3. 用户-角色关联表（一个用户可拥有多个角色）
CREATE TABLE `user_role` (
    `id`          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键ID',
    `user_id`     BIGINT UNSIGNED NOT NULL COMMENT '用户ID',
    `role_id`     BIGINT UNSIGNED NOT NULL COMMENT '角色ID',
    `create_time` DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '授权时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_user_role` (`user_id`, `role_id`),
    KEY `idx_user_id` (`user_id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT ='用户-角色关联表';

-- 4. 角色-权限关联表（权限可配置，改这里即时生效，不写死在代码里）
CREATE TABLE `role_permission` (
    `id`            BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键ID',
    `role_id`       BIGINT UNSIGNED NOT NULL COMMENT '角色ID',
    `permission_id` BIGINT UNSIGNED NOT NULL COMMENT '权限ID',
    `create_time`   DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '授权时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_role_permission` (`role_id`, `permission_id`),
    KEY `idx_role_id` (`role_id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT ='角色-权限关联表';

-- 5. 令牌黑名单表（退出登录后在服务端使 JWT 立即失效）
CREATE TABLE `token_blacklist` (
    `id`          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键ID',
    `token_hash`  VARCHAR(64)     NOT NULL COMMENT 'Token 的 SHA-256 摘要，避免明文入库',
    `user_id`     BIGINT UNSIGNED NOT NULL COMMENT '所属用户ID',
    `expire_time` DATETIME        NOT NULL COMMENT 'Token 原有过期时间，过期后记录可清理',
    `create_time` DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '加入黑名单时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_token_hash` (`token_hash`),
    KEY `idx_expire_time` (`expire_time`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT ='令牌黑名单表';

-- ------------------------------------------------------------
-- 初始化角色
-- ------------------------------------------------------------
INSERT INTO `role` (`id`, `code`, `name`, `description`) VALUES
(1, 'blogger', '博主',   '站点主人，拥有全部管理权限'),
(2, 'admin',   '管理员', '站点管理员：用户与权限管理、删违规评论、发通知、拉黑用户'),
(3, 'service', '客服',   '店铺客服：商品价格与库存维护、订单发货、回复咨询'),
(4, 'user',    '普通用户', '访客：浏览、点赞、收藏、评论、下单、打赏');

-- ------------------------------------------------------------
-- 初始化权限（接口/操作级）
-- ------------------------------------------------------------
INSERT INTO `permission` (`id`, `code`, `name`, `module`) VALUES
(1,  'auth:me',            '查询当前用户权限', 'auth'),
(2,  'profile:update',     '修改博主主页',     'profile'),
(3,  'user:list',          '查看用户列表',     'user'),
(4,  'user:create',        '新增用户',         'user'),
(5,  'user:update',        '修改用户',         'user'),
(6,  'user:delete',        '删除用户',         'user'),
(7,  'user:status',        '禁用/启用用户',    'user'),
(8,  'user:assign-role',   '给用户分配角色',   'user'),
(9,  'role:list',          '查看角色列表',     'role'),
(10, 'role:create',        '新增角色',         'role'),
(11, 'role:update',        '修改角色',         'role'),
(12, 'role:delete',        '删除角色',         'role'),
(13, 'role:assign-perm',   '给角色分配权限',   'role'),
(14, 'collection:list',    '查看合集',         'collection'),
(15, 'collection:create',  '新增合集',         'collection'),
(16, 'collection:update',  '修改合集',         'collection'),
(17, 'collection:delete',  '删除合集',         'collection'),
(18, 'work:list',          '查看作品',         'work'),
(19, 'work:create',        '上传作品',         'work'),
(20, 'work:update',        '修改作品',         'work'),
(21, 'work:delete',        '删除作品',         'work'),
(22, 'comment:list',       '查看评论',         'comment'),
(23, 'comment:create',     '发表评论',         'comment'),
(24, 'comment:delete',     '删除评论',         'comment'),
(25, 'like:add',           '点赞',             'like'),
(26, 'like:remove',        '取消点赞',         'like'),
(27, 'collect:add',        '收藏',             'collect'),
(28, 'collect:remove',     '取消收藏',         'collect'),
(29, 'goods:list',         '查看商品',         'goods'),
(30, 'goods:create',       '新增商品',         'goods'),
(31, 'goods:update',       '修改商品',         'goods'),
(32, 'goods:delete',       '删除商品',         'goods'),
(33, 'goods:status',       '商品上下架',       'goods'),
(34, 'goods:stock',        '修改库存与价格',   'goods'),
(35, 'order:list',         '查看订单',         'order'),
(36, 'order:detail',       '查看订单详情',     'order'),
(37, 'order:create',       '创建订单',         'order'),
(38, 'order:pay',          '订单付款',         'order'),
(39, 'order:ship',         '订单发货',         'order'),
(40, 'order:complete',     '确认收货完成',     'order'),
(41, 'order:cancel',       '取消订单',         'order'),
(42, 'address:list',       '查看收货地址',     'address'),
(43, 'address:create',     '新增收货地址',     'address'),
(44, 'address:update',     '修改收货地址',     'address'),
(45, 'address:delete',     '删除收货地址',     'address'),
(46, 'notice:list',        '查看站点通知',     'notice'),
(47, 'notice:create',      '发布站点通知',     'notice'),
(48, 'notice:delete',      '删除站点通知',     'notice'),
(49, 'reward:create',      '打赏博主',         'reward'),
(50, 'reward:list',        '查看打赏记录',     'reward'),
(51, 'file:upload',        '文件上传',         'file'),
(52, 'audit:list',         '查看审计日志',     'audit'),
(53, 'report:list',        '查看举报',         'report'),
(54, 'report:handle',      '处理举报',         'report'),
(55, 'message:service',    '查看与回复售后咨询', 'message'),
(56, 'message:private',    '查看用户私信',     'message'),
(57, 'order:refund',       '订单退货退款',     'order');

-- ------------------------------------------------------------
-- 角色 × 权限矩阵（可在管理后台调整，代码中不写死）
-- ------------------------------------------------------------
-- 博主：全部权限
INSERT INTO `role_permission` (`role_id`, `permission_id`)
SELECT 1, p.id FROM `permission` p;

-- 管理员：用户/角色/评论/通知/订单查看 + 浏览类
INSERT INTO `role_permission` (`role_id`, `permission_id`)
SELECT 2, p.id FROM `permission` p
WHERE p.code IN ('auth:me','user:list','user:create','user:update','user:delete','user:status',
                 'role:list','comment:list',
                 'comment:delete','notice:list','notice:create','notice:delete','order:list',
                 'order:detail','order:cancel','order:refund','goods:list','work:list','collection:list','reward:list','audit:list',
                 'like:add','like:remove','collect:add','collect:remove',
                 'report:list','report:handle','message:service');

-- 客服：商品价格库存、订单发货、回复咨询
INSERT INTO `role_permission` (`role_id`, `permission_id`)
SELECT 3, p.id FROM `permission` p
WHERE p.code IN ('auth:me','goods:list','goods:update','goods:status','goods:stock','order:list',
                 'order:detail','order:ship','order:cancel','order:refund','comment:list','comment:create','work:list',
                 'like:add','like:remove','collect:add','collect:remove',
                 'collection:list','notice:list','message:service');

-- 普通用户：浏览、互动、下单、打赏
INSERT INTO `role_permission` (`role_id`, `permission_id`)
SELECT 4, p.id FROM `permission` p
WHERE p.code IN ('auth:me','work:list','collection:list','comment:list','comment:create',
                 'like:add','like:remove','collect:add','collect:remove','goods:list',
                 'order:list','order:detail','order:create','order:pay','order:cancel','order:complete',
                 'address:list','address:create','address:update','address:delete','notice:list',
                 'reward:create');

-- 演示账号的角色绑定（与 data.sql 中的 4 个账号对应）
INSERT INTO `user_role` (`user_id`, `role_id`) VALUES
(1, 1),
(2, 2),
(3, 3),
(4, 4);
