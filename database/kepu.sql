-- 从化香米知识科普平台 数据库初始化脚本
-- 来源：开发文档（修订版V1.3）第三章 核心表结构
-- 目标：MySQL 8.0 / utf8mb4_unicode_ci / InnoDB
-- 状态：已在 MySQL 8.0 系列实例实际执行通过，14 张表全部创建成功
SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

CREATE TABLE `user` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `username` VARCHAR(50) NOT NULL COMMENT '用户名',
  `password` VARCHAR(100) NOT NULL COMMENT '密码（BCrypt加密）',
  `nickname` VARCHAR(50) DEFAULT NULL COMMENT '昵称',
  `avatar` VARCHAR(255) DEFAULT NULL COMMENT '头像URL',
  `user_type` TINYINT NOT NULL DEFAULT 0 COMMENT '角色：0消费者，1管理员',
  `status` TINYINT NOT NULL DEFAULT 1 COMMENT '状态：0禁用，1正常',
  `points` INT NOT NULL DEFAULT 0 COMMENT '积分（冗余，与user_points同步）',
  `must_change_pwd` TINYINT NOT NULL DEFAULT 0 COMMENT '1=首次登录需强制改密（种子账号为1）',
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_username` (`username`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户表';

CREATE TABLE `article_category` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `name` VARCHAR(50) NOT NULL COMMENT '分类名称',
  `sort` INT NOT NULL DEFAULT 0 COMMENT '排序',
  `status` TINYINT NOT NULL DEFAULT 1 COMMENT '状态：0禁用，1正常',
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_name` (`name`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='文章分类表';

CREATE TABLE `article` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `title` VARCHAR(200) NOT NULL COMMENT '标题',
  `summary` VARCHAR(500) DEFAULT NULL COMMENT '摘要',
  `content` LONGTEXT NOT NULL COMMENT '正文（富文本HTML）',
  `cover_image` VARCHAR(255) DEFAULT NULL COMMENT '封面图URL',
  `category_id` BIGINT NOT NULL COMMENT '分类ID',
  `author_id` BIGINT NOT NULL COMMENT '作者（管理员）ID',
  `view_count` INT NOT NULL DEFAULT 0 COMMENT '阅读量',
  `like_count` INT NOT NULL DEFAULT 0 COMMENT '点赞数',
  `favorite_count` INT NOT NULL DEFAULT 0 COMMENT '收藏数',
  `status` TINYINT NOT NULL DEFAULT 0 COMMENT '状态：0草稿，1已发布，2已下架',
  `source_type` TINYINT DEFAULT 0 COMMENT '来源：0人工撰写，1AI辅助生成',
  `ai_label` TINYINT NOT NULL DEFAULT 0 COMMENT 'AI生成标识：0人工，1AI辅助生成（前台展示标识）',
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_category` (`category_id`),
  KEY `idx_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='文章表';

CREATE TABLE `comment` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `article_id` BIGINT NOT NULL COMMENT '文章ID',
  `user_id` BIGINT NOT NULL COMMENT '评论用户ID',
  `content` VARCHAR(1000) NOT NULL COMMENT '评论内容',
  `audit_status` TINYINT NOT NULL DEFAULT 0 COMMENT '审核状态：0待审核，1通过，2驳回',
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `audit_time` DATETIME DEFAULT NULL COMMENT '审核时间',
  `auditor_id` BIGINT DEFAULT NULL COMMENT '审核人ID',
  PRIMARY KEY (`id`),
  KEY `idx_article` (`article_id`),
  KEY `idx_audit` (`audit_status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='评论表';

CREATE TABLE `like_favorite` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `user_id` BIGINT NOT NULL COMMENT '用户ID',
  `article_id` BIGINT NOT NULL COMMENT '文章ID',
  `type` TINYINT NOT NULL COMMENT '类型：1点赞，2收藏',
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_article_type` (`user_id`, `article_id`, `type`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='点赞收藏表';

CREATE TABLE `base_location` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `name` VARCHAR(100) NOT NULL COMMENT '基地名称',
  `longitude` DECIMAL(10,6) NOT NULL COMMENT '经度（GCJ-02）',
  `latitude` DECIMAL(10,6) NOT NULL COMMENT '纬度（GCJ-02）',
  `address` VARCHAR(255) DEFAULT NULL COMMENT '地址',
  `description` TEXT DEFAULT NULL COMMENT '简介',
  `image` VARCHAR(255) DEFAULT NULL COMMENT '图片URL',
  `status` TINYINT NOT NULL DEFAULT 1 COMMENT '状态：0下架，1上架',
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='基地信息表';

CREATE TABLE `question` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `stem` TEXT NOT NULL COMMENT '题干',
  `options` JSON NOT NULL COMMENT '选项（JSON数组）',
  `answer` VARCHAR(10) NOT NULL COMMENT '正确答案（如"B"）',
  `analysis` TEXT DEFAULT NULL COMMENT '解析',
  `knowledge_tag` VARCHAR(100) DEFAULT NULL COMMENT '知识点标签',
  `source_type` TINYINT DEFAULT 0 COMMENT '来源：0人工录入，1AI半自动生成',
  `status` TINYINT NOT NULL DEFAULT 1 COMMENT '状态：0禁用，1启用',
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`),
  KEY `idx_tag` (`knowledge_tag`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='题目表';

CREATE TABLE `quiz_record` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `user_id` BIGINT NOT NULL COMMENT '用户ID',
  `question_id` BIGINT NOT NULL COMMENT '题目ID',
  `user_answer` VARCHAR(10) NOT NULL COMMENT '用户答案',
  `is_correct` TINYINT NOT NULL COMMENT '是否正确：0错，1对',
  `score` INT NOT NULL DEFAULT 0 COMMENT '得分',
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '答题时间',
  PRIMARY KEY (`id`),
  KEY `idx_user` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='答题记录表';

CREATE TABLE `user_points` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `user_id` BIGINT NOT NULL COMMENT '用户ID',
  `total_points` INT NOT NULL DEFAULT 0 COMMENT '总积分',
  `total_correct` INT NOT NULL DEFAULT 0 COMMENT '累计答对数',
  `total_answered` INT NOT NULL DEFAULT 0 COMMENT '累计答题数',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户积分表';

CREATE TABLE `kb_document` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `title` VARCHAR(200) NOT NULL COMMENT '文档标题',
  `source_unit` VARCHAR(100) NOT NULL COMMENT '来源单位',
  `source_url` VARCHAR(500) NOT NULL COMMENT '原始链接',
  `file_path` VARCHAR(255) DEFAULT NULL COMMENT '本地文件路径',
  `uploader_id` BIGINT NOT NULL COMMENT '上传者ID',
  `chunk_count` INT NOT NULL DEFAULT 0 COMMENT '切片数',
  `status` TINYINT NOT NULL DEFAULT 0 COMMENT '状态：0处理中，1可用，2已下架，3处理失败',
  `publish_date` DATE DEFAULT NULL COMMENT '原文发布日期',
  `collect_date` DATE DEFAULT NULL COMMENT '采集日期',
  `usage_scope` VARCHAR(255) DEFAULT NULL COMMENT '使用范围（如仅站内科普引用）',
  `audit_status` TINYINT NOT NULL DEFAULT 0 COMMENT '审核状态：0待审，1通过，2驳回',
  `auditor_id` BIGINT DEFAULT NULL COMMENT '审核人ID',
  `audit_time` DATETIME DEFAULT NULL COMMENT '审核时间',
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '上传时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='知识库文档表';

CREATE TABLE `kb_chunk` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键（同时作为FAISS外部向量ID）',
  `document_id` BIGINT NOT NULL COMMENT '所属文档ID',
  `chunk_index` INT NOT NULL COMMENT '切片序号',
  `content` TEXT NOT NULL COMMENT '切片内容',
  `char_count` INT NOT NULL COMMENT '字符数',
  `is_valid` TINYINT NOT NULL DEFAULT 1 COMMENT '有效状态：0失效，1有效',
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`),
  KEY `idx_document` (`document_id`),
  KEY `idx_valid` (`is_valid`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='知识库切片表';

CREATE TABLE `ai_generation_log` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `type` TINYINT NOT NULL COMMENT '类型：1文稿生成，2出题',
  `input_params` TEXT NOT NULL COMMENT '输入参数（JSON）',
  `output_content` LONGTEXT NOT NULL COMMENT '模型输出内容',
  `modified_content` LONGTEXT DEFAULT NULL COMMENT '人工修改后内容',
  `adopt_status` TINYINT NOT NULL DEFAULT 0 COMMENT '采纳状态：0待审核，1已采纳，2已驳回',
  `safety_status` TINYINT NOT NULL DEFAULT 0 COMMENT '安全审核：0待检查，1通过，2命中关键词待复核',
  `filter_hit_words` VARCHAR(255) DEFAULT NULL COMMENT '命中的敏感词（逗号分隔）',
  `operator_id` BIGINT NOT NULL COMMENT '操作人ID',
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '生成时间',
  PRIMARY KEY (`id`),
  KEY `idx_type` (`type`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='AI生成记录表';

CREATE TABLE `qa_record` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `user_id` BIGINT NOT NULL COMMENT '用户ID',
  `question` TEXT NOT NULL COMMENT '用户问题',
  `retrieved_chunk_ids` VARCHAR(500) DEFAULT NULL COMMENT '检索到的切片ID（逗号分隔）',
  `answer` TEXT NOT NULL COMMENT '生成回答',
  `citations` TEXT DEFAULT NULL COMMENT '引用来源（JSON）',
  `ai_label` TINYINT NOT NULL DEFAULT 1 COMMENT 'AI生成标识：1为AI生成',
  `safety_status` TINYINT NOT NULL DEFAULT 0 COMMENT '安全审核：0待检查，1通过，2命中关键词',
  `filter_hit_words` VARCHAR(255) DEFAULT NULL COMMENT '命中的敏感词（逗号分隔）',
  `response_time` INT NOT NULL DEFAULT 0 COMMENT '响应耗时（毫秒）',
  `user_feedback` TINYINT NOT NULL DEFAULT 0 COMMENT '反馈：0无反馈，1回答正确，2回答错误，3信息不全',
  `feedback_note` VARCHAR(500) DEFAULT NULL COMMENT '用户反馈补充说明',
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '提问时间',
  PRIMARY KEY (`id`),
  KEY `idx_user` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='问答记录表';

CREATE TABLE `share_card` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `card_type` TINYINT NOT NULL COMMENT '来源类型：1科普文章，2RAG问答',
  `source_id` BIGINT NOT NULL COMMENT 'article.id 或 qa_record.id',
  `title` VARCHAR(200) NOT NULL COMMENT '卡片标题',
  `summary` VARCHAR(500) DEFAULT NULL COMMENT '摘要',
  `source_meta` JSON NOT NULL COMMENT '来源元数据（文档标题/单位/链接/引用序号）',
  `ai_label` TINYINT NOT NULL DEFAULT 1 COMMENT 'AI生成标识：1展示标识',
  `disclaimer` VARCHAR(255) NOT NULL COMMENT '免责声明固定文案',
  `image_path` VARCHAR(255) DEFAULT NULL COMMENT '卡片图片相对路径',
  `share_token` VARCHAR(64) NOT NULL COMMENT '对外只读令牌（不可枚举）',
  `create_user_id` BIGINT NOT NULL COMMENT '生成用户ID',
  `expire_status` TINYINT NOT NULL DEFAULT 0 COMMENT '0正常，1原资料已失效',
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '生成时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_share_token` (`share_token`),
  KEY `idx_source` (`card_type`, `source_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='知识溯源分享卡片表';
-- ============================================================
-- 初始数据：两个演示账号（admin / user），首次登录强制修改初始口令
-- must_change_pwd=1 会在登录响应中返回标志，前端据此引导改密
-- ============================================================
INSERT INTO `user` (username, password, nickname, user_type, status, points, must_change_pwd) VALUES
('admin', '$2b$10$70Es8Z0Kre2NLWCAocFLGuLErgLmBJKctyJCu.vwnS67IeAws9vZq', '管理员', 1, 1, 0, 1),
('user', '$2b$10$1Q74Kjmhh8AtBS/OCrWtueT.Jqn3WPQnSQ0TF9oo8rabO0Vskxmrq', '测试用户', 0, 1, 0, 1);

INSERT INTO `user_points` (user_id, total_points, total_correct, total_answered) VALUES
(1, 0, 0, 0),
(2, 0, 0, 0);

INSERT INTO `article_category` (name, sort, status) VALUES
('品种特征', 1, 1),
('产区环境', 2, 1),
('选购方法', 3, 1),
('烹饪方法', 4, 1),
('品牌介绍', 5, 1);

INSERT INTO `article` (title, summary, content, cover_image, category_id, author_id, view_count, like_count, favorite_count, status, source_type, ai_label) VALUES
('从化香米品种特征简介', '从化香米以丝苗米为主，米粒细长、晶莹剔透，米饭软滑有嚼劲，香气浓郁。', '<p>从化香米以优质丝苗米品种为主，米粒细长，晶莹剔透，蒸煮后饭粒松软、油润有嚼劲，带有天然的米香。</p>', NULL, 1, 1, 128, 16, 4, 1, 0, 0),
('从化产区生态环境', '从化地处北回归线附近，气候温和、雨水充沛，优质生态为香米生长提供了良好条件。', '<p>从化区位于广州市北部，属亚热带季风气候，光照充足、昼夜温差适中，流溪河贯穿境内，水源洁净，为香米种植提供了优良的生态环境。</p>', NULL, 2, 1, 96, 9, 2, 1, 0, 0),
('如何挑选优质从化香米', '选购时可从米粒外观、色泽、香味与产地标识等方面判断香米品质。', '<p>挑选从化香米时，可观察米粒是否细长均匀、色泽是否莹润，闻其是否有自然米香，并留意包装上的产地与执行标准信息。</p>', NULL, 3, 1, 87, 11, 3, 1, 0, 0),
('从化香米的蒸煮技巧', '掌握合适的米水比例与浸泡时间，能更好地激发香米的口感与香气。', '<p>蒸煮从化香米时，建议先淘洗一至两遍，按 1:1.1 左右的米水比例加水，浸泡约 15 分钟后蒸煮，出锅后焖几分钟口感更佳。</p>', NULL, 4, 1, 75, 8, 2, 1, 0, 0);

INSERT INTO `base_location` (name, longitude, latitude, address, description, status) VALUES
('从化生态丝苗米产业园', 113.586200, 23.548000, '广州市从化区', '从化区重点打造的丝苗米产业园，集标准化种植、加工与品牌运营于一体。', 1),
('从化流溪河香米种植基地', 113.620000, 23.570000, '广州市从化区流溪河沿岸', '依托流溪河优质水源，采用生态种植方式，产出高品质香米。', 1);

INSERT INTO `question` (stem, options, answer, analysis, knowledge_tag, source_type, status) VALUES
('从化香米主要属于哪个品种类型？', '["A.丝苗米（长粒形）","B.圆粒形粳米","C.糯稻","D.黑米"]', 'A', '从化香米以丝苗米为主，米粒细长。', '品种特征', 0, 1),
('从化香米种植的优质水源主要来自哪条河流？', '["A.珠江","B.流溪河","C.东江","D.北江"]', 'B', '流溪河贯穿从化境内，为香米种植提供洁净水源。', '产区环境', 0, 1),
('蒸煮从化香米时，建议的米水比例约为？', '["A.1:0.5","B.1:1.1","C.1:2","D.1:3"]', 'B', '建议按约 1:1.1 的米水比例加水，口感更佳。', '烹饪方法', 0, 1),
('选购从化香米时，以下哪项不是判断品质的依据？', '["A.米粒细长均匀","B.色泽莹润","C.自然米香","D.包装越重越好"]', 'D', '包装重量与品质无直接关系，应关注外观、香味与产地标识。', '选购方法', 0, 1);

SET FOREIGN_KEY_CHECKS = 1;

-- 用户投稿表（2026-11-15 新增：管理员审核通过后发布文章并加入知识库）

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
