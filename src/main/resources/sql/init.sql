-- 创建数据库
CREATE DATABASE IF NOT EXISTS game_review_analysis DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

USE game_review_analysis;

-- 游戏信息表
CREATE TABLE IF NOT EXISTS `game` (
    `id` BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '游戏ID',
    `game_name` VARCHAR(200) NOT NULL COMMENT '游戏名称',
    `platform` VARCHAR(50) COMMENT '平台：Steam/TapTap/Epic等',
    `game_url` VARCHAR(500) COMMENT '游戏页面URL',
    `app_id` VARCHAR(100) COMMENT '平台应用ID',
    `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    INDEX `idx_game_name` (`game_name`),
    INDEX `idx_platform` (`platform`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='游戏信息表';

-- 评论原始数据表
CREATE TABLE IF NOT EXISTS `review` (
    `id` BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '评论ID',
    `game_id` BIGINT NOT NULL COMMENT '游戏ID',
    `review_id` VARCHAR(100) COMMENT '平台评论ID',
    `user_name` VARCHAR(200) COMMENT '用户名',
    `user_url` VARCHAR(500) COMMENT '用户主页URL',
    `content` TEXT COMMENT '评论内容',
    `original_score` INT COMMENT '原始评分',
    `recommended` TINYINT(1) COMMENT '是否推荐',
    `playtime_forever` INT COMMENT '总游戏时长(分钟)',
    `playtime_at_review` INT COMMENT '评论时游戏时长(分钟)',
    `review_time` DATETIME COMMENT '评论时间',
    `last_played` DATETIME COMMENT '最后游玩时间',
    `helpful_count` INT DEFAULT 0 COMMENT '有用数',
    `funny_count` INT DEFAULT 0 COMMENT '搞笑数',
    `comment_count` INT DEFAULT 0 COMMENT '回复数',
    `language` VARCHAR(50) DEFAULT 'zh-CN' COMMENT '语言',
    `source_platform` VARCHAR(50) COMMENT '来源平台',
    `version` VARCHAR(100) COMMENT '游戏版本',
    `is_analyzed` TINYINT(1) DEFAULT 0 COMMENT '是否已分析',
    `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    INDEX `idx_game_id` (`game_id`),
    INDEX `idx_review_time` (`review_time`),
    INDEX `idx_is_analyzed` (`is_analyzed`),
    INDEX `idx_review_time_game` (`game_id`, `review_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='评论原始数据表';

-- 情感分析结果表
CREATE TABLE IF NOT EXISTS `sentiment_analysis` (
    `id` BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '分析ID',
    `review_id` BIGINT NOT NULL COMMENT '评论ID',
    `game_id` BIGINT NOT NULL COMMENT '游戏ID',
    `sentiment_type` VARCHAR(20) COMMENT '情感类型：positive/negative/neutral',
    `sentiment_score` DOUBLE COMMENT '情感分数(0-1)',
    `positive_score` DOUBLE COMMENT '正面分数',
    `negative_score` DOUBLE COMMENT '负面分数',
    `segmented_words` TEXT COMMENT '分词结果(JSON)',
    `keywords` TEXT COMMENT '关键词(JSON)',
    `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    UNIQUE KEY `uk_review_id` (`review_id`),
    INDEX `idx_game_id` (`game_id`),
    INDEX `idx_sentiment_type` (`sentiment_type`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='情感分析结果表';

-- 词云数据表
CREATE TABLE IF NOT EXISTS `word_cloud` (
    `id` BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT 'ID',
    `game_id` BIGINT NOT NULL COMMENT '游戏ID',
    `word` VARCHAR(100) NOT NULL COMMENT '词语',
    `frequency` INT COMMENT '词频',
    `tf_idf` DOUBLE COMMENT 'TF-IDF值',
    `sentiment_type` VARCHAR(20) COMMENT '情感倾向',
    `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    INDEX `idx_game_id` (`game_id`),
    INDEX `idx_word` (`word`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='词云数据表';

-- 关联规则表
CREATE TABLE IF NOT EXISTS `association_rule` (
    `id` BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '规则ID',
    `game_id` BIGINT NOT NULL COMMENT '游戏ID',
    `antecedent` TEXT COMMENT '前项(JSON数组)',
    `consequent` TEXT COMMENT '后项(JSON数组)',
    `support` DOUBLE COMMENT '支持度',
    `confidence` DOUBLE COMMENT '置信度',
    `lift` DOUBLE COMMENT '提升度',
    `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    INDEX `idx_game_id` (`game_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='关联规则表';

-- 游戏维度评分表
CREATE TABLE IF NOT EXISTS `dimension_score` (
    `id` BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT 'ID',
    `game_id` BIGINT NOT NULL COMMENT '游戏ID',
    `dimension_type` VARCHAR(50) COMMENT '维度类型：graphics/plot/optimization/control/sound',
    `dimension_name` VARCHAR(50) COMMENT '维度名称：画面/剧情/优化/操作/音效',
    `avg_score` DOUBLE COMMENT '平均评分',
    `review_count` INT COMMENT '评论数量',
    `positive_count` INT COMMENT '正面评论数',
    `negative_count` INT COMMENT '负面评论数',
    `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    UNIQUE KEY `uk_game_dimension` (`game_id`, `dimension_type`),
    INDEX `idx_game_id` (`game_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='游戏维度评分表';

-- 版本对比分析表
CREATE TABLE IF NOT EXISTS `version_comparison` (
    `id` BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT 'ID',
    `game_id` BIGINT NOT NULL COMMENT '游戏ID',
    `version` VARCHAR(100) COMMENT '游戏版本',
    `version_time` DATETIME COMMENT '版本时间',
    `review_count` INT COMMENT '评论数量',
    `positive_rate` DOUBLE COMMENT '好评率',
    `avg_sentiment_score` DOUBLE COMMENT '平均情感分数',
    `top_positive_keywords` TEXT COMMENT '热门正面关键词(JSON)',
    `top_negative_keywords` TEXT COMMENT '热门负面关键词(JSON)',
    `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    INDEX `idx_game_id` (`game_id`),
    INDEX `idx_version_time` (`version_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='版本对比分析表';

-- 差评原因聚类表
CREATE TABLE IF NOT EXISTS `negative_review_cluster` (
    `id` BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT 'ID',
    `game_id` BIGINT NOT NULL COMMENT '游戏ID',
    `cluster_id` INT COMMENT '聚类ID',
    `cluster_name` VARCHAR(200) COMMENT '聚类名称',
    `review_count` INT COMMENT '评论数量',
    `top_keywords` TEXT COMMENT '核心关键词(JSON)',
    `example_reviews` TEXT COMMENT '示例评论(JSON)',
    `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    INDEX `idx_game_id` (`game_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='差评原因聚类表';

-- 分析任务表
CREATE TABLE IF NOT EXISTS `analysis_task` (
    `id` BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '任务ID',
    `game_id` BIGINT COMMENT '游戏ID',
    `task_type` VARCHAR(50) COMMENT '任务类型：import/analysis/export',
    `task_name` VARCHAR(200) COMMENT '任务名称',
    `status` VARCHAR(20) COMMENT '状态：pending/running/completed/failed',
    `progress` INT DEFAULT 0 COMMENT '进度(0-100)',
    `total_count` INT COMMENT '总数量',
    `processed_count` INT COMMENT '已处理数量',
    `error_message` TEXT COMMENT '错误信息',
    `start_time` DATETIME COMMENT '开始时间',
    `end_time` DATETIME COMMENT '结束时间',
    `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    INDEX `idx_game_id` (`game_id`),
    INDEX `idx_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='分析任务表';
