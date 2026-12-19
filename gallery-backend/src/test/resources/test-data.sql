-- ============================================================
-- 集成测试初始化数据：角色、权限与角色权限矩阵
-- 与 sql/schema_rbac.sql 中的种子保持一致；用户数据由测试代码创建
-- ============================================================

INSERT INTO role (id, code, name, description) VALUES
(1, 'blogger', '博主', '站点主人，拥有全部管理权限'),
(2, 'admin', '管理员', '站点管理员：用户与权限管理、删违规评论、发通知、拉黑用户'),
(3, 'service', '客服', '店铺客服：商品价格与库存维护、订单发货、回复咨询'),
(4, 'user', '普通用户', '访客：浏览、点赞、收藏、评论、下单、打赏');

INSERT INTO permission (id, code, name, module) VALUES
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
(56, 'message:private',    '查看用户私信',     'message');

INSERT INTO role_permission (role_id, permission_id)
SELECT 1, p.id FROM permission p;

INSERT INTO role_permission (role_id, permission_id)
SELECT 2, p.id FROM permission p
WHERE p.code IN ('auth:me','user:list','user:create','user:update','user:delete','user:status',
                 'user:assign-role','role:list','role:update','role:assign-perm','comment:list',
                 'comment:delete','notice:list','notice:create','notice:delete','order:list',
                 'order:detail','goods:list','work:list','collection:list','reward:list','audit:list',
                 'report:list','report:handle','message:service','like:add','like:remove','collect:add','collect:remove');

INSERT INTO role_permission (role_id, permission_id)
SELECT 3, p.id FROM permission p
WHERE p.code IN ('auth:me','goods:list','goods:update','goods:status','goods:stock','order:list',
                 'order:detail','order:ship','comment:list','comment:create','work:list',
                 'collection:list','notice:list','message:service','like:add','like:remove','collect:add','collect:remove');

INSERT INTO role_permission (role_id, permission_id)
SELECT 4, p.id FROM permission p
WHERE p.code IN ('auth:me','work:list','collection:list','comment:list','comment:create',
                 'like:add','like:remove','collect:add','collect:remove','goods:list',
                 'order:list','order:detail','order:create','order:pay','order:cancel','order:complete',
                 'address:list','address:create','address:update','address:delete','notice:list',
                 'reward:create');
