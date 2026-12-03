-- =============================================================
-- StockNote MVP 初始化脚本（MySQL 8）
-- 由 Flyway 执行，数据库/账号需预先创建
-- =============================================================

CREATE TABLE `user` (
  `id`            BIGINT       NOT NULL AUTO_INCREMENT,
  `username`      VARCHAR(64)  NOT NULL COMMENT '登录账号',
  `password_hash` VARCHAR(100) NOT NULL COMMENT 'BCrypt 哈希',
  `token_version` INT          NOT NULL DEFAULT 0 COMMENT 'JWT 版本号，退出/改密时 +1 使旧 token 失效',
  `created_at`    DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  `updated_at`    DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_username` (`username`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='系统用户（单账号）';

CREATE TABLE `instrument` (
  `id`         BIGINT      NOT NULL AUTO_INCREMENT,
  `code`       CHAR(6)     NOT NULL COMMENT '6 位证券代码',
  `name`       VARCHAR(64) NOT NULL,
  `market`     CHAR(2)     NOT NULL COMMENT 'SH / SZ',
  `type`       VARCHAR(16) NOT NULL DEFAULT 'STOCK' COMMENT 'STOCK / ETF / CB / INDEX',
  `enabled`    TINYINT     NOT NULL DEFAULT 1,
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  `updated_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_instrument_code` (`code`),
  KEY `idx_instrument_name` (`name`),
  CONSTRAINT `ck_instrument_market` CHECK (`market` IN ('SH', 'SZ')),
  CONSTRAINT `ck_instrument_type`   CHECK (`type` IN ('STOCK', 'ETF', 'CB', 'INDEX'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='标的（搜索结果落库）';

CREATE TABLE `tag` (
  `id`         BIGINT      NOT NULL AUTO_INCREMENT,
  `name`       VARCHAR(32) NOT NULL,
  `color`      CHAR(7)     NOT NULL DEFAULT '#409EFF' COMMENT '如 #67C23A',
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_tag_name` (`name`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='自定义标签';

CREATE TABLE `trade` (
  `id`                BIGINT        NOT NULL AUTO_INCREMENT,
  `instrument_id`     BIGINT        NOT NULL,
  `direction`         VARCHAR(8)    NOT NULL COMMENT 'BUY / SELL',
  `trade_time`        DATETIME(3)   NOT NULL COMMENT '成交时间，北京时间',
  `price`             DECIMAL(12,4) NOT NULL,
  `quantity`          INT UNSIGNED  NOT NULL COMMENT '成交数量（股，整数）',
  `fee`               DECIMAL(12,2) NOT NULL DEFAULT 0.00 COMMENT '总手续费；买入摊入成本，卖出扣减盈亏',
  `reason`            VARCHAR(255)  DEFAULT NULL,
  `emotion`           VARCHAR(32)   DEFAULT NULL COMMENT '交易时情绪，自由文本',
  `note`              TEXT          DEFAULT NULL,
  `realized_pnl`      DECIMAL(14,2) NOT NULL DEFAULT 0.00 COMMENT '卖出笔的已实现盈亏；买入笔为 0',
  `cost_basis_after`  DECIMAL(14,4) NOT NULL DEFAULT 0.0000 COMMENT '本笔成交后的持仓均价',
  `quantity_after`    INT           NOT NULL DEFAULT 0 COMMENT '本笔成交后的持仓数量',
  `created_at`        DATETIME(3)   NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  `updated_at`        DATETIME(3)   NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  `deleted`           TINYINT       NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  KEY `idx_trade_time`            (`trade_time` DESC),
  KEY `idx_trade_instrument_time` (`instrument_id`, `trade_time` DESC),
  KEY `idx_trade_direction`       (`direction`),
  CONSTRAINT `fk_trade_instrument` FOREIGN KEY (`instrument_id`) REFERENCES `instrument` (`id`),
  CONSTRAINT `ck_trade_direction` CHECK (`direction` IN ('BUY', 'SELL')),
  CONSTRAINT `ck_trade_positive`  CHECK (`price` > 0 AND `quantity` > 0 AND `fee` >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='交易记录';

CREATE TABLE `review` (
  `id`              BIGINT       NOT NULL AUTO_INCREMENT,
  `review_date`     DATE         NOT NULL,
  `instrument_id`   BIGINT       DEFAULT NULL,
  `title`           VARCHAR(128) NOT NULL,
  `content`         TEXT         DEFAULT NULL,
  `what_went_well`  TEXT         DEFAULT NULL,
  `problems`        TEXT         DEFAULT NULL,
  `improvement`     TEXT         DEFAULT NULL,
  `emotion_score`   TINYINT      DEFAULT NULL COMMENT '1-5',
  `execution_score` TINYINT      DEFAULT NULL COMMENT '1-5',
  `created_at`      DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  `updated_at`      DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  `deleted`         TINYINT      NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  KEY `idx_review_date`       (`review_date` DESC),
  KEY `idx_review_instrument` (`instrument_id`),
  CONSTRAINT `fk_review_instrument` FOREIGN KEY (`instrument_id`) REFERENCES `instrument` (`id`),
  CONSTRAINT `ck_review_scores` CHECK (
    (`emotion_score`   IS NULL OR `emotion_score`   BETWEEN 1 AND 5) AND
    (`execution_score` IS NULL OR `execution_score` BETWEEN 1 AND 5)
  )
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='复盘';

CREATE TABLE `watchlist` (
  `id`            BIGINT      NOT NULL AUTO_INCREMENT,
  `instrument_id` BIGINT      NOT NULL,
  `created_at`    DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_watchlist_instrument` (`instrument_id`),
  CONSTRAINT `fk_watchlist_instrument` FOREIGN KEY (`instrument_id`) REFERENCES `instrument` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='自选列表';

CREATE TABLE `trade_tag` (
  `trade_id` BIGINT NOT NULL,
  `tag_id`   BIGINT NOT NULL,
  PRIMARY KEY (`trade_id`, `tag_id`),
  KEY `idx_tt_tag` (`tag_id`),
  CONSTRAINT `fk_tt_trade` FOREIGN KEY (`trade_id`) REFERENCES `trade` (`id`) ON DELETE CASCADE,
  CONSTRAINT `fk_tt_tag`   FOREIGN KEY (`tag_id`)   REFERENCES `tag` (`id`)   ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='交易-标签';

CREATE TABLE `review_tag` (
  `review_id` BIGINT NOT NULL,
  `tag_id`    BIGINT NOT NULL,
  PRIMARY KEY (`review_id`, `tag_id`),
  KEY `idx_rt_tag` (`tag_id`),
  CONSTRAINT `fk_rt_review` FOREIGN KEY (`review_id`) REFERENCES `review` (`id`) ON DELETE CASCADE,
  CONSTRAINT `fk_rt_tag`    FOREIGN KEY (`tag_id`)    REFERENCES `tag` (`id`)    ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='复盘-标签';

CREATE TABLE `review_trade` (
  `review_id` BIGINT NOT NULL,
  `trade_id`  BIGINT NOT NULL,
  PRIMARY KEY (`review_id`, `trade_id`),
  KEY `idx_rtrade_trade` (`trade_id`),
  CONSTRAINT `fk_rtrade_review` FOREIGN KEY (`review_id`) REFERENCES `review` (`id`) ON DELETE CASCADE,
  CONSTRAINT `fk_rtrade_trade`  FOREIGN KEY (`trade_id`)  REFERENCES `trade` (`id`)  ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='复盘-交易关联（多对多）';

CREATE TABLE `attachment` (
  `id`          BIGINT       NOT NULL AUTO_INCREMENT,
  `biz_type`    VARCHAR(16)  NOT NULL COMMENT 'TRADE / REVIEW',
  `biz_id`      BIGINT       NOT NULL,
  `file_name`   VARCHAR(255) NOT NULL COMMENT '原始文件名',
  `stored_name` VARCHAR(128) NOT NULL COMMENT '随机化文件名',
  `file_path`   VARCHAR(512) NOT NULL COMMENT '可访问相对 URL，如 /uploads/2026/11/ab...webp',
  `mime_type`   VARCHAR(128) NOT NULL,
  `size`        BIGINT       NOT NULL COMMENT '字节数',
  `created_at`  DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_attachment_stored_name` (`stored_name`),
  KEY `idx_attachment_biz` (`biz_type`, `biz_id`),
  CONSTRAINT `ck_attachment_biz` CHECK (`biz_type` IN ('TRADE', 'REVIEW'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='附件';

CREATE TABLE `quote_cache` (
  `cache_key`    VARCHAR(128) NOT NULL COMMENT '如 quote:SH600519 / kline:day:SZ000001:120',
  `payload_json` JSON         NOT NULL,
  `source`       VARCHAR(32)  NOT NULL COMMENT 'sina / tencent / eastmoney / fallback',
  `fetched_at`   DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  `expires_at`   DATETIME(3)  NOT NULL,
  PRIMARY KEY (`cache_key`),
  KEY `idx_quote_cache_expires` (`expires_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='行情二级缓存与降级数据';
