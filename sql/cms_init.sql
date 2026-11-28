-- ============================================================
-- 《JAVA框架技术(一)》课程项目设计
-- 企业级 CMS 内容管理系统 · 数据库初始化脚本
-- 目标库：cms_db
-- 字符集：utf8mb4 / utf8mb4_general_ci
-- 数据库：MySQL 8.0+（在 MySQL 9.5 实测通过）
-- 说明：脚本可重复执行，每次先 DROP 再 CREATE cms_db
--
-- 十二表方案（十业务表 + 两张 RBAC 中间表）：
--   1 sys_user             用户
--   2 sys_role             角色
--   3 sys_permission       权限（菜单 / 按钮 / 接口统一建模）
--   4 sys_article          文章
--   5 sys_category         分类（多级，parent_id 自关联）
--   6 sys_log              日志（操作日志 + 登录日志，log_type 区分）
--   7 sys_user_role        用户-角色 中间表
--   8 sys_role_permission  角色-权限 中间表
--   9 sys_tag              标签
--  10 sys_article_tag      文章-标签 中间表
--  11 sys_comment          评论（审核状态，parent_id 支持回复）
--  12 sys_attachment       附件（落盘路径、原名、大小、类型、上传人）
--
-- 约定：
--   * 所有表均含 deleted（0 未删 / 1 已删）与 version（乐观锁版本号）
--   * 时间字段由 MyBatis-Plus 自动填充，种子数据显式写入
--   * 口令方案：SHA-256(salt + 明文)，64 位小写十六进制
--   * 系统配置、定时任务等模块的物理表
--     阶段二评审后追加（见 docs/需求分析.md 第 9 节）
-- ============================================================

DROP DATABASE IF EXISTS cms_db;
CREATE DATABASE cms_db DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
USE cms_db;

SET NAMES utf8mb4;

