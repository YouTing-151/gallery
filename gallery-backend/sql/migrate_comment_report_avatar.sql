-- ============================================================
-- 增量迁移：评论评分 / 评论点赞 / 举报 / 种子作品
-- 适用：已经用旧版 schema.sql 建过库的本地数据库，执行一次即可
-- ============================================================
USE gallery_db;

-- 1. 评论表：增加 1-5 星评分、点赞数
ALTER TABLE `comment`
    ADD COLUMN `rating` TINYINT NOT NULL DEFAULT 5 COMMENT '评分：1-5星' AFTER `content`,
    ADD COLUMN `like_count` INT NOT NULL DEFAULT 0 COMMENT '点赞数（冗余计数）' AFTER `rating`;

-- 2. 评论点赞表（同一用户对同一评论仅一条记录）
CREATE TABLE IF NOT EXISTS `comment_like` (
    `id`          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键ID',
    `comment_id`  BIGINT UNSIGNED NOT NULL COMMENT '被点赞评论ID',
    `user_id`     BIGINT UNSIGNED NOT NULL COMMENT '点赞用户ID',
    `create_time` DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '点赞时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_comment_user` (`comment_id`, `user_id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT ='评论点赞表';

-- 3. 举报表（可举报评论或用户）
CREATE TABLE IF NOT EXISTS `report` (
    `id`           BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键ID',
    `reporter_id`  BIGINT UNSIGNED NOT NULL COMMENT '举报人ID',
    `target_type`  VARCHAR(20)     NOT NULL COMMENT '被举报对象类型：comment/user',
    `target_id`    BIGINT UNSIGNED NOT NULL COMMENT '被举报对象ID',
    `reason`       VARCHAR(50)     NOT NULL COMMENT '举报原因',
    `detail`       VARCHAR(500)    DEFAULT NULL COMMENT '补充说明',
    `status`       VARCHAR(20)     NOT NULL DEFAULT 'pending' COMMENT '状态：pending待处理/resolved已处理/rejected已驳回',
    `handler_id`   BIGINT UNSIGNED DEFAULT NULL COMMENT '处理人ID',
    `handle_note`  VARCHAR(255)    DEFAULT NULL COMMENT '处理说明',
    `handle_time`  DATETIME        DEFAULT NULL COMMENT '处理时间',
    `create_time`  DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '举报时间',
    PRIMARY KEY (`id`),
    KEY `idx_status` (`status`),
    KEY `idx_target` (`target_type`, `target_id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT ='举报表';

-- 4. 新增权限：查看举报 / 处理举报（只授予博主、管理员）
INSERT INTO `permission` (`id`, `code`, `name`, `module`) VALUES
(53, 'report:list',   '查看举报', 'report'),
(54, 'report:handle', '处理举报', 'report');

INSERT INTO `role_permission` (`role_id`, `permission_id`) VALUES
(1, 53), (1, 54),
(2, 53), (2, 54);

-- 5. 博主种子作品（配套图片在 gallery-backend/uploads/seed/ 下）
INSERT INTO `work` (`collection_id`, `title`, `content`, `type`, `cover_url`, `resource_url`, `like_count`, `collect_count`) VALUES
(1, '霓虹残像', '雨后的霓虹街道，黑白影像里的赛博夜景。', 'image', '/uploads/seed/neon.jpg',       '/uploads/seed/neon.jpg',       0, 0),
(2, '机械之眼', '机械义眼的特写练习，金属与光的冷峻质感。', 'image', '/uploads/seed/mech-eye.jpg',    '/uploads/seed/mech-eye.jpg',   0, 0),
(1, '数据雨夜', '高架桥下的雨夜城市，雾气与灯光的层叠。',   'image', '/uploads/seed/data-rain.jpg',   '/uploads/seed/data-rain.jpg',  0, 0),
(2, '终端之光', '一台旧终端机的屏幕亮光，复古未来主义。',   'image', '/uploads/seed/terminal.jpg',    '/uploads/seed/terminal.jpg',   0, 0);