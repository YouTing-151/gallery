-- ============================================================
-- 集成测试专用建表脚本（H2，MySQL 兼容模式）
-- 表结构对齐 sql/schema.sql 与 sql/schema_rbac.sql，去掉 MySQL 专有的
-- ENGINE / CHARSET / COMMENT 子句，便于在内存库里跑全链路测试
-- ============================================================

DROP TABLE IF EXISTS user_role;
DROP TABLE IF EXISTS role_permission;
DROP TABLE IF EXISTS permission;
DROP TABLE IF EXISTS role;
DROP TABLE IF EXISTS token_blacklist;
DROP TABLE IF EXISTS audit_log;
DROP TABLE IF EXISTS reward;
DROP TABLE IF EXISTS notice;
DROP TABLE IF EXISTS orders;
DROP TABLE IF EXISTS address;
DROP TABLE IF EXISTS goods;
DROP TABLE IF EXISTS message;
DROP TABLE IF EXISTS conversation;
DROP TABLE IF EXISTS notification;
DROP TABLE IF EXISTS report;
DROP TABLE IF EXISTS comment_like;
DROP TABLE IF EXISTS comment;
DROP TABLE IF EXISTS user_collect;
DROP TABLE IF EXISTS user_like;
DROP TABLE IF EXISTS work;
DROP TABLE IF EXISTS collection;
DROP TABLE IF EXISTS blog_profile;
DROP TABLE IF EXISTS user;

CREATE TABLE user (
    id          BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    account     VARCHAR(50)  NOT NULL,
    password    VARCHAR(100) NOT NULL,
    nickname    VARCHAR(50)  NOT NULL,
    user_code   VARCHAR(20)  NOT NULL,
    role        VARCHAR(20)  NOT NULL,
    avatar      VARCHAR(255) DEFAULT NULL,
    status      TINYINT      NOT NULL DEFAULT 1,
    create_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_account UNIQUE (account),
    CONSTRAINT uk_user_code UNIQUE (user_code)
);

