-- 订单售后：客服/管理员/博主 可处理退货退款，也可关闭用户待付款订单
USE gallery_db;

INSERT INTO permission (id, code, name, module) VALUES
(57, 'order:refund', '订单退货退款', 'order');

-- 博主：全部权限（新增权限直接补授）
INSERT INTO role_permission (role_id, permission_id) VALUES (1, 57);

-- 管理员：可以关闭待付款订单、处理退货退款
INSERT INTO role_permission (role_id, permission_id) VALUES (2, 57);
INSERT IGNORE INTO role_permission (role_id, permission_id) VALUES (2, 41);

-- 客服：可以关闭待付款订单、处理退货退款
INSERT INTO role_permission (role_id, permission_id) VALUES (3, 57);
INSERT IGNORE INTO role_permission (role_id, permission_id) VALUES (3, 41);

-- 订单状态注释补充 refunded
ALTER TABLE orders MODIFY COLUMN status VARCHAR(20) NOT NULL DEFAULT 'pending'
  COMMENT '状态：pending待付款/paid已付款/shipped已发货/done已完成/cancelled已取消/refunded已退款';