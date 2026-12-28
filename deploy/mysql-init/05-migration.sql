-- 由 deploy.ps1 生成：显式建库/选库，避免初始化时未选中数据库导致建表失败
CREATE DATABASE IF NOT EXISTS conghua_rice CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE conghua_rice;
-- 2026-11-14 交付前优化：qa_record "我的问答历史"查询按 user_id + create_time 排序，
-- 原只有 idx_user 单列索引，历史量大时排序需 filesort；补复合索引。
-- 已在开发库执行，其他环境部署时执行一次即可（重复执行会报 Duplicate key name，可忽略）。
ALTER TABLE qa_record ADD INDEX idx_user_time (user_id, create_time);