-- ------------------------------------------------------------
-- 1. 用户表
-- ------------------------------------------------------------
CREATE TABLE sys_user (
    id              BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    username        VARCHAR(30)     NOT NULL                COMMENT '登录账号',
    password        CHAR(64)        NOT NULL                COMMENT 'SHA-256(salt+明文) 的 64 位小写十六进制',
    salt            CHAR(16)        NOT NULL                COMMENT '口令盐值，16 位十六进制',
    nickname        VARCHAR(30)     NOT NULL                COMMENT '显示名',
    avatar          VARCHAR(300)    NULL                    COMMENT '头像地址',
    email           VARCHAR(100)    NULL                    COMMENT '邮箱',
    phone           VARCHAR(20)     NULL                    COMMENT '手机号',
    status          TINYINT         NOT NULL DEFAULT 1      COMMENT '状态 1启用 0禁用',
    last_login_time DATETIME        NULL                    COMMENT '最后登录时间',
    last_login_ip   VARCHAR(45)     NULL                    COMMENT '最后登录 IP（兼容 IPv6）',
    create_time     DATETIME        NOT NULL                COMMENT '创建时间',
    update_time     DATETIME        NOT NULL                COMMENT '更新时间',
    deleted         TINYINT         NOT NULL DEFAULT 0      COMMENT '逻辑删除 0未删 1已删',
    version         INT             NOT NULL DEFAULT 0      COMMENT '乐观锁版本号',
    PRIMARY KEY (id),
    UNIQUE KEY uk_user_username (username),
    KEY idx_user_status (status),
    KEY idx_user_create_time (create_time)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '用户表';

-- ------------------------------------------------------------
-- 2. 角色表
-- ------------------------------------------------------------
CREATE TABLE sys_role (
    id          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    role_code   VARCHAR(50)     NOT NULL                COMMENT '角色编码，如 SUPER_ADMIN',
    role_name   VARCHAR(50)     NOT NULL                COMMENT '角色名称',
    description VARCHAR(200)    NULL                    COMMENT '角色描述',
    sort        INT             NOT NULL DEFAULT 0      COMMENT '排序号，升序',
    status      TINYINT         NOT NULL DEFAULT 1      COMMENT '状态 1启用 0禁用',
    create_time DATETIME        NOT NULL                COMMENT '创建时间',
    update_time DATETIME        NOT NULL                COMMENT '更新时间',
    deleted     TINYINT         NOT NULL DEFAULT 0      COMMENT '逻辑删除 0未删 1已删',
    version     INT             NOT NULL DEFAULT 0      COMMENT '乐观锁版本号',
    PRIMARY KEY (id),
    UNIQUE KEY uk_role_code (role_code),
    KEY idx_role_status (status),
    KEY idx_role_sort (sort)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '角色表';

-- ------------------------------------------------------------
-- 3. 权限表（菜单 / 按钮 / 接口统一建模）
-- perm_type：1 菜单，2 按钮，3 接口
-- parent_id：0 表示顶级；菜单树用 parent_id 自关联
-- ------------------------------------------------------------
CREATE TABLE sys_permission (
    id          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    parent_id   BIGINT UNSIGNED NOT NULL DEFAULT 0      COMMENT '父权限 ID，0 为顶级',
    perm_code   VARCHAR(100)    NOT NULL                COMMENT '权限标识，如 article:audit',
    perm_name   VARCHAR(50)     NOT NULL                COMMENT '权限名称',
    perm_type   TINYINT         NOT NULL DEFAULT 1      COMMENT '类型 1菜单 2按钮 3接口',
    path        VARCHAR(200)    NULL                    COMMENT '路由地址或接口路径',
    component   VARCHAR(200)    NULL                    COMMENT '前端组件路径（菜单用）',
    http_method VARCHAR(10)     NULL                    COMMENT 'HTTP 方法（接口用）',
    icon        VARCHAR(50)     NULL                    COMMENT '菜单图标',
    sort        INT             NOT NULL DEFAULT 0      COMMENT '排序号，升序',
    visible     TINYINT         NOT NULL DEFAULT 1      COMMENT '菜单是否可见 1是 0否',
    status      TINYINT         NOT NULL DEFAULT 1      COMMENT '状态 1启用 0禁用',
    create_time DATETIME        NOT NULL                COMMENT '创建时间',
    update_time DATETIME        NOT NULL                COMMENT '更新时间',
    deleted     TINYINT         NOT NULL DEFAULT 0      COMMENT '逻辑删除 0未删 1已删',
    version     INT             NOT NULL DEFAULT 0      COMMENT '乐观锁版本号',
    PRIMARY KEY (id),
    UNIQUE KEY uk_perm_code (perm_code),
    KEY idx_perm_parent (parent_id),
    KEY idx_perm_type (perm_type),
    KEY idx_perm_sort (sort)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '权限表（含菜单）';

-- ------------------------------------------------------------
-- 4. 文章表
-- status：0 草稿，1 待审核，2 已发布，3 已下架，4 审核驳回
-- ------------------------------------------------------------
CREATE TABLE sys_article (
    id             BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    title          VARCHAR(200)    NOT NULL                COMMENT '标题',
    summary        VARCHAR(500)    NULL                    COMMENT '摘要',
    content        LONGTEXT        NOT NULL                COMMENT '正文（富文本 HTML）',
    cover          VARCHAR(300)    NULL                    COMMENT '封面图地址',
    category_id    BIGINT UNSIGNED NOT NULL                COMMENT '分类 ID',
    author_id      BIGINT UNSIGNED NOT NULL                COMMENT '作者（用户）ID',
    status         TINYINT         NOT NULL DEFAULT 0      COMMENT '状态 0草稿 1待审核 2已发布 3已下架 4驳回',
    audit_user_id  BIGINT UNSIGNED NULL                    COMMENT '审核人 ID',
    audit_time     DATETIME        NULL                    COMMENT '审核时间',
    audit_remark   VARCHAR(500)    NULL                    COMMENT '审核意见 / 驳回原因',
    view_count     INT             NOT NULL DEFAULT 0      COMMENT '浏览量',
    comment_count  INT             NOT NULL DEFAULT 0      COMMENT '评论数（冗余计数）',
    is_top         TINYINT         NOT NULL DEFAULT 0      COMMENT '是否置顶 1是 0否',
    publish_time   DATETIME        NULL                    COMMENT '发布时间',
    create_time    DATETIME        NOT NULL                COMMENT '创建时间',
    update_time    DATETIME        NOT NULL                COMMENT '更新时间',
    deleted        TINYINT         NOT NULL DEFAULT 0      COMMENT '逻辑删除 0未删 1已删（回收站）',
    version        INT             NOT NULL DEFAULT 0      COMMENT '乐观锁版本号',
    PRIMARY KEY (id),
    KEY idx_article_category (category_id),
    KEY idx_article_author (author_id),
    KEY idx_article_status_publish (status, publish_time),
    KEY idx_article_create_time (create_time),
    KEY idx_article_deleted (deleted)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '文章表';

-- ------------------------------------------------------------
-- 5. 分类表（多级，parent_id 为 NULL 表示一级分类）
-- ------------------------------------------------------------
CREATE TABLE sys_category (
    id          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    parent_id   BIGINT UNSIGNED NULL                    COMMENT '父分类 ID，NULL 为一级分类',
    name        VARCHAR(50)     NOT NULL                COMMENT '分类名称',
    description VARCHAR(200)    NULL                    COMMENT '分类描述',
    sort        INT             NOT NULL DEFAULT 0      COMMENT '排序号，升序',
    status      TINYINT         NOT NULL DEFAULT 1      COMMENT '状态 1启用 0停用',
    create_time DATETIME        NOT NULL                COMMENT '创建时间',
    update_time DATETIME        NOT NULL                COMMENT '更新时间',
    deleted     TINYINT         NOT NULL DEFAULT 0      COMMENT '逻辑删除 0未删 1已删',
    version     INT             NOT NULL DEFAULT 0      COMMENT '乐观锁版本号',
    PRIMARY KEY (id),
    UNIQUE KEY uk_category_parent_name (parent_id, name),
    KEY idx_category_parent (parent_id),
    KEY idx_category_sort (sort),
    KEY idx_category_status (status),
    CONSTRAINT fk_category_parent FOREIGN KEY (parent_id) REFERENCES sys_category (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '分类表（多级）';

-- 文章表外键：待分类表创建完成后再补，避免建表顺序依赖
ALTER TABLE sys_article
    ADD CONSTRAINT fk_article_category FOREIGN KEY (category_id) REFERENCES sys_category (id),
    ADD CONSTRAINT fk_article_author FOREIGN KEY (author_id) REFERENCES sys_user (id),
    ADD CONSTRAINT fk_article_auditor FOREIGN KEY (audit_user_id) REFERENCES sys_user (id);

-- ------------------------------------------------------------
-- 6. 日志表（操作日志 + 登录日志，log_type 区分）
-- 日志为追加型数据，不建外键，避免用户异常时写日志失败
-- ------------------------------------------------------------
CREATE TABLE sys_log (
    id          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    log_type    TINYINT         NOT NULL DEFAULT 1      COMMENT '类型 1操作日志 2登录日志',
    user_id     BIGINT UNSIGNED NULL                    COMMENT '操作人 / 登录人 ID',
    username    VARCHAR(30)     NULL                    COMMENT '操作人 / 登录账号（冗余）',
    module      VARCHAR(50)     NULL                    COMMENT '业务模块',
    operation   VARCHAR(100)    NULL                    COMMENT '操作描述',
    http_method VARCHAR(10)     NULL                    COMMENT 'HTTP 方法',
    uri         VARCHAR(300)    NULL                    COMMENT '请求地址',
    params      TEXT            NULL                    COMMENT '请求参数（已脱敏）',
    ip          VARCHAR(45)     NULL                    COMMENT '客户端 IP',
    user_agent  VARCHAR(500)    NULL                    COMMENT 'User-Agent',
    duration_ms INT             NULL                    COMMENT '耗时（毫秒）',
    result_code INT             NULL                    COMMENT '业务结果码',
    result_msg  VARCHAR(500)    NULL                    COMMENT '结果说明 / 失败原因',
    create_time DATETIME        NOT NULL                COMMENT '发生时间',
    deleted     TINYINT         NOT NULL DEFAULT 0      COMMENT '逻辑删除 0未删 1已删',
    version     INT             NOT NULL DEFAULT 0      COMMENT '乐观锁版本号（日志不使用）',
    PRIMARY KEY (id),
    KEY idx_log_type (log_type),
    KEY idx_log_user (user_id),
    KEY idx_log_create_time (create_time),
    KEY idx_log_module (module)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '日志表（操作 + 登录）';

-- ------------------------------------------------------------
-- 7. 用户-角色 中间表
-- ------------------------------------------------------------
CREATE TABLE sys_user_role (
    user_id     BIGINT UNSIGNED NOT NULL COMMENT '用户 ID',
    role_id     BIGINT UNSIGNED NOT NULL COMMENT '角色 ID',
    create_time DATETIME        NOT NULL COMMENT '绑定时间',
    PRIMARY KEY (user_id, role_id),
    KEY idx_ur_role (role_id),
    CONSTRAINT fk_ur_user FOREIGN KEY (user_id) REFERENCES sys_user (id) ON DELETE CASCADE,
    CONSTRAINT fk_ur_role FOREIGN KEY (role_id) REFERENCES sys_role (id) ON DELETE CASCADE
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '用户-角色关联表';

-- ------------------------------------------------------------
-- 8. 角色-权限 中间表
-- ------------------------------------------------------------
CREATE TABLE sys_role_permission (
    role_id       BIGINT UNSIGNED NOT NULL COMMENT '角色 ID',
    permission_id BIGINT UNSIGNED NOT NULL COMMENT '权限 ID',
    create_time   DATETIME        NOT NULL COMMENT '绑定时间',
    PRIMARY KEY (role_id, permission_id),
    KEY idx_rp_permission (permission_id),
    CONSTRAINT fk_rp_role FOREIGN KEY (role_id) REFERENCES sys_role (id) ON DELETE CASCADE,
    CONSTRAINT fk_rp_permission FOREIGN KEY (permission_id) REFERENCES sys_permission (id) ON DELETE CASCADE
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '角色-权限关联表';

-- ------------------------------------------------------------
-- 9. 标签表
-- 标签与文章为多对多，通过 sys_article_tag 关联；
-- 删除标签前先要求解除关联，避免文章出现游离标签。
-- ------------------------------------------------------------
CREATE TABLE sys_tag (
    id          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    name        VARCHAR(50)     NOT NULL                COMMENT '标签名称',
    color       VARCHAR(20)     NULL                    COMMENT '标签颜色，如 #2d6cdf',
    description VARCHAR(200)    NULL                    COMMENT '标签说明',
    sort        INT             NOT NULL DEFAULT 0      COMMENT '排序号，升序',
    status      TINYINT         NOT NULL DEFAULT 1      COMMENT '状态 1启用 0停用',
    create_time DATETIME        NOT NULL                COMMENT '创建时间',
    update_time DATETIME        NOT NULL                COMMENT '更新时间',
    deleted     TINYINT         NOT NULL DEFAULT 0      COMMENT '逻辑删除 0未删 1已删',
    version     INT             NOT NULL DEFAULT 0      COMMENT '乐观锁版本号',
    PRIMARY KEY (id),
    UNIQUE KEY uk_tag_name (name),
    KEY idx_tag_status (status),
    KEY idx_tag_sort (sort)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '标签表';

-- ------------------------------------------------------------
-- 10. 文章-标签 中间表
-- 联合主键天然保证“同一文章同一标签”不重复绑定。
-- ------------------------------------------------------------
CREATE TABLE sys_article_tag (
    article_id  BIGINT UNSIGNED NOT NULL COMMENT '文章 ID',
    tag_id      BIGINT UNSIGNED NOT NULL COMMENT '标签 ID',
    create_time DATETIME        NOT NULL COMMENT '打标时间',
    PRIMARY KEY (article_id, tag_id),
    KEY idx_at_tag (tag_id),
    CONSTRAINT fk_at_article FOREIGN KEY (article_id) REFERENCES sys_article (id) ON DELETE CASCADE,
    CONSTRAINT fk_at_tag FOREIGN KEY (tag_id) REFERENCES sys_tag (id) ON DELETE CASCADE
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '文章-标签关联表';

-- ------------------------------------------------------------
-- 11. 评论表
-- status：0 待审核，1 审核通过，2 审核拒绝
-- parent_id：NULL 为顶层评论，否则为被回复的评论 ID（同一文章内）
-- ------------------------------------------------------------
CREATE TABLE sys_comment (
    id            BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    article_id    BIGINT UNSIGNED NOT NULL                COMMENT '文章 ID',
    parent_id     BIGINT UNSIGNED NULL                    COMMENT '父评论 ID，NULL 为顶层评论',
    user_id       BIGINT UNSIGNED NOT NULL                COMMENT '评论人 ID',
    content       VARCHAR(1000)   NOT NULL                COMMENT '评论内容',
    status        TINYINT         NOT NULL DEFAULT 0      COMMENT '状态 0待审核 1通过 2拒绝',
    audit_user_id BIGINT UNSIGNED NULL                    COMMENT '审核人 ID',
    audit_time    DATETIME        NULL                    COMMENT '审核时间',
    audit_remark  VARCHAR(500)    NULL                    COMMENT '审核意见 / 拒绝原因',
    ip            VARCHAR(45)     NULL                    COMMENT '评论来源 IP',
    create_time   DATETIME        NOT NULL                COMMENT '创建时间',
    update_time   DATETIME        NOT NULL                COMMENT '更新时间',
    deleted       TINYINT         NOT NULL DEFAULT 0      COMMENT '逻辑删除 0未删 1已删',
    version       INT             NOT NULL DEFAULT 0      COMMENT '乐观锁版本号',
    PRIMARY KEY (id),
    KEY idx_comment_article (article_id),
    KEY idx_comment_parent (parent_id),
    KEY idx_comment_status (status),
    KEY idx_comment_user (user_id),
    CONSTRAINT fk_comment_article FOREIGN KEY (article_id) REFERENCES sys_article (id),
    CONSTRAINT fk_comment_user FOREIGN KEY (user_id) REFERENCES sys_user (id),
    CONSTRAINT fk_comment_parent FOREIGN KEY (parent_id) REFERENCES sys_comment (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '评论表';

-- ------------------------------------------------------------
-- 12. 附件表
-- 磁盘文件以 UUID 命名，original_name 保留用户上传时的原始文件名，
-- 下载时按 original_name 还原，避免中文名与路径穿越问题。
-- ------------------------------------------------------------
CREATE TABLE sys_attachment (
    id            BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    article_id    BIGINT UNSIGNED NOT NULL                COMMENT '所属文章 ID',
    original_name VARCHAR(255)    NOT NULL                COMMENT '原始文件名',
    stored_name   VARCHAR(100)    NOT NULL                COMMENT '落盘文件名（UUID + 扩展名）',
    file_path     VARCHAR(500)    NOT NULL                COMMENT '落盘相对路径，如 2026/11/28/uuid.png',
    file_size     BIGINT          NOT NULL DEFAULT 0      COMMENT '文件大小（字节）',
    content_type  VARCHAR(100)    NULL                    COMMENT 'MIME 类型',
    uploader_id   BIGINT UNSIGNED NOT NULL                COMMENT '上传人 ID',
    download_count INT            NOT NULL DEFAULT 0      COMMENT '下载次数',
    create_time   DATETIME        NOT NULL                COMMENT '上传时间',
    update_time   DATETIME        NOT NULL                COMMENT '更新时间',
    deleted       TINYINT         NOT NULL DEFAULT 0      COMMENT '逻辑删除 0未删 1已删',
    version       INT             NOT NULL DEFAULT 0      COMMENT '乐观锁版本号',
    PRIMARY KEY (id),
    KEY idx_attachment_article (article_id),
    KEY idx_attachment_uploader (uploader_id),
    KEY idx_attachment_create_time (create_time),
    CONSTRAINT fk_attachment_article FOREIGN KEY (article_id) REFERENCES sys_article (id),
    CONSTRAINT fk_attachment_uploader FOREIGN KEY (uploader_id) REFERENCES sys_user (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '附件表';

-- ============================================================
-- 种子数据
-- 说明：以下口令明文仅用于本地演示，脚本内以 SHA-256(salt+明文) 落库
--   admin   / Admin@2026
--   editor  / Editor@2026
--   auditor / Auditor@2026
--   viewer  / Viewer@2026
-- ============================================================

-- 角色
INSERT INTO sys_role (id, role_code, role_name, description, sort, status, create_time, update_time) VALUES
(1, 'SUPER_ADMIN',    '超级管理员', '拥有全部权限，可管理用户、角色与系统配置', 1, 1, '2026-11-20 09:00:00', '2026-11-20 09:00:00'),
(2, 'CONTENT_EDITOR', '内容编辑',   '负责文章撰写、分类维护与附件管理',           2, 1, '2026-11-20 09:05:00', '2026-11-20 09:05:00'),
(3, 'CONTENT_AUDITOR','内容审核员', '负责文章审核、评论审核与日志查看',           3, 1, '2026-11-20 09:10:00', '2026-11-20 09:10:00'),
(4, 'VIEWER',         '只读访客',   '仅可查看仪表盘与已发布文章列表',             4, 1, '2026-11-20 09:15:00', '2026-11-20 09:15:00');

-- 用户
INSERT INTO sys_user (id, username, password, salt, nickname, avatar, email, phone, status, last_login_time, last_login_ip, create_time, update_time) VALUES
(1, 'admin',   SHA2(CONCAT('a1b2c3d4e5f60718', 'Admin@2026'),   256), 'a1b2c3d4e5f60718', '系统管理员', NULL, 'admin@cms.local',   '13800000001', 1, '2026-11-27 08:30:00', '127.0.0.1', '2026-11-20 09:20:00', '2026-11-27 08:30:00'),
(2, 'editor',  SHA2(CONCAT('b2c3d4e5f6071829', 'Editor@2026'),  256), 'b2c3d4e5f6071829', '内容编辑',   NULL, 'editor@cms.local',  '13800000002', 1, '2026-11-26 14:05:00', '127.0.0.1', '2026-11-20 09:25:00', '2026-11-26 14:05:00'),
(3, 'auditor', SHA2(CONCAT('c3d4e5f60718293a', 'Auditor@2026'), 256), 'c3d4e5f60718293a', '审核员',     NULL, 'auditor@cms.local', '13800000003', 1, '2026-11-26 16:40:00', '127.0.0.1', '2026-11-20 09:30:00', '2026-11-26 16:40:00'),
(4, 'viewer',  SHA2(CONCAT('d4e5f60718293a4b', 'Viewer@2026'),  256), 'd4e5f60718293a4b', '访客',       NULL, 'viewer@cms.local',  '13800000004', 1, NULL,                  NULL,        '2026-11-20 09:35:00', '2026-11-20 09:35:00');

-- 用户-角色
INSERT INTO sys_user_role (user_id, role_id, create_time) VALUES
(1, 1, '2026-11-20 09:40:00'),
(2, 2, '2026-11-20 09:40:00'),
(3, 3, '2026-11-20 09:40:00'),
(4, 4, '2026-11-20 09:40:00');

-- 权限：菜单（perm_type = 1）
INSERT INTO sys_permission (id, parent_id, perm_code, perm_name, perm_type, path, component, http_method, icon, sort, visible, status, create_time, update_time) VALUES
(1,  0,  'dashboard',          '仪表盘',     1, '/dashboard',           'dashboard/index',          NULL, 'dashboard',     1, 1, 1, '2026-11-20 10:00:00', '2026-11-20 10:00:00'),
(10, 0,  'content',            '内容管理',   1, '/content',             NULL,                       NULL, 'documentation', 2, 1, 1, '2026-11-20 10:00:00', '2026-11-20 10:00:00'),
(11, 10, 'content:article',    '文章管理',   1, '/content/article',     'content/article/index',    NULL, 'edit',          1, 1, 1, '2026-11-20 10:00:00', '2026-11-20 10:00:00'),
(12, 10, 'content:category',   '分类管理',   1, '/content/category',    'content/category/index',   NULL, 'tree',          2, 1, 1, '2026-11-20 10:00:00', '2026-11-20 10:00:00'),
(13, 10, 'content:tag',        '标签管理',   1, '/content/tag',         'content/tag/index',        NULL, 'tag',           3, 1, 1, '2026-11-20 10:00:00', '2026-11-20 10:00:00'),
(14, 10, 'content:comment',    '评论管理',   1, '/content/comment',     'content/comment/index',    NULL, 'message',       4, 1, 1, '2026-11-20 10:00:00', '2026-11-20 10:00:00'),
(15, 10, 'content:attachment', '附件管理',   1, '/content/attachment',  'content/attachment/index', NULL, 'upload',        5, 1, 1, '2026-11-20 10:00:00', '2026-11-20 10:00:00'),
(20, 0,  'system',             '系统管理',   1, '/system',              NULL,                       NULL, 'setting',       3, 1, 1, '2026-11-20 10:00:00', '2026-11-20 10:00:00'),
(21, 20, 'system:user',        '用户管理',   1, '/system/user',         'system/user/index',        NULL, 'user',          1, 1, 1, '2026-11-20 10:00:00', '2026-11-20 10:00:00'),
(22, 20, 'system:role',        '角色管理',   1, '/system/role',         'system/role/index',        NULL, 'peoples',       2, 1, 1, '2026-11-20 10:00:00', '2026-11-20 10:00:00'),
(23, 20, 'system:permission',  '权限菜单',   1, '/system/permission',   'system/permission/index',  NULL, 'lock',          3, 1, 1, '2026-11-20 10:00:00', '2026-11-20 10:00:00'),
(24, 20, 'system:config',      '系统配置',   1, '/system/config',       'system/config/index',      NULL, 'tool',          4, 1, 1, '2026-11-20 10:00:00', '2026-11-20 10:00:00'),
(25, 20, 'system:job',         '定时任务',   1, '/system/job',          'system/job/index',         NULL, 'time',          5, 1, 1, '2026-11-20 10:00:00', '2026-11-20 10:00:00'),
(30, 0,  'log',                '日志中心',   1, '/log',                 NULL,                       NULL, 'log',           4, 1, 1, '2026-11-20 10:00:00', '2026-11-20 10:00:00'),
(31, 30, 'log:operation',      '操作日志',   1, '/log/operation',       'log/operation/index',      NULL, 'form',          1, 1, 1, '2026-11-20 10:00:00', '2026-11-20 10:00:00'),
(32, 30, 'log:login',          '登录日志',   1, '/log/login',           'log/login/index',          NULL, 'logininfor',    2, 1, 1, '2026-11-20 10:00:00', '2026-11-20 10:00:00'),
(40, 0,  'stats',              '数据统计',   1, '/stats',               'stats/index',              NULL, 'chart',         5, 1, 1, '2026-11-20 10:00:00', '2026-11-20 10:00:00');

-- 权限：按钮与接口（perm_type = 2 按钮 / 3 接口）
INSERT INTO sys_permission (id, parent_id, perm_code, perm_name, perm_type, path, component, http_method, icon, sort, visible, status, create_time, update_time) VALUES
-- 仪表盘
(2,   1,  'dashboard:view',       '查看仪表盘',     3, '/api/dashboard',            NULL, 'GET',    NULL, 1,  1, 1, '2026-11-20 10:05:00', '2026-11-20 10:05:00'),
-- 文章
(100, 11, 'article:query',        '查询文章',       3, '/api/articles',             NULL, 'GET',    NULL, 1,  1, 1, '2026-11-20 10:05:00', '2026-11-20 10:05:00'),
(101, 11, 'article:add',          '新增文章',       2, NULL,                        NULL, NULL,     NULL, 2,  1, 1, '2026-11-20 10:05:00', '2026-11-20 10:05:00'),
(102, 11, 'article:edit',         '编辑文章',       2, NULL,                        NULL, NULL,     NULL, 3,  1, 1, '2026-11-20 10:05:00', '2026-11-20 10:05:00'),
(103, 11, 'article:delete',       '删除文章',       2, NULL,                        NULL, NULL,     NULL, 4,  1, 1, '2026-11-20 10:05:00', '2026-11-20 10:05:00'),
(104, 11, 'article:publish',      '发布文章',       2, NULL,                        NULL, NULL,     NULL, 5,  1, 1, '2026-11-20 10:05:00', '2026-11-20 10:05:00'),
(105, 11, 'article:offline',      '下架文章',       2, NULL,                        NULL, NULL,     NULL, 6,  1, 1, '2026-11-20 10:05:00', '2026-11-20 10:05:00'),
(106, 11, 'article:audit',        '审核文章',       2, NULL,                        NULL, NULL,     NULL, 7,  1, 1, '2026-11-20 10:05:00', '2026-11-20 10:05:00'),
(107, 11, 'article:restore',      '回收站还原',     2, NULL,                        NULL, NULL,     NULL, 8,  1, 1, '2026-11-20 10:05:00', '2026-11-20 10:05:00'),
(108, 11, 'article:version',      '查看历史版本',   2, NULL,                        NULL, NULL,     NULL, 9,  1, 1, '2026-11-20 10:05:00', '2026-11-20 10:05:00'),
(109, 11, 'article:export',       '导出文章',       2, NULL,                        NULL, NULL,     NULL, 10, 1, 1, '2026-11-20 10:05:00', '2026-11-20 10:05:00'),
(110, 11, 'article:import',       '导入文章',       2, NULL,                        NULL, NULL,     NULL, 11, 1, 1, '2026-11-20 10:05:00', '2026-11-20 10:05:00'),
-- 分类
(120, 12, 'category:query',       '查询分类',       3, '/api/categories',           NULL, 'GET',    NULL, 1,  1, 1, '2026-11-20 10:05:00', '2026-11-20 10:05:00'),
(121, 12, 'category:add',         '新增分类',       2, NULL,                        NULL, NULL,     NULL, 2,  1, 1, '2026-11-20 10:05:00', '2026-11-20 10:05:00'),
(122, 12, 'category:edit',        '编辑分类',       2, NULL,                        NULL, NULL,     NULL, 3,  1, 1, '2026-11-20 10:05:00', '2026-11-20 10:05:00'),
(123, 12, 'category:delete',      '删除分类',       2, NULL,                        NULL, NULL,     NULL, 4,  1, 1, '2026-11-20 10:05:00', '2026-11-20 10:05:00'),
(124, 12, 'category:sort',        '分类排序',       2, NULL,                        NULL, NULL,     NULL, 5,  1, 1, '2026-11-20 10:05:00', '2026-11-20 10:05:00'),
-- 标签
(130, 13, 'tag:query',            '查询标签',       3, '/api/tags',                 NULL, 'GET',    NULL, 1,  1, 1, '2026-11-20 10:05:00', '2026-11-20 10:05:00'),
(131, 13, 'tag:add',              '新增标签',       2, NULL,                        NULL, NULL,     NULL, 2,  1, 1, '2026-11-20 10:05:00', '2026-11-20 10:05:00'),
(132, 13, 'tag:edit',             '编辑标签',       2, NULL,                        NULL, NULL,     NULL, 3,  1, 1, '2026-11-20 10:05:00', '2026-11-20 10:05:00'),
(133, 13, 'tag:delete',           '删除标签',       2, NULL,                        NULL, NULL,     NULL, 4,  1, 1, '2026-11-20 10:05:00', '2026-11-20 10:05:00'),
(134, 13, 'tag:merge',            '合并标签',       2, NULL,                        NULL, NULL,     NULL, 5,  1, 1, '2026-11-20 10:05:00', '2026-11-20 10:05:00'),
-- 评论
(140, 14, 'comment:query',        '查询评论',       3, '/api/comments',             NULL, 'GET',    NULL, 1,  1, 1, '2026-11-20 10:05:00', '2026-11-20 10:05:00'),
(141, 14, 'comment:audit',        '审核评论',       2, NULL,                        NULL, NULL,     NULL, 2,  1, 1, '2026-11-20 10:05:00', '2026-11-20 10:05:00'),
(142, 14, 'comment:delete',       '删除评论',       2, NULL,                        NULL, NULL,     NULL, 3,  1, 1, '2026-11-20 10:05:00', '2026-11-20 10:05:00'),
(143, 14, 'comment:add',          '发表评论',       2, NULL,                        NULL, NULL,     NULL, 4,  1, 1, '2026-11-20 10:05:00', '2026-11-20 10:05:00'),
-- 附件
(150, 15, 'attachment:query',     '查询附件',       3, '/api/attachments',          NULL, 'GET',    NULL, 1,  1, 1, '2026-11-20 10:05:00', '2026-11-20 10:05:00'),
(151, 15, 'attachment:upload',    '上传附件',       2, NULL,                        NULL, NULL,     NULL, 2,  1, 1, '2026-11-20 10:05:00', '2026-11-20 10:05:00'),
(152, 15, 'attachment:delete',    '删除附件',       2, NULL,                        NULL, NULL,     NULL, 3,  1, 1, '2026-11-20 10:05:00', '2026-11-20 10:05:00'),
(153, 15, 'attachment:download',  '下载附件',       2, NULL,                        NULL, NULL,     NULL, 4,  1, 1, '2026-11-20 10:05:00', '2026-11-20 10:05:00'),
-- 用户
(200, 21, 'user:query',           '查询用户',       3, '/api/users',                NULL, 'GET',    NULL, 1,  1, 1, '2026-11-20 10:05:00', '2026-11-20 10:05:00'),
(201, 21, 'user:add',             '新增用户',       2, NULL,                        NULL, NULL,     NULL, 2,  1, 1, '2026-11-20 10:05:00', '2026-11-20 10:05:00'),
(202, 21, 'user:edit',            '编辑用户',       2, NULL,                        NULL, NULL,     NULL, 3,  1, 1, '2026-11-20 10:05:00', '2026-11-20 10:05:00'),
(203, 21, 'user:delete',          '删除用户',       2, NULL,                        NULL, NULL,     NULL, 4,  1, 1, '2026-11-20 10:05:00', '2026-11-20 10:05:00'),
(204, 21, 'user:resetPwd',        '重置密码',       2, NULL,                        NULL, NULL,     NULL, 5,  1, 1, '2026-11-20 10:05:00', '2026-11-20 10:05:00'),
(205, 21, 'user:assignRole',      '分配角色',       2, NULL,                        NULL, NULL,     NULL, 6,  1, 1, '2026-11-20 10:05:00', '2026-11-20 10:05:00'),
-- 角色
(210, 22, 'role:query',           '查询角色',       3, '/api/roles',                NULL, 'GET',    NULL, 1,  1, 1, '2026-11-20 10:05:00', '2026-11-20 10:05:00'),
(211, 22, 'role:add',             '新增角色',       2, NULL,                        NULL, NULL,     NULL, 2,  1, 1, '2026-11-20 10:05:00', '2026-11-20 10:05:00'),
(212, 22, 'role:edit',            '编辑角色',       2, NULL,                        NULL, NULL,     NULL, 3,  1, 1, '2026-11-20 10:05:00', '2026-11-20 10:05:00'),
(213, 22, 'role:delete',          '删除角色',       2, NULL,                        NULL, NULL,     NULL, 4,  1, 1, '2026-11-20 10:05:00', '2026-11-20 10:05:00'),
(214, 22, 'role:assignPerm',      '分配权限',       2, NULL,                        NULL, NULL,     NULL, 5,  1, 1, '2026-11-20 10:05:00', '2026-11-20 10:05:00'),
-- 权限
(220, 23, 'permission:query',     '查询权限',       3, '/api/permissions',          NULL, 'GET',    NULL, 1,  1, 1, '2026-11-20 10:05:00', '2026-11-20 10:05:00'),
(221, 23, 'permission:add',       '新增权限',       2, NULL,                        NULL, NULL,     NULL, 2,  1, 1, '2026-11-20 10:05:00', '2026-11-20 10:05:00'),
(222, 23, 'permission:edit',      '编辑权限',       2, NULL,                        NULL, NULL,     NULL, 3,  1, 1, '2026-11-20 10:05:00', '2026-11-20 10:05:00'),
(223, 23, 'permission:delete',    '删除权限',       2, NULL,                        NULL, NULL,     NULL, 4,  1, 1, '2026-11-20 10:05:00', '2026-11-20 10:05:00'),
-- 系统配置
(230, 24, 'config:query',         '查询配置',       3, '/api/configs',              NULL, 'GET',    NULL, 1,  1, 1, '2026-11-20 10:05:00', '2026-11-20 10:05:00'),
(231, 24, 'config:edit',          '修改配置',       2, NULL,                        NULL, NULL,     NULL, 2,  1, 1, '2026-11-20 10:05:00', '2026-11-20 10:05:00'),
-- 定时任务
(240, 25, 'job:query',            '查询任务',       3, '/api/jobs',                 NULL, 'GET',    NULL, 1,  1, 1, '2026-11-20 10:05:00', '2026-11-20 10:05:00'),
(241, 25, 'job:add',              '新增任务',       2, NULL,                        NULL, NULL,     NULL, 2,  1, 1, '2026-11-20 10:05:00', '2026-11-20 10:05:00'),
(242, 25, 'job:edit',             '编辑任务',       2, NULL,                        NULL, NULL,     NULL, 3,  1, 1, '2026-11-20 10:05:00', '2026-11-20 10:05:00'),
(243, 25, 'job:delete',           '删除任务',       2, NULL,                        NULL, NULL,     NULL, 4,  1, 1, '2026-11-20 10:05:00', '2026-11-20 10:05:00'),
(244, 25, 'job:run',              '手动执行任务',   2, NULL,                        NULL, NULL,     NULL, 5,  1, 1, '2026-11-20 10:05:00', '2026-11-20 10:05:00'),
-- 日志
(250, 31, 'log:operation:query',  '查询操作日志',   3, '/api/logs/operation',       NULL, 'GET',    NULL, 1,  1, 1, '2026-11-20 10:05:00', '2026-11-20 10:05:00'),
(251, 31, 'log:operation:export', '导出操作日志',   2, NULL,                        NULL, NULL,     NULL, 2,  1, 1, '2026-11-20 10:05:00', '2026-11-20 10:05:00'),
(260, 32, 'log:login:query',      '查询登录日志',   3, '/api/logs/login',           NULL, 'GET',    NULL, 1,  1, 1, '2026-11-20 10:05:00', '2026-11-20 10:05:00'),
(261, 32, 'log:login:export',     '导出登录日志',   2, NULL,                        NULL, NULL,     NULL, 2,  1, 1, '2026-11-20 10:05:00', '2026-11-20 10:05:00'),
-- 统计
(270, 40, 'stats:view',           '查看统计图表',   3, '/api/stats/overview',       NULL, 'GET',    NULL, 1,  1, 1, '2026-11-20 10:05:00', '2026-11-20 10:05:00'),
(271, 40, 'stats:export',         '导出统计报表',   2, NULL,                        NULL, NULL,     NULL, 2,  1, 1, '2026-11-20 10:05:00', '2026-11-20 10:05:00'),
-- 缓存
(280, 20, 'cache:clear',          '清理缓存',       2, NULL,                        NULL, NULL,     NULL, 6,  1, 1, '2026-11-20 10:05:00', '2026-11-20 10:05:00');

-- 角色-权限：超级管理员拥有全部
INSERT INTO sys_role_permission (role_id, permission_id, create_time)
SELECT 1, id, '2026-11-20 10:10:00' FROM sys_permission;

-- 角色-权限：内容编辑
INSERT INTO sys_role_permission (role_id, permission_id, create_time) VALUES
(2, 1,  '2026-11-20 10:10:00'), (2, 2,  '2026-11-20 10:10:00'),
(2, 10, '2026-11-20 10:10:00'), (2, 11, '2026-11-20 10:10:00'),
(2, 12, '2026-11-20 10:10:00'), (2, 13, '2026-11-20 10:10:00'),
(2, 14, '2026-11-20 10:10:00'), (2, 15, '2026-11-20 10:10:00'),
(2, 100,'2026-11-20 10:10:00'), (2, 101,'2026-11-20 10:10:00'),
(2, 102,'2026-11-20 10:10:00'), (2, 103,'2026-11-20 10:10:00'),
(2, 104,'2026-11-20 10:10:00'), (2, 105,'2026-11-20 10:10:00'),
(2, 107,'2026-11-20 10:10:00'), (2, 108,'2026-11-20 10:10:00'),
(2, 109,'2026-11-20 10:10:00'), (2, 110,'2026-11-20 10:10:00'),
(2, 120,'2026-11-20 10:10:00'), (2, 121,'2026-11-20 10:10:00'),
(2, 122,'2026-11-20 10:10:00'), (2, 123,'2026-11-20 10:10:00'),
(2, 124,'2026-11-20 10:10:00'),
(2, 130,'2026-11-20 10:10:00'), (2, 131,'2026-11-20 10:10:00'),
(2, 132,'2026-11-20 10:10:00'), (2, 133,'2026-11-20 10:10:00'),
(2, 134,'2026-11-20 10:10:00'), (2, 143,'2026-11-20 10:10:00'),
(2, 140,'2026-11-20 10:10:00'), (2, 142,'2026-11-20 10:10:00'),
(2, 150,'2026-11-20 10:10:00'), (2, 151,'2026-11-20 10:10:00'),
(2, 152,'2026-11-20 10:10:00'), (2, 153,'2026-11-20 10:10:00');

-- 角色-权限：内容审核员
INSERT INTO sys_role_permission (role_id, permission_id, create_time) VALUES
(3, 1,  '2026-11-20 10:10:00'), (3, 2,  '2026-11-20 10:10:00'),
(3, 10, '2026-11-20 10:10:00'), (3, 11, '2026-11-20 10:10:00'),
(3, 14, '2026-11-20 10:10:00'),
(3, 30, '2026-11-20 10:10:00'), (3, 31, '2026-11-20 10:10:00'),
(3, 32, '2026-11-20 10:10:00'),
(3, 40, '2026-11-20 10:10:00'),
(3, 100,'2026-11-20 10:10:00'), (3, 106,'2026-11-20 10:10:00'),
(3, 107,'2026-11-20 10:10:00'), (3, 130,'2026-11-20 10:10:00'),
(3, 140,'2026-11-20 10:10:00'), (3, 141,'2026-11-20 10:10:00'),
(3, 142,'2026-11-20 10:10:00'), (3, 143,'2026-11-20 10:10:00'),
(3, 250,'2026-11-20 10:10:00'), (3, 251,'2026-11-20 10:10:00'),
(3, 260,'2026-11-20 10:10:00'), (3, 261,'2026-11-20 10:10:00'),
(3, 270,'2026-11-20 10:10:00'), (3, 271,'2026-11-20 10:10:00');

-- 角色-权限：只读访客
INSERT INTO sys_role_permission (role_id, permission_id, create_time) VALUES
(4, 1,  '2026-11-20 10:10:00'), (4, 2,  '2026-11-20 10:10:00'),
(4, 10, '2026-11-20 10:10:00'), (4, 11, '2026-11-20 10:10:00'),
(4, 100,'2026-11-20 10:10:00');

-- 分类（三级示例 + 两个一级分类）
INSERT INTO sys_category (id, parent_id, name, description, sort, status, create_time, update_time) VALUES
(1, NULL, '技术',     '技术类文章',           1, 1, '2026-11-21 09:00:00', '2026-11-21 09:00:00'),
(2, 1,    '后端',     '后端开发相关',         1, 1, '2026-11-21 09:02:00', '2026-11-21 09:02:00'),
(3, 2,    'Java',     'Java 语言与生态',      1, 1, '2026-11-21 09:03:00', '2026-11-21 09:03:00'),
(4, 1,    '前端',     '前端开发相关',         2, 1, '2026-11-21 09:04:00', '2026-11-21 09:04:00'),
(5, 4,    'Vue',      'Vue 框架',             1, 1, '2026-11-21 09:05:00', '2026-11-21 09:05:00'),
(6, NULL, '生活',     '生活随笔',             2, 1, '2026-11-21 09:06:00', '2026-11-21 09:06:00'),
(7, 6,    '读书',     '读书笔记',             1, 1, '2026-11-21 09:07:00', '2026-11-21 09:07:00'),
(8, NULL, '公告',     '站点公告',             3, 1, '2026-11-21 09:08:00', '2026-11-21 09:08:00');

-- 文章（覆盖草稿 / 待审 / 已发布 / 已下架 / 驳回五种状态）
INSERT INTO sys_article (id, title, summary, content, cover, category_id, author_id, status, audit_user_id, audit_time, audit_remark, view_count, comment_count, is_top, publish_time, create_time, update_time, deleted, version) VALUES
(1, 'SSM 全注解整合实践：从零到可运行',
 '不用 Spring Boot，手写 Spring 6 + Spring MVC + MyBatis-Plus 的整合配置。',
 '<h2>为什么不用 Boot</h2><p>课设要求外部 Tomcat 与 war 包部署，本节记录 RootConfig、WebMvcConfig 与 WebAppInitializer 的职责边界。</p><h2>关键点</h2><ul><li>根容器只扫描 Service 与 AOP，排除 Controller</li><li>MVC 容器单独扫描 Controller</li><li>分页插件与自动填充在 SqlSessionFactory 上统一注册</li></ul>',
 NULL, 3, 2, 2, 3, '2026-11-24 10:20:00', '内容完整，准予发布', 128, 3, 1, '2026-11-24 10:25:00', '2026-11-23 15:10:00', '2026-11-24 10:25:00', 0, 2),
(2, 'MyBatis-Plus 逻辑删除与唯一索引的冲突处理',
 '逻辑删除之后用户名不能复用，这是实际开发里绕不开的问题。',
 '<p>当 deleted 参与唯一索引时，删除记录会占住原值。本文对比三种方案：删除时改名、唯一索引加 deleted、业务层校验。</p><p>最终选择：删除时给 username 追加时间戳后缀，保留历史可追溯。</p>',
 NULL, 3, 2, 2, 3, '2026-11-25 09:40:00', '通过', 76, 1, 0, '2026-11-25 09:45:00', '2026-11-24 20:15:00', '2026-11-25 09:45:00', 0, 1),
(3, '多级分类的树形查询与排序设计',
 'parent_id 自关联、递归组装、批量排序落库。',
 '<p>分类树采用一次全量查询后在内存组装，避免递归查库造成 N+1。排序值由前端整体提交，服务端校验同层不重复。</p>',
 NULL, 2, 2, 1, NULL, NULL, NULL, 0, 0, 0, NULL, '2026-11-26 11:00:00', '2026-11-26 11:00:00', 0, 0),
(4, '文章审核流程的边界情况清单',
 '撤回、重复审核、作者自审、审核人离职，逐条给出处理策略。',
 '<p>待审状态下作者可撤回；已发布文章修改后重新进入待审；审核人与作者相同时给出提示但不禁止。</p>',
 NULL, 3, 3, 0, NULL, NULL, NULL, 0, 0, 0, NULL, '2026-11-26 14:30:00', '2026-11-26 16:10:00', 0, 3),
(5, '旧版编辑器迁移说明',
 '旧版富文本字段结构调整，本文已被新版本替代。',
 '<p>该文章已下架，保留用于回收站与版本功能演示。</p>',
 NULL, 5, 2, 3, 3, '2026-11-22 10:00:00', '内容过期，予以下架', 42, 0, 0, '2026-11-21 10:00:00', '2026-11-21 09:50:00', '2026-11-22 10:00:00', 0, 2),
(6, '未经证实的性能优化传言',
 '标题党内容，审核驳回示例。',
 '<p>该文章因缺乏数据支撑被驳回，用于演示驳回状态与审核意见展示。</p>',
 NULL, 2, 2, 4, 3, '2026-11-26 17:00:00', '缺少实测数据，补充后重新提交', 0, 0, 0, NULL, '2026-11-26 16:30:00', '2026-11-26 17:00:00', 0, 1);

-- 标签
INSERT INTO sys_tag (id, name, color, description, sort, status, create_time, update_time) VALUES
(1, 'Java',     '#2d6cdf', 'Java 语言与生态',       1, 1, '2026-11-21 10:00:00', '2026-11-21 10:00:00'),
(2, 'Spring',   '#1f8a4c', 'Spring 框架与整合',     2, 1, '2026-11-21 10:01:00', '2026-11-21 10:01:00'),
(3, 'MyBatis',  '#b96a00', 'MyBatis / MyBatis-Plus', 3, 1, '2026-11-21 10:02:00', '2026-11-21 10:02:00'),
(4, '前端',     '#8e44ad', 'JSP / JavaScript / CSS', 4, 1, '2026-11-21 10:03:00', '2026-11-21 10:03:00'),
(5, '数据库',   '#c0392b', 'MySQL 与 SQL 优化',      5, 1, '2026-11-21 10:04:00', '2026-11-21 10:04:00'),
(6, '性能优化', '#16a085', '性能分析与调优',         6, 1, '2026-11-21 10:05:00', '2026-11-21 10:05:00'),
(7, '读书',     '#7f8c8d', '读书笔记与随笔',         7, 0, '2026-11-21 10:06:00', '2026-11-21 10:06:00');

-- 文章-标签
INSERT INTO sys_article_tag (article_id, tag_id, create_time) VALUES
(1, 1, '2026-11-23 15:12:00'),
(1, 2, '2026-11-23 15:12:00'),
(1, 3, '2026-11-23 15:12:00'),
(2, 3, '2026-11-24 20:18:00'),
(2, 5, '2026-11-24 20:18:00'),
(3, 1, '2026-11-26 11:02:00'),
(5, 4, '2026-11-21 09:55:00'),
(6, 6, '2026-11-26 16:35:00');

-- 评论（覆盖待审 / 通过 / 拒绝与回复；通过数与文章 comment_count 一致）
INSERT INTO sys_comment (id, article_id, parent_id, user_id, content, status, audit_user_id, audit_time, audit_remark, ip, create_time, update_time, deleted, version) VALUES
(1, 1, NULL, 4, '写得很清楚，RootConfig 与 WebMvcConfig 的职责划分一直容易混淆，这篇讲明白了。', 1, 3, '2026-11-24 11:00:00', '内容正常', '127.0.0.1', '2026-11-24 10:40:00', '2026-11-24 11:00:00', 0, 1),
(2, 1, 1,    2, '感谢反馈，后续会补一篇分页插件与自动填充的配置细节。',                       1, 3, '2026-11-24 11:10:00', '作者回复', '127.0.0.1', '2026-11-24 11:05:00', '2026-11-24 11:10:00', 0, 1),
(3, 1, NULL, 4, '请问外部 Tomcat 部署时，静态资源路径需要额外配置吗？',                       1, 3, '2026-11-25 09:00:00', '内容正常', '127.0.0.1', '2026-11-24 20:30:00', '2026-11-25 09:00:00', 0, 1),
(4, 1, NULL, 4, '这条评论用于演示待审核状态，管理员可在评论管理中通过或拒绝。',               0, NULL, NULL, NULL, '127.0.0.1', '2026-11-26 10:00:00', '2026-11-26 10:00:00', 0, 0),
(5, 2, NULL, 2, '删除时改名这个方案我们也用过，确实能绕开唯一索引。',                         1, 3, '2026-11-25 10:00:00', '内容正常', '127.0.0.1', '2026-11-25 09:50:00', '2026-11-25 10:00:00', 0, 1),
(6, 5, NULL, 4, '旧版编辑器迁移后图片全丢了，这篇说明没写清楚。',                             2, 3, '2026-11-22 10:30:00', '与文章主题无关，拒绝', '127.0.0.1', '2026-11-22 10:10:00', '2026-11-22 10:30:00', 0, 1);

-- 日志（操作日志 + 登录日志）
INSERT INTO sys_log (log_type, user_id, username, module, operation, http_method, uri, params, ip, user_agent, duration_ms, result_code, result_msg, create_time) VALUES
(2, 1, 'admin',   '认证',   '登录成功',       'POST', '/login',              '{"username":"admin"}',    '127.0.0.1', 'Mozilla/5.0 (Windows NT 10.0; Win64; x64)', 35,  200, '登录成功', '2026-11-27 08:30:00'),
(2, 2, 'editor',  '认证',   '登录成功',       'POST', '/login',              '{"username":"editor"}',   '127.0.0.1', 'Mozilla/5.0 (Windows NT 10.0; Win64; x64)', 28,  200, '登录成功', '2026-11-26 14:05:00'),
(2, 3, 'auditor', '认证',   '登录成功',       'POST', '/login',              '{"username":"auditor"}',  '127.0.0.1', 'Mozilla/5.0 (Windows NT 10.0; Win64; x64)', 31,  200, '登录成功', '2026-11-26 16:40:00'),
(2, 4, 'viewer',  '认证',   '密码错误',       'POST', '/login',              '{"username":"viewer"}',   '127.0.0.1', 'Mozilla/5.0 (Windows NT 10.0; Win64; x64)', 22,  401, '用户名或密码错误', '2026-11-26 18:12:00'),
(1, 2, 'editor',  '文章管理', '新增文章',     'POST', '/api/articles',       '{"title":"SSM 全注解整合实践：从零到可运行"}', '127.0.0.1', 'Mozilla/5.0 (Windows NT 10.0; Win64; x64)', 68, 200, '操作成功', '2026-11-23 15:10:00'),
(1, 3, 'auditor', '文章管理', '审核通过',     'PUT',  '/api/articles/1/audit','{"status":2,"remark":"内容完整，准予发布"}', '127.0.0.1', 'Mozilla/5.0 (Windows NT 10.0; Win64; x64)', 54, 200, '操作成功', '2026-11-24 10:20:00'),
(1, 1, 'admin',   '角色管理', '分配权限',     'PUT',  '/api/roles/2/permissions','{"permissionIds":[1,2,10,11]}', '127.0.0.1', 'Mozilla/5.0 (Windows NT 10.0; Win64; x64)', 47, 200, '操作成功', '2026-11-25 09:00:00');