CREATE TABLE blog_profile (
    id             BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    blogger_id     BIGINT NOT NULL,
    avatar         VARCHAR(255) DEFAULT NULL,
    background_img VARCHAR(255) DEFAULT NULL,
    signature      VARCHAR(255) DEFAULT NULL,
    create_time    DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time    DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE collection (
    id          BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    name        VARCHAR(100) NOT NULL,
    parent_id   BIGINT NOT NULL DEFAULT 0,
    sort        INT NOT NULL DEFAULT 0,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE work (
    id            BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    collection_id BIGINT DEFAULT NULL,
    title         VARCHAR(100) NOT NULL,
    content       CLOB,
    type          VARCHAR(20) NOT NULL,
    cover_url     VARCHAR(255) DEFAULT NULL,
    resource_url  VARCHAR(255) DEFAULT NULL,
    like_count    INT NOT NULL DEFAULT 0,
    collect_count INT NOT NULL DEFAULT 0,
    create_time   DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time   DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE user_like (
    id          BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    user_id     BIGINT NOT NULL,
    work_id     BIGINT NOT NULL,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_like_user_work UNIQUE (user_id, work_id)
);

CREATE TABLE user_collect (
    id          BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    user_id     BIGINT NOT NULL,
    work_id     BIGINT NOT NULL,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_collect_user_work UNIQUE (user_id, work_id)
);

CREATE TABLE comment (
    id          BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    work_id     BIGINT NOT NULL,
    user_id     BIGINT NOT NULL,
    content     VARCHAR(500) NOT NULL,
    rating      TINYINT NOT NULL DEFAULT 5,
    like_count  INT NOT NULL DEFAULT 0,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE comment_like (
    id          BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    comment_id  BIGINT NOT NULL,
    user_id     BIGINT NOT NULL,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_comment_user UNIQUE (comment_id, user_id)
);

CREATE TABLE report (
    id           BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    reporter_id  BIGINT NOT NULL,
    target_type  VARCHAR(20) NOT NULL,
    target_id    BIGINT NOT NULL,
    reason       VARCHAR(50) NOT NULL,
    detail       VARCHAR(500) DEFAULT NULL,
    status       VARCHAR(20) NOT NULL DEFAULT 'pending',
    handler_id   BIGINT DEFAULT NULL,
    handle_note  VARCHAR(255) DEFAULT NULL,
    handle_time  DATETIME DEFAULT NULL,
    create_time  DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE notification (
    id          BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    user_id     BIGINT NOT NULL,
    type        VARCHAR(20) NOT NULL DEFAULT 'system',
    title       VARCHAR(100) NOT NULL,
    content     VARCHAR(500) DEFAULT NULL,
    link        VARCHAR(255) DEFAULT NULL,
    is_read     TINYINT NOT NULL DEFAULT 0,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE conversation (
    id           BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    type         VARCHAR(20) NOT NULL,
    user_a_id    BIGINT NOT NULL,
    user_b_id    BIGINT NOT NULL DEFAULT 0,
    last_message VARCHAR(500) DEFAULT NULL,
    last_time    DATETIME DEFAULT NULL,
    create_time  DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time  DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_conv UNIQUE (type, user_a_id, user_b_id)
);

CREATE TABLE message (
    id              BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    conversation_id BIGINT NOT NULL,
    from_user_id    BIGINT NOT NULL,
    content         VARCHAR(500) NOT NULL,
    is_read         TINYINT NOT NULL DEFAULT 0,
    create_time     DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE goods (
    id          BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    name        VARCHAR(100) NOT NULL,
    cover       VARCHAR(255) DEFAULT NULL,
    description CLOB,
    price       DECIMAL(10,2) NOT NULL DEFAULT 0.00,
    stock       INT NOT NULL DEFAULT 0,
    status      TINYINT NOT NULL DEFAULT 1,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE address (
    id             BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    user_id        BIGINT NOT NULL,
    receiver       VARCHAR(50) NOT NULL,
    phone          VARCHAR(20) NOT NULL,
    detail_address VARCHAR(255) NOT NULL,
    is_default     TINYINT NOT NULL DEFAULT 0,
    create_time    DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time    DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE orders (
    id           BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    order_no     VARCHAR(32) NOT NULL,
    user_id      BIGINT NOT NULL,
    goods_id     BIGINT NOT NULL,
    quantity     INT NOT NULL DEFAULT 1,
    total_amount DECIMAL(10,2) NOT NULL DEFAULT 0.00,
    receiver     VARCHAR(50) NOT NULL,
    phone        VARCHAR(20) NOT NULL,
    address      VARCHAR(255) NOT NULL,
    status       VARCHAR(20) NOT NULL DEFAULT 'pending',
    create_time  DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time  DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_order_no UNIQUE (order_no)
);

CREATE TABLE notice (
    id          BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    title       VARCHAR(100) NOT NULL,
    content     CLOB,
    admin_id    BIGINT NOT NULL,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE reward (
    id          BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    user_id     BIGINT NOT NULL,
    blogger_id  BIGINT NOT NULL,
    amount      DECIMAL(10,2) NOT NULL,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE audit_log (
    id          BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    user_id     BIGINT DEFAULT NULL,
    account     VARCHAR(50) DEFAULT NULL,
    module      VARCHAR(50) NOT NULL,
    action      VARCHAR(100) NOT NULL,
    method      VARCHAR(200) DEFAULT NULL,
    params      VARCHAR(500) DEFAULT NULL,
    ip          VARCHAR(64) DEFAULT NULL,
    success     TINYINT NOT NULL DEFAULT 1,
    error_msg   VARCHAR(200) DEFAULT NULL,
    cost_ms     INT DEFAULT NULL,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE role (
    id          BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    code        VARCHAR(30) NOT NULL,
    name        VARCHAR(50) NOT NULL,
    description VARCHAR(200) DEFAULT NULL,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_role_code UNIQUE (code)
);

CREATE TABLE permission (
    id          BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    code        VARCHAR(60) NOT NULL,
    name        VARCHAR(60) NOT NULL,
    module      VARCHAR(30) NOT NULL,
    description VARCHAR(200) DEFAULT NULL,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_permission_code UNIQUE (code)
);

CREATE TABLE user_role (
    id          BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    user_id     BIGINT NOT NULL,
    role_id     BIGINT NOT NULL,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_user_role UNIQUE (user_id, role_id)
);

CREATE TABLE role_permission (
    id            BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    role_id       BIGINT NOT NULL,
    permission_id BIGINT NOT NULL,
    create_time   DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_role_permission UNIQUE (role_id, permission_id)
);

CREATE TABLE token_blacklist (
    id          BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    token_hash  VARCHAR(64) NOT NULL,
    user_id     BIGINT NOT NULL,
    expire_time DATETIME NOT NULL,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_token_hash UNIQUE (token_hash)
);
