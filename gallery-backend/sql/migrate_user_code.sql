-- 昵称允许重复，身份用唯一编号区分：
-- 固定前缀（博主 BG / 管理员 AD / 客服 SV / 普通用户 USER）+ 该身份下按创建顺序排列的 7 位序号
-- 本脚本把现有账号按各身份内的 id 顺序重新编号为 0000001、0000002 ...
USE gallery_db;

-- 先把旧编号改成临时值，避免更新过程中撞 uk_user_code 唯一约束
UPDATE `user` SET user_code = CONCAT('TMP', id);

UPDATE `user` u
JOIN (
  SELECT id, CONCAT(prefix, LPAD(seq, 7, '0')) AS new_code
  FROM (
    SELECT id,
           CASE role
             WHEN 'blogger' THEN 'BG'
             WHEN 'admin' THEN 'AD'
             WHEN 'service' THEN 'SV'
             ELSE 'USER'
           END AS prefix,
           ROW_NUMBER() OVER (
             PARTITION BY CASE role
               WHEN 'blogger' THEN 'BG'
               WHEN 'admin' THEN 'AD'
               WHEN 'service' THEN 'SV'
               ELSE 'USER'
             END
             ORDER BY id
           ) AS seq
    FROM `user`
  ) t
) x ON u.id = x.id
SET u.user_code = x.new_code;