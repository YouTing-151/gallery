-- 站内通知表：消息、举报处理、订单/发货等事件
USE gallery_db;

CREATE TABLE IF NOT EXISTS `notification` (
    `id`          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键ID',
    `user_id`     BIGINT UNSIGNED NOT NULL COMMENT '接收通知的用户ID',
    `type`        VARCHAR(20)     NOT NULL DEFAULT 'system' COMMENT '类型：message消息/report举报/order订单/system系统',
    `title`       VARCHAR(100)    NOT NULL COMMENT '通知标题',
    `content`     VARCHAR(500)    DEFAULT NULL COMMENT '通知内容',
    `link`        VARCHAR(255)    DEFAULT NULL COMMENT '点击后跳转的前端路由',
    `is_read`     TINYINT         NOT NULL DEFAULT 0 COMMENT '0未读 1已读',
    `create_time` DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '通知时间',
    PRIMARY KEY (`id`),
    KEY `idx_notification_user` (`user_id`, `is_read`, `create_time`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT ='站内通知表';