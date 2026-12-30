-- ============================================================
-- 2026-12-29 迁移：高频查询复合索引（后端安全升级）
-- 可重复执行（用 information_schema 判断，已存在则跳过），沿用 migration-20261115.sql 的写法
-- 适用：已有数据库升级；不改 kepu.sql / mysql-init 种子脚本，新装环境执行本脚本即可补齐
-- 执行：mysql -u<用户> -p conghua_rice < database/migration-20261229.sql
-- ============================================================

-- article.idx_status_view：ArticleService.hot / GraphService：status=1 order by view_count desc limit N
SET @idx_exists := (
  SELECT COUNT(*) FROM information_schema.STATISTICS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'article' AND INDEX_NAME = 'idx_status_view'
);
SET @ddl := IF(@idx_exists = 0,
  'ALTER TABLE `article` ADD INDEX `idx_status_view` (`status`, `view_count`)',
  'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- article.idx_category_status：ArticleService.pagePublished/categoryStats、SearchService.related 降级：category_id + status
SET @idx_exists := (
  SELECT COUNT(*) FROM information_schema.STATISTICS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'article' AND INDEX_NAME = 'idx_category_status'
);
SET @ddl := IF(@idx_exists = 0,
  'ALTER TABLE `article` ADD INDEX `idx_category_status` (`category_id`, `status`)',
  'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- quiz_record.idx_user_correct_time：SmartLearningService 错题本：user_id + is_correct=0 order by create_time desc
SET @idx_exists := (
  SELECT COUNT(*) FROM information_schema.STATISTICS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'quiz_record' AND INDEX_NAME = 'idx_user_correct_time'
);
SET @ddl := IF(@idx_exists = 0,
  'ALTER TABLE `quiz_record` ADD INDEX `idx_user_correct_time` (`user_id`, `is_correct`, `create_time`)',
  'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- kb_chunk.idx_doc_valid_index：KbService 切片列表/恢复/有效切片：document_id + is_valid order by chunk_index
SET @idx_exists := (
  SELECT COUNT(*) FROM information_schema.STATISTICS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'kb_chunk' AND INDEX_NAME = 'idx_doc_valid_index'
);
SET @ddl := IF(@idx_exists = 0,
  'ALTER TABLE `kb_chunk` ADD INDEX `idx_doc_valid_index` (`document_id`, `is_valid`, `chunk_index`)',
  'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- qa_record.idx_feedback_time：QaService.negativeFeedbackStats：user_feedback in (2,3) order by create_time desc limit 100
SET @idx_exists := (
  SELECT COUNT(*) FROM information_schema.STATISTICS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'qa_record' AND INDEX_NAME = 'idx_feedback_time'
);
SET @ddl := IF(@idx_exists = 0,
  'ALTER TABLE `qa_record` ADD INDEX `idx_feedback_time` (`user_feedback`, `create_time`)',
  'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- comment.idx_audit_time：CommentService.pageAdmin：audit_status order by create_time desc（已有 idx_article_audit_time 以 article_id 打头，服务不了纯审核筛选）
SET @idx_exists := (
  SELECT COUNT(*) FROM information_schema.STATISTICS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'comment' AND INDEX_NAME = 'idx_audit_time'
);
SET @ddl := IF(@idx_exists = 0,
  'ALTER TABLE `comment` ADD INDEX `idx_audit_time` (`audit_status`, `create_time`)',
  'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- ai_generation_log.idx_type_time：AiGenerationService.pageLog：type order by create_time desc
SET @idx_exists := (
  SELECT COUNT(*) FROM information_schema.STATISTICS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'ai_generation_log' AND INDEX_NAME = 'idx_type_time'
);
SET @ddl := IF(@idx_exists = 0,
  'ALTER TABLE `ai_generation_log` ADD INDEX `idx_type_time` (`type`, `create_time`)',
  'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- share_card.idx_cardtype_time：ShareCardService.pageAdmin：card_type order by create_time desc
SET @idx_exists := (
  SELECT COUNT(*) FROM information_schema.STATISTICS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'share_card' AND INDEX_NAME = 'idx_cardtype_time'
);
SET @ddl := IF(@idx_exists = 0,
  'ALTER TABLE `share_card` ADD INDEX `idx_cardtype_time` (`card_type`, `create_time`)',
  'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- question.idx_status_tag：GraphService/SmartLearningService 知识点聚合：status=1 只取 knowledge_tag，覆盖索引免回表
SET @idx_exists := (
  SELECT COUNT(*) FROM information_schema.STATISTICS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'question' AND INDEX_NAME = 'idx_status_tag'
);
SET @ddl := IF(@idx_exists = 0,
  'ALTER TABLE `question` ADD INDEX `idx_status_tag` (`status`, `knowledge_tag`)',
  'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- kb_document.idx_status_time：KbService.pageAdmin：status order by create_time desc
SET @idx_exists := (
  SELECT COUNT(*) FROM information_schema.STATISTICS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'kb_document' AND INDEX_NAME = 'idx_status_time'
);
SET @ddl := IF(@idx_exists = 0,
  'ALTER TABLE `kb_document` ADD INDEX `idx_status_time` (`status`, `create_time`)',
  'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;
