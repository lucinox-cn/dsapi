-- =============================================================================
-- DSapi MySQL 5.7 初始化脚本（项目根目录）
-- 用途：空库首次部署时执行本文件即可建库建表
-- 用法示例：
--   mysql -h 103.24.218.129 -P 3306 -u root -p < init-mysql.sql
-- 与 local-dev/sql/01-schema-mysql.sql 内容一致；业务数据请用
--   python local-dev/sql/migrate/sqlite_to_mysql.py
-- 从 data/dsapi.db 导入（本文件不含业务数据 INSERT）
-- =============================================================================
-- 类型对齐 JPA Entity；时间字段 VARCHAR；软删活跃唯一由应用层保证；无物理外键

CREATE DATABASE IF NOT EXISTS `dsapi` DEFAULT CHARACTER SET utf8mb4 DEFAULT COLLATE utf8mb4_unicode_ci;

USE `dsapi`;

SET NAMES utf8mb4;

CREATE TABLE IF NOT EXISTS `sys_user` (
  `id`            BIGINT        NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `username`      VARCHAR(255)  NOT NULL COMMENT '用户名',
  `password_hash` VARCHAR(255)  NOT NULL COMMENT '密码哈希',
  `phone`         VARCHAR(255)  NOT NULL COMMENT '手机号',
  `role_type`     INT           NOT NULL DEFAULT 2 COMMENT '角色：0-超管 1-管理员 2-普通用户',
  `balance`       DECIMAL(12,2) NOT NULL DEFAULT 0.00 COMMENT '余额，精确到分，>=0',
  `create_time`   VARCHAR(255)  NOT NULL COMMENT '创建时间 yyyy-MM-dd HH:mm:ss',
  `update_time`   VARCHAR(255)  NOT NULL COMMENT '更新时间 yyyy-MM-dd HH:mm:ss',
  `create_user`   BIGINT        DEFAULT NULL COMMENT '创建人ID',
  `update_user`   BIGINT        DEFAULT NULL COMMENT '更新人ID',
  `delete_flag`   INT           NOT NULL DEFAULT 0 COMMENT '删除标记：0-未删除 1-已删除',
  PRIMARY KEY (`id`),
  KEY `idx_sys_user_username` (`username`(64)),
  KEY `idx_sys_user_phone` (`phone`(32)),
  KEY `idx_sys_user_role_type` (`role_type`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='系统用户';

CREATE TABLE IF NOT EXISTS `sys_config` (
  `id`            BIGINT        NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `config_key`    VARCHAR(255)  NOT NULL COMMENT '配置键',
  `config_value`  VARCHAR(255)  NOT NULL COMMENT '配置值',
  `remark`        VARCHAR(255)  DEFAULT NULL COMMENT '备注',
  `create_time`   VARCHAR(255)  NOT NULL COMMENT '创建时间',
  `update_time`   VARCHAR(255)  NOT NULL COMMENT '更新时间',
  `create_user`   BIGINT        DEFAULT NULL COMMENT '创建人ID',
  `update_user`   BIGINT        DEFAULT NULL COMMENT '更新人ID',
  `delete_flag`   INT           NOT NULL DEFAULT 0 COMMENT '删除标记：0-未删除 1-已删除',
  PRIMARY KEY (`id`),
  KEY `idx_sys_config_key` (`config_key`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='全局配置';

CREATE TABLE IF NOT EXISTS `biz_api_key` (
  `id`            BIGINT        NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `user_id`       BIGINT        NOT NULL COMMENT '所属用户ID',
  `key_name`      VARCHAR(255)  DEFAULT NULL COMMENT 'Key 名称',
  `api_key`       VARCHAR(255)  NOT NULL COMMENT 'API Key',
  `create_time`   VARCHAR(255)  NOT NULL COMMENT '创建时间',
  `update_time`   VARCHAR(255)  NOT NULL COMMENT '更新时间',
  `create_user`   BIGINT        DEFAULT NULL COMMENT '创建人ID',
  `update_user`   BIGINT        DEFAULT NULL COMMENT '更新人ID',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_biz_api_key` (`api_key`),
  KEY `idx_biz_api_key_user_id` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='API Key';

CREATE TABLE IF NOT EXISTS `biz_conversation` (
  `id`              BIGINT        NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `user_id`         BIGINT        NOT NULL COMMENT '用户ID',
  `title`           VARCHAR(255)  DEFAULT NULL COMMENT '会话标题',
  `deep_thinking`   INT           NOT NULL DEFAULT 0 COMMENT '深度思考：0-关 1-开',
  `smart_search`    INT           NOT NULL DEFAULT 0 COMMENT '联网搜索：0-关 1-开',
  `create_time`     VARCHAR(255)  NOT NULL COMMENT '创建时间',
  `update_time`     VARCHAR(255)  NOT NULL COMMENT '更新时间',
  `create_user`     BIGINT        DEFAULT NULL COMMENT '创建人ID',
  `update_user`     BIGINT        DEFAULT NULL COMMENT '更新人ID',
  `delete_flag`     INT           NOT NULL DEFAULT 0 COMMENT '删除标记：0-未删除 1-已删除',
  PRIMARY KEY (`id`),
  KEY `idx_biz_conversation_user_id` (`user_id`),
  KEY `idx_biz_conversation_user_active_recent` (`user_id`, `delete_flag`, `update_time`(32))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='本系统对话会话';

CREATE TABLE IF NOT EXISTS `biz_chat_message` (
  `id`               BIGINT        NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `conversation_id`  BIGINT        NOT NULL COMMENT '会话ID',
  `role_name`        VARCHAR(255)  NOT NULL COMMENT '角色',
  `content`          MEDIUMTEXT    NOT NULL COMMENT '消息内容',
  `create_time`      VARCHAR(255)  NOT NULL COMMENT '创建时间',
  `update_time`      VARCHAR(255)  NOT NULL COMMENT '更新时间',
  `create_user`      BIGINT        DEFAULT NULL COMMENT '创建人ID',
  `update_user`      BIGINT        DEFAULT NULL COMMENT '更新人ID',
  `delete_flag`      INT           NOT NULL DEFAULT 0 COMMENT '删除标记：0-未删除 1-已删除',
  PRIMARY KEY (`id`),
  KEY `idx_biz_chat_message_conv` (`conversation_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='对话消息';

CREATE TABLE IF NOT EXISTS `biz_deepseek_session` (
  `id`                  BIGINT        NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `login_scheme`        INT           NOT NULL DEFAULT 1 COMMENT '登录方案：1/2',
  `session_payload`     TEXT          NOT NULL COMMENT '登录态载荷',
  `is_active`           INT           NOT NULL DEFAULT 1 COMMENT '是否有效：0-否 1-是',
  `last_check_time`     VARCHAR(255)  DEFAULT NULL COMMENT '最近校验时间',
  `last_stage`          VARCHAR(255)  DEFAULT NULL COMMENT '最近登录阶段码',
  `last_error`          VARCHAR(255)  DEFAULT NULL COMMENT '最近错误信息',
  `headed_flag`         INT           DEFAULT 1 COMMENT '有头：0-无头 1-有头',
  `page_url`            VARCHAR(255)  DEFAULT NULL COMMENT '当前页 URL',
  `browser_mode`        INT           DEFAULT 0 COMMENT '浏览器模式：0/1/2',
  `storage_state_path`  VARCHAR(255)  DEFAULT NULL COMMENT 'storage 路径',
  `create_time`         VARCHAR(255)  NOT NULL COMMENT '创建时间',
  `update_time`         VARCHAR(255)  NOT NULL COMMENT '更新时间',
  `create_user`         BIGINT        DEFAULT NULL COMMENT '创建人ID',
  `update_user`         BIGINT        DEFAULT NULL COMMENT '更新人ID',
  `delete_flag`         INT           NOT NULL DEFAULT 0 COMMENT '删除标记：0-未删除 1-已删除',
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='DeepSeek 登录态';

CREATE TABLE IF NOT EXISTS `biz_deepseek_tab` (
  `id`               BIGINT        NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `conversation_id`  BIGINT        NOT NULL COMMENT '本系统会话ID',
  `user_id`          BIGINT        NOT NULL COMMENT '用户ID',
  `deepseek_chat_id` VARCHAR(255)  DEFAULT NULL COMMENT 'DeepSeek 侧会话ID',
  `create_time`      VARCHAR(255)  NOT NULL COMMENT '创建时间',
  `update_time`      VARCHAR(255)  NOT NULL COMMENT '更新时间',
  `create_user`      BIGINT        DEFAULT NULL COMMENT '创建人ID',
  `update_user`      BIGINT        DEFAULT NULL COMMENT '更新人ID',
  `delete_flag`      INT           NOT NULL DEFAULT 0 COMMENT '删除标记：0-未删除 1-已删除',
  PRIMARY KEY (`id`),
  KEY `idx_biz_deepseek_tab_conv` (`conversation_id`),
  KEY `idx_biz_deepseek_tab_user_id` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='DeepSeek 标签映射';

CREATE TABLE IF NOT EXISTS `biz_api_sticky_chat` (
  `id`               BIGINT        NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `api_key_id`       BIGINT        NOT NULL COMMENT 'API Key ID',
  `user_id`          BIGINT        NOT NULL COMMENT '用户ID',
  `conversation_id`  BIGINT        NOT NULL COMMENT '粘性会话ID',
  `create_time`      VARCHAR(255)  NOT NULL COMMENT '创建时间',
  `update_time`      VARCHAR(255)  NOT NULL COMMENT '更新时间',
  `create_user`      BIGINT        DEFAULT NULL COMMENT '创建人ID',
  `update_user`      BIGINT        DEFAULT NULL COMMENT '更新人ID',
  `delete_flag`      INT           NOT NULL DEFAULT 0 COMMENT '删除标记：0-未删除 1-已删除',
  PRIMARY KEY (`id`),
  KEY `idx_biz_api_sticky_chat_key` (`api_key_id`),
  KEY `idx_biz_api_sticky_chat_user_id` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='Provider 粘性会话';

CREATE TABLE IF NOT EXISTS `log_operation` (
  `id`            BIGINT        NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `biz_type`      VARCHAR(255)  NOT NULL COMMENT '业务类型',
  `biz_id`        BIGINT        DEFAULT NULL COMMENT '业务主键',
  `action_type`   VARCHAR(255)  NOT NULL COMMENT '动作类型',
  `before_data`   TEXT          DEFAULT NULL COMMENT '变更前快照',
  `after_data`    TEXT          DEFAULT NULL COMMENT '变更后快照',
  `operator_id`   BIGINT        DEFAULT NULL COMMENT '操作人ID',
  `create_time`   VARCHAR(255)  NOT NULL COMMENT '创建时间',
  PRIMARY KEY (`id`),
  KEY `idx_log_operation_biz` (`biz_type`, `biz_id`),
  KEY `idx_log_operation_time` (`create_time`(32))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='操作审计日志';

CREATE TABLE IF NOT EXISTS `log_api_call` (
  `id`             BIGINT        NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `user_id`        BIGINT        NOT NULL COMMENT '用户ID',
  `api_key_id`     BIGINT        DEFAULT NULL COMMENT 'API Key ID',
  `unit_price`     DECIMAL(12,2) NOT NULL COMMENT '本次扣费单价',
  `balance_after`  DECIMAL(12,2) DEFAULT NULL COMMENT '扣费后余额',
  `request_id`     VARCHAR(255)  DEFAULT NULL COMMENT '请求追踪ID',
  `success_flag`   INT           NOT NULL DEFAULT 1 COMMENT '是否成功：0-失败 1-成功',
  `error_msg`      VARCHAR(255)  DEFAULT NULL COMMENT '错误信息',
  `create_time`    VARCHAR(255)  NOT NULL COMMENT '创建时间',
  PRIMARY KEY (`id`),
  KEY `idx_log_api_call_user_id` (`user_id`),
  KEY `idx_log_api_call_time` (`create_time`(32))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='API 调用扣费日志';

CREATE TABLE IF NOT EXISTS `log_deepseek_login` (
  `id`            BIGINT        NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `login_scheme`  INT           NOT NULL COMMENT '登录方案：1/2',
  `stage_code`    VARCHAR(255)  NOT NULL COMMENT '阶段码',
  `success_flag`  INT           NOT NULL DEFAULT 0 COMMENT '是否成功：0-否 1-是',
  `page_url`      VARCHAR(255)  DEFAULT NULL COMMENT '页面 URL',
  `error_msg`     VARCHAR(255)  DEFAULT NULL COMMENT '错误信息',
  `operator_id`   BIGINT        DEFAULT NULL COMMENT '操作人ID',
  `create_time`   VARCHAR(255)  NOT NULL COMMENT '创建时间',
  PRIMARY KEY (`id`),
  KEY `idx_log_deepseek_login_time` (`create_time`(32)),
  KEY `idx_log_deepseek_login_scheme` (`login_scheme`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='DeepSeek 登录尝试日志';
