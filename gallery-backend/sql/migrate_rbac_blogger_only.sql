-- 角色权限：仅博主可修改角色权限与给用户分配角色；管理员仅可查看角色列表
USE gallery_db;

DELETE rp FROM role_permission rp
JOIN permission p ON p.id = rp.permission_id
WHERE rp.role_id = 2 AND p.code IN ('role:update', 'role:assign-perm', 'user:assign-role');