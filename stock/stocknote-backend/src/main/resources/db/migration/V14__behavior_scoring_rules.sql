-- =============================================================
-- 交易行为标签体系（第 3~5 阶段：评分、规则引擎、待确认流程）
-- 过程分与结果分独立存储，不混算
-- =============================================================

ALTER TABLE `trade`
  ADD COLUMN `plan_score`        DECIMAL(5,1) NOT NULL DEFAULT 0.0 COMMENT '过程分-计划分(0~100)',
  ADD COLUMN `discipline_score`  DECIMAL(5,1) NOT NULL DEFAULT 0.0 COMMENT '过程分-纪律分(0~100)',
  ADD COLUMN `emotion_score`     DECIMAL(5,1) NOT NULL DEFAULT 0.0 COMMENT '过程分-情绪分(0~100)',
  ADD COLUMN `consistency_score` DECIMAL(5,1) NOT NULL DEFAULT 0.0 COMMENT '过程分-一致性分(0~100)',
  ADD COLUMN `process_score`     DECIMAL(5,1) NOT NULL DEFAULT 0.0 COMMENT '过程总分(0~100)',
  ADD COLUMN `result_score`      DECIMAL(5,1) NOT NULL DEFAULT 0.0 COMMENT '结果分(独立存储，不参与过程分)';

-- 加减分明细（标签、计划项、规则扣分都可解释）
CREATE TABLE `trade_score_detail` (
  `id`           BIGINT       NOT NULL AUTO_INCREMENT,
  `trade_id`     BIGINT       NOT NULL,
  `dimension`    VARCHAR(32)  NOT NULL COMMENT 'PLAN/DISCIPLINE/EMOTION/CONSISTENCY',
  `item_code`    VARCHAR(64)  NOT NULL,
  `item_name`    VARCHAR(64)  NOT NULL,
  `score_change` DECIMAL(5,1) NOT NULL,
  `source`       VARCHAR(16)  NOT NULL COMMENT 'TAG/PLAN/RULE',
  `reason`       VARCHAR(255) DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_tsd_trade` (`trade_id`),
  CONSTRAINT `fk_tsd_trade` FOREIGN KEY (`trade_id`) REFERENCES `trade` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='交易加减分明细';

-- 规则字典（8 条，implemented=0 为行情类扩展点）
CREATE TABLE `behavior_rule` (
  `id`          BIGINT       NOT NULL AUTO_INCREMENT,
  `code`        VARCHAR(64)  NOT NULL,
  `name`        VARCHAR(64)  NOT NULL,
  `description` VARCHAR(255) DEFAULT NULL,
  `dimension`   VARCHAR(32)  NOT NULL COMMENT '扣分维度',
  `deduction`   DECIMAL(5,1) NOT NULL DEFAULT 0.0 COMMENT '规则扣分（负数）',
  `tag_code`    VARCHAR(64)  DEFAULT NULL COMMENT '命中时打的标签',
  `need_confirm` TINYINT     NOT NULL DEFAULT 0 COMMENT '是否标记待确认',
  `implemented` TINYINT      NOT NULL DEFAULT 0 COMMENT '1已实现 0行情类扩展点',
  `enabled`     TINYINT      NOT NULL DEFAULT 1,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_behavior_rule_code` (`code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='交易行为规则字典';

INSERT INTO `behavior_rule` (`code`, `name`, `description`, `dimension`, `deduction`, `tag_code`, `need_confirm`, `implemented`) VALUES
('CHASE_HIGH_DETECT',   '追高检测',       '买入、当日涨幅>5%且成交价接近当日最高价（容差1%）', 'DISCIPLINE', -10.0, 'CHASE_HIGH',       0, 0),
('AVERAGE_DOWN_DETECT', '亏损加仓',       '买入、同标的当前持仓>0且浮动盈亏<0',              'PLAN',       -15.0, 'AVERAGE_DOWN',     0, 1),
('FREQUENT_REVERSE',    '频繁反向',       '24小时内同标的出现反向交易',                     'CONSISTENCY',-10.0, 'FREQUENT_REVERSE', 0, 1),
('NO_STOP_LOSS',        '无止损持仓',     '买入且未勾选有明确止损位',                       'PLAN',        -8.0, NULL,               0, 1),
('HEAVY_POSITION',      '重仓',           '单笔成交金额/账户总资产>30%',                    'CONSISTENCY',-10.0, 'HEAVY_POSITION',   0, 0),
('PANIC_SELL_SUSPECT',  '恐慌卖出嫌疑',   '卖出、当日跌幅>5%且未选任何卖出原因',            'DISCIPLINE', -15.0, 'PANIC_SELL',       1, 0),
('REVENGE_SUSPECT',     '报复性加仓嫌疑', '最近3笔亏损>=2笔且本笔金额>近3笔均值1.5倍',      'EMOTION',    -15.0, 'REVENGE',          1, 1),
('OUTCOME_BIAS',        '事后偏差',       '卖出后T+3涨幅>5%，仅记录不扣分',                  'NONE',         0.0, 'OUTCOME_BIAS',     0, 0);

-- 规则命中记录（待确认标签确认前不参与评分）
CREATE TABLE `trade_rule_hit` (
  `id`         BIGINT       NOT NULL AUTO_INCREMENT,
  `trade_id`   BIGINT       NOT NULL,
  `rule_code`  VARCHAR(64)  NOT NULL,
  `rule_name`  VARCHAR(64)  NOT NULL,
  `dimension`  VARCHAR(32)  NOT NULL,
  `deduction`  DECIMAL(5,1) NOT NULL DEFAULT 0.0,
  `tag_code`   VARCHAR(64)  DEFAULT NULL,
  `reason`     VARCHAR(255) DEFAULT NULL,
  `status`     VARCHAR(16)  NOT NULL DEFAULT 'CONFIRMED' COMMENT 'CONFIRMED/PENDING/IGNORED',
  `created_at` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_trh_trade_rule` (`trade_id`, `rule_code`),
  KEY `idx_trh_status` (`status`),
  CONSTRAINT `fk_trh_trade` FOREIGN KEY (`trade_id`) REFERENCES `trade` (`id`) ON DELETE CASCADE,
  CONSTRAINT `ck_trh_status` CHECK (`status` IN ('CONFIRMED','PENDING','IGNORED'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='交易规则命中记录';
