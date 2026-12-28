-- ============================================================
-- 2026-11-15 迁移：首次登录强制改密 + 高频查询复合索引
-- 可重复执行（用 information_schema 判断，已存在则跳过）
-- 适用：已有数据库升级；全新库由 kepu.sql 直接建好该列，本脚本无副作用
-- ============================================================

-- 1) user.must_change_pwd
SET @col_exists := (
  SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'user' AND COLUMN_NAME = 'must_change_pwd'
);
SET @ddl := IF(@col_exists = 0,
  'ALTER TABLE `user` ADD COLUMN `must_change_pwd` TINYINT NOT NULL DEFAULT 0 COMMENT ''1=首次登录需强制改密'' AFTER `points`',
  'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 现有演示账号标记为"需改密"，避免初始口令长期有效
UPDATE `user` SET `must_change_pwd` = 1 WHERE `username` IN ('admin', 'user');

-- 2) 复合索引：与 qa_record(user_id, create_time) 同型的高频查询
SET @idx_exists := (
  SELECT COUNT(*) FROM information_schema.STATISTICS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'quiz_record' AND INDEX_NAME = 'idx_user_time'
);
SET @ddl := IF(@idx_exists = 0,
  'ALTER TABLE `quiz_record` ADD INDEX `idx_user_time` (`user_id`, `create_time`)',
  'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @idx_exists := (
  SELECT COUNT(*) FROM information_schema.STATISTICS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'article' AND INDEX_NAME = 'idx_status_time'
);
SET @ddl := IF(@idx_exists = 0,
  'ALTER TABLE `article` ADD INDEX `idx_status_time` (`status`, `create_time`)',
  'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @idx_exists := (
  SELECT COUNT(*) FROM information_schema.STATISTICS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'comment' AND INDEX_NAME = 'idx_article_audit_time'
);
SET @ddl := IF(@idx_exists = 0,
  'ALTER TABLE `comment` ADD INDEX `idx_article_audit_time` (`article_id`, `audit_status`, `create_time`)',
  'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;
