-- ============================================================
-- 增量迁移：售后咨询（用户↔客服/博主）+ 用户私信
-- 适用：已经用旧版 schema.sql 建过库的本地数据库，执行一次即可
-- ============================================================
USE gallery_db;

-- 1. 会话表：type = 'service' 售后咨询（user_a=咨询用户，user_b=0 表示客服台）
--              type = 'private' 用户私信（user_a/user_b 按 ID 从小到大存放）
CREATE TABLE IF NOT EXISTS `conversation` (
    `id`           BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键ID',
    `type`         VARCHAR(20)     NOT NULL COMMENT '会话类型：service售后咨询 / private用户私信',
    `user_a_id`    BIGINT UNSIGNED NOT NULL COMMENT '一方用户ID（service 时为咨询用户）',
    `user_b_id`    BIGINT UNSIGNED NOT NULL DEFAULT 0 COMMENT '另一方用户ID（service 固定为 0）',
    `last_message` VARCHAR(500)    DEFAULT NULL COMMENT '最后一条消息摘要',
    `last_time`    DATETIME        DEFAULT NULL COMMENT '最后一条消息时间',
    `create_time`  DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time`  DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_conv` (`type`, `user_a_id`, `user_b_id`),
    KEY `idx_user_b` (`user_b_id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT ='会话表（售后咨询/用户私信）';

-- 2. 消息表
CREATE TABLE IF NOT EXISTS `message` (
    `id`              BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键ID',
    `conversation_id` BIGINT UNSIGNED NOT NULL COMMENT '所属会话ID',
    `from_user_id`    BIGINT UNSIGNED NOT NULL COMMENT '发送者ID',
    `content`         VARCHAR(500)    NOT NULL COMMENT '消息内容',
    `is_read`         TINYINT         NOT NULL DEFAULT 0 COMMENT '对方是否已读：0未读 1已读',
    `create_time`     DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '发送时间',
    PRIMARY KEY (`id`),
    KEY `idx_conv` (`conversation_id`, `id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT ='消息表';

-- 3. 新增权限：售后咨询（客服/博主/管理员）、查看用户私信（博主）
INSERT INTO `permission` (`id`, `code`, `name`, `module`) VALUES
(55, 'message:service', '查看与回复售后咨询', 'message'),
(56, 'message:private', '查看用户私信',       'message');

INSERT INTO `role_permission` (`role_id`, `permission_id`) VALUES
(1, 55), (1, 56),
(2, 55),
(3, 55);