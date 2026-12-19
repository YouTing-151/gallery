-- 点赞/收藏是所有登录身份都应有的互动权限，补齐管理员和客服
USE gallery_db;

INSERT INTO role_permission (role_id, permission_id)
SELECT r.id, p.id
FROM role r
JOIN permission p ON p.code IN ('like:add', 'like:remove', 'collect:add', 'collect:remove')
WHERE r.code IN ('admin', 'service')
  AND NOT EXISTS (
      SELECT 1 FROM role_permission rp
      WHERE rp.role_id = r.id AND rp.permission_id = p.id
  );