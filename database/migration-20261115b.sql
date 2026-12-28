-- ============================================================
-- 2026-11-15 迁移：用户投稿模块（审核通过后进文章库 + 知识库）
-- 可重复执行（CREATE TABLE IF NOT EXISTS，已存在则无副作用）
-- 适用：已有数据库升级；全新库由 kepu.sql 追加同段建表语句
-- ============================================================

CREATE TABLE IF NOT EXISTS `user_submission` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `user_id` BIGINT NOT NULL COMMENT '投稿用户ID',
  `title` VARCHAR(120) NOT NULL COMMENT '文章标题',
  `summary` VARCHAR(300) DEFAULT NULL COMMENT '摘要',
  `content` MEDIUMTEXT NOT NULL COMMENT '正文',
  `category_id` BIGINT NOT NULL COMMENT '投稿分类ID',
  `status` TINYINT NOT NULL DEFAULT 0 COMMENT '审核状态：0待审核，1已通过，2已驳回，3已撤回',
  `reject_reason` VARCHAR(300) DEFAULT NULL COMMENT '驳回原因',
  `article_id` BIGINT DEFAULT NULL COMMENT '通过后生成的文章ID',
  `kb_doc_id` BIGINT DEFAULT NULL COMMENT '通过后生成的知识库文档ID',
  `review_by` BIGINT DEFAULT NULL COMMENT '审核人ID',
  `review_time` DATETIME DEFAULT NULL COMMENT '审核时间',
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '投稿时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_user_time` (`user_id`, `create_time`),
  KEY `idx_status_time` (`status`, `create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户投稿表（管理员审核通过后发布文章并加入知识库）';
