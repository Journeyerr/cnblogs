-- =============================================================
-- 交易规则评分体系
-- 规则预设固定分：正分为好习惯，负分为坏习惯
-- 交易时勾选规则，自动汇总纪律分，用于风格分析
-- =============================================================

CREATE TABLE `trade_rule` (
  `id`          BIGINT       NOT NULL AUTO_INCREMENT,
  `code`        VARCHAR(32)  NOT NULL COMMENT '规则编码',
  `name`        VARCHAR(64)  NOT NULL COMMENT '规则名称',
  `category`    VARCHAR(32)  NOT NULL COMMENT '分类：BUY_LOGIC/SELL_LOGIC/RISK/DISCIPLINE',
  `direction`   VARCHAR(8)   NOT NULL DEFAULT 'BOTH' COMMENT '适用方向：BUY/SELL/BOTH',
  `score`       DECIMAL(4,1) NOT NULL COMMENT '规则分数，正数好习惯，负数坏习惯',
  `description` VARCHAR(255) DEFAULT NULL COMMENT '规则说明',
  `color`       CHAR(7)      NOT NULL DEFAULT '#409EFF',
  `sort_order`  INT          NOT NULL DEFAULT 0,
  `enabled`     TINYINT      NOT NULL DEFAULT 1,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_trade_rule_code` (`code`),
  KEY `idx_trade_rule_category` (`category`),
  CONSTRAINT `ck_trade_rule_category` CHECK (`category` IN ('BUY_LOGIC','SELL_LOGIC','RISK','DISCIPLINE')),
  CONSTRAINT `ck_trade_rule_direction` CHECK (`direction` IN ('BUY','SELL','BOTH')),
  CONSTRAINT `ck_trade_rule_score` CHECK (`score` BETWEEN -10 AND 10)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='交易规则库（预设评分）';

CREATE TABLE `trade_rule_record` (
  `trade_id`       BIGINT       NOT NULL,
  `rule_id`        BIGINT       NOT NULL,
  `score_snapshot` DECIMAL(4,1) NOT NULL COMMENT '勾选时的规则分数快照，规则调整后历史不变',
  PRIMARY KEY (`trade_id`, `rule_id`),
  KEY `idx_trr_rule` (`rule_id`),
  CONSTRAINT `fk_trr_trade` FOREIGN KEY (`trade_id`) REFERENCES `trade` (`id`) ON DELETE CASCADE,
  CONSTRAINT `fk_trr_rule`  FOREIGN KEY (`rule_id`)  REFERENCES `trade_rule` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='交易-规则关联（含分数快照）';

ALTER TABLE `trade` ADD COLUMN `discipline_score` DECIMAL(6,1) NOT NULL DEFAULT 0.0 COMMENT '纪律分：所选规则分数之和' AFTER `fee`;

-- 规则种子数据
INSERT INTO `trade_rule` (`code`, `name`, `category`, `direction`, `score`, `description`, `color`, `sort_order`) VALUES
-- 买入逻辑
('BUY_UNDERVALUED',   '低估买入',     'BUY_LOGIC',   'BUY',  2.0, '估值低于内在价值或历史低位',        '#67C23A', 10),
('BUY_BREAKOUT',      '趋势突破',     'BUY_LOGIC',   'BUY',  2.0, '放量突破关键阻力位',              '#67C23A', 20),
('BUY_EARNINGS',      '业绩超预期',   'BUY_LOGIC',   'BUY',  2.0, '财报数据超市场预期',              '#67C23A', 30),
('BUY_INDUSTRY',      '行业景气',     'BUY_LOGIC',   'BUY',  1.0, '行业处于景气上行周期',            '#95D475', 40),
('BUY_PULLBACK',      '回调加仓',     'BUY_LOGIC',   'BUY',  1.0, '趋势未变时的回调加仓',            '#95D475', 50),
('BUY_FOMO',          '追高买入',     'BUY_LOGIC',   'BUY', -3.0, 'FOMO 情绪下高位追入',             '#F56C6C', 60),
('BUY_TIP',           '听消息买入',   'BUY_LOGIC',   'BUY', -3.0, '基于小道消息或跟风买入',          '#F56C6C', 70),
('BUY_AVERAGE_DOWN',  '摊薄成本加仓', 'BUY_LOGIC',   'BUY', -2.0, '亏损后盲目补仓摊低成本',          '#F56C6C', 80),
-- 卖出逻辑
('SELL_TAKE_PROFIT',  '按计划止盈',   'SELL_LOGIC',  'SELL', 2.0, '达到预设止盈目标后卖出',          '#67C23A', 110),
('SELL_STOP_LOSS',    '触发止损',     'SELL_LOGIC',  'SELL', 2.0, '按纪律执行止损',                  '#67C23A', 120),
('SELL_LOGIC_BROKEN', '逻辑破坏',     'SELL_LOGIC',  'SELL', 2.0, '买入逻辑不再成立',                '#67C23A', 130),
('SELL_OVERVALUED',   '估值过贵',     'SELL_LOGIC',  'SELL', 1.0, '估值明显偏高',                    '#95D475', 140),
('SELL_PANIC',        '恐慌卖出',     'SELL_LOGIC',  'SELL', -3.0, '盘中恐慌割肉',                   '#F56C6C', 150),
('SELL_BREAKEVEN',    '解套就跑',     'SELL_LOGIC',  'SELL', -2.0, '仅因回本就卖出，不考虑逻辑',      '#F56C6C', 160),
-- 风险管理
('RISK_STOP_SET',     '设置止损',     'RISK',        'BOTH', 2.0, '交易前设定明确止损位',            '#409EFF', 210),
('RISK_POSITION',     '仓位控制',     'RISK',        'BOTH', 2.0, '单笔仓位在计划范围内',            '#409EFF', 220),
('RISK_BATCH',        '分批建仓',     'RISK',        'BOTH', 1.0, '分批买入控制择时风险',            '#79BBFF', 230),
('RISK_ALL_IN',       '满仓单只',     'RISK',        'BOTH', -3.0, '满仓押注单一标的',               '#F56C6C', 240),
('RISK_NO_STOP',      '未设止损',     'RISK',        'BOTH', -3.0, '没有止损计划',                   '#F56C6C', 250),
('RISK_LEVERAGE',     '杠杆交易',     'RISK',        'BOTH', -3.0, '使用融资融券等杠杆',             '#F56C6C', 260),
-- 执行纪律
('DISC_PLANNED',      '按计划交易',   'DISCIPLINE',  'BOTH', 2.0, '完全按交易计划执行',              '#409EFF', 310),
('DISC_PATIENT',      '耐心等待',     'DISCIPLINE',  'BOTH', 1.0, '等到理想价位才出手',              '#79BBFF', 320),
('DISC_IMPULSE',      '冲动交易',     'DISCIPLINE',  'BOTH', -3.0, '临时起意，无计划下单',            '#F56C6C', 330),
('DISC_REVENGE',      '报复性交易',   'DISCIPLINE',  'BOTH', -3.0, '亏损后急于翻本加大仓位',          '#F56C6C', 340),
('DISC_OVERCONFIDENT','过度自信',     'DISCIPLINE',  'BOTH', -2.0, '连胜后放大仓位或频率',            '#E6A23C', 350),
('DISC_FREQUENT',     '频繁交易',     'DISCIPLINE',  'BOTH', -2.0, '无信号的频繁进出',                '#E6A23C', 360);

-- 清理旧的情绪/理由标签（复盘标签保留，无 type 的不受影响）
DELETE FROM `tag` WHERE `type` IN ('REASON', 'EMOTION');
