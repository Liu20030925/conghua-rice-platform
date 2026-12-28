-- 2026-11-14 交付前优化：qa_record "我的问答历史"查询按 user_id + create_time 排序，
-- 原只有 idx_user 单列索引，历史量大时排序需 filesort；补复合索引。
-- 已在开发库执行，其他环境部署时执行一次即可（重复执行会报 Duplicate key name，可忽略）。
ALTER TABLE qa_record ADD INDEX idx_user_time (user_id, create_time);
