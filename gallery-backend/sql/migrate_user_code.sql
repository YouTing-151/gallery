-- 昵称允许重复，身份用唯一编号区分：用户 USER + 7位ID，博主 BG，管理员 AD，客服 SV
USE gallery_db;

UPDATE `user` SET user_code = CONCAT(
  CASE role WHEN 'blogger' THEN 'BG' WHEN 'admin' THEN 'AD' WHEN 'service' THEN 'SV' ELSE 'USER' END,
  LPAD(id, 7, '0')
);