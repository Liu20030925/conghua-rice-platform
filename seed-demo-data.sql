-- 从化香米知识科普平台 演示数据填充脚本
SET NAMES utf8mb4;

-- 评论（消费者 user=2 对已有文章的评论）
INSERT INTO comment (article_id, user_id, content, audit_status, audit_time, auditor_id) VALUES
(1, 2, '原来从化香米是丝苗米品种，涨知识了！', 1, NOW(), 1),
(2, 2, '生态种植方式很环保，支持从化香米！', 1, NOW(), 1),
(3, 2, '选购技巧很实用，已经收藏了。', 1, NOW(), 1),
(4, 2, '按照方法煮出来的米饭真的松软香甜。', 1, NOW(), 1),
(1, 2, '想买一点回家试试，求推荐购买渠道。', 0, NULL, NULL);

-- 点赞收藏（type：1点赞，2收藏）
INSERT INTO like_favorite (user_id, article_id, type) VALUES
(2, 1, 1),
(2, 1, 2),
(2, 2, 1),
(2, 3, 2),
(2, 4, 1),
(2, 4, 2);

-- 答题记录（对应题目答案：1=A 2=B 3=B 4=D）
INSERT INTO quiz_record (user_id, question_id, user_answer, is_correct, score) VALUES
(2, 1, 'A', 1, 10),
(2, 2, 'B', 1, 10),
(2, 3, 'A', 0, 0),
(2, 4, 'D', 1, 10);

-- 分享卡片（card_type=1 科普文章）
INSERT INTO share_card (card_type, source_id, title, summary, source_meta, ai_label, disclaimer, share_token, create_user_id, expire_status) VALUES
(1, 1, '从化香米品种介绍', '从化香米是广州市从化区特产，中国国家地理标志产品，以丝苗米品种为主。', '{"title":"从化香米品种介绍","sourceUnit":"从化区农业农村局","sourceUrl":"","citationIndex":1}', 1, '本内容由AI生成，仅供参考，请以官方发布为准。', 'share_token_article_1_2026', 2, 0),
(1, 4, '从化香米烹饪方法', '从化香米蒸煮后米饭松软可口、冷饭不回生，适合多种烹饪方式。', '{"title":"从化香米烹饪方法","sourceUnit":"从化区农业农村局","sourceUrl":"","citationIndex":1}', 1, '本内容由AI生成，仅供参考，请以官方发布为准。', 'share_token_article_4_2026', 2, 0);

-- AI 生成记录（type：1文稿生成，2出题）
INSERT INTO ai_generation_log (type, input_params, output_content, modified_content, adopt_status, safety_status, filter_hit_words, operator_id) VALUES
(1, '{"title":"从化香米营养价值","categoryId":1,"keywords":"营养价值"}', '从化香米富含碳水化合物、蛋白质、B族维生素及多种矿物质，蒸煮后米香浓郁、口感松软，是日常主食的优质选择。', '从化香米富含碳水化合物、蛋白质、B族维生素及多种矿物质，蒸煮后米香浓郁、口感松软，是日常主食的优质选择。', 1, 1, NULL, 1),
(2, '{"topic":"从化香米选购","count":3,"difficulty":"简单"}', '[{"stem":"选购从化香米时主要观察哪些方面？","options":["色泽","米粒完整度","香味","以上都是"],"answer":"D"},{"stem":"从化香米属于哪种地理标志产品？","options":["中国国家地理标志","广东省名牌","广州市驰名商标","无标志"],"answer":"A"}]', NULL, 0, 1, NULL, 1);

-- 问答记录（消费者 user=2 的历史问答）
INSERT INTO qa_record (user_id, question, retrieved_chunk_ids, answer, citations, ai_label, safety_status, filter_hit_words, response_time, user_feedback, feedback_note) VALUES
(2, '从化香米有什么特点？', NULL, '从化香米具有米粒细长、晶莹剔透、饭香浓郁的特点，蒸煮后米饭松软可口、冷饭不回生。', NULL, 1, 1, NULL, 1234, 1, NULL),
(2, '如何选购从化香米？', NULL, '选购时可从色泽、米粒完整度、香味等方面判断，优先选择颗粒饱满、色泽均匀的香米。', NULL, 1, 1, NULL, 1567, 0, NULL);
