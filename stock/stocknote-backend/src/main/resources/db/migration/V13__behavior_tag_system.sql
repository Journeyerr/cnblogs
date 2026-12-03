-- =============================================================
-- 交易行为标签体系（第 1 阶段：标签枚举初始化 + 计划项定义）
-- 严格按 md/标签体系设计.md 定义，不修改已有 code/方向/维度/权重
-- =============================================================

-- 1. 清除旧的一维交易规则体系
DROP TABLE IF EXISTS `trade_rule_record`;
DROP TABLE IF EXISTS `trade_rule`;
ALTER TABLE `trade` DROP COLUMN `discipline_score`;
ALTER TABLE `trade` DROP COLUMN `emotion`;

-- 2. 标签字典表
CREATE TABLE `behavior_tag` (
  `id`          BIGINT       NOT NULL AUTO_INCREMENT,
  `code`        VARCHAR(64)  NOT NULL COMMENT '标签编码，严格按设计文档',
  `name`        VARCHAR(64)  NOT NULL COMMENT '标签名称',
  `tag_group`   VARCHAR(32)  NOT NULL COMMENT '分组：DECISION/EXECUTION/EMOTION/SELL_REASON/PLAN_ITEM',
  `direction`   VARCHAR(8)   NOT NULL COMMENT '适用方向：BUY/SELL/BOTH',
  `weight`      DECIMAL(4,1) NOT NULL DEFAULT 0.0 COMMENT '标签权重（规则类标签本身权重为0，扣分由规则引擎给出）',
  `dimension`   VARCHAR(32)  NOT NULL COMMENT '维度：PLAN/DISCIPLINE/EMOTION/CONSISTENCY/NONE',
  `description` VARCHAR(255) DEFAULT NULL COMMENT '行为描述',
  `sort_order`  INT          NOT NULL DEFAULT 0,
  `enabled`     TINYINT      NOT NULL DEFAULT 1,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_behavior_tag_code` (`code`),
  KEY `idx_bt_group` (`tag_group`),
  CONSTRAINT `ck_bt_group` CHECK (`tag_group` IN ('DECISION','EXECUTION','EMOTION','SELL_REASON','PLAN_ITEM')),
  CONSTRAINT `ck_bt_direction` CHECK (`direction` IN ('BUY','SELL','BOTH')),
  CONSTRAINT `ck_bt_dimension` CHECK (`dimension` IN ('PLAN','DISCIPLINE','EMOTION','CONSISTENCY','NONE'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='交易行为标签字典';

-- 3. 交易-标签关联表（快照 + 来源 + 待确认状态）
CREATE TABLE `trade_behavior_tag` (
  `id`                 BIGINT       NOT NULL AUTO_INCREMENT,
  `trade_id`           BIGINT       NOT NULL,
  `tag_id`             BIGINT       NOT NULL,
  `source`             VARCHAR(16)  NOT NULL DEFAULT 'MANUAL' COMMENT 'MANUAL手工 / RULE规则自动',
  `status`             VARCHAR(16)  NOT NULL DEFAULT 'CONFIRMED' COMMENT 'CONFIRMED生效 / PENDING待确认 / IGNORED已忽略',
  `tag_code_snapshot`  VARCHAR(64)  NOT NULL COMMENT '下单时的标签编码快照',
  `tag_name_snapshot`  VARCHAR(64)  NOT NULL COMMENT '下单时的标签名称快照',
  `weight_snapshot`    DECIMAL(4,1) NOT NULL DEFAULT 0.0 COMMENT '下单时的权重快照',
  `dimension_snapshot` VARCHAR(32)  NOT NULL COMMENT '下单时的维度快照',
  `rule_code`          VARCHAR(64)  DEFAULT NULL COMMENT '命中规则编码（规则自动打标时）',
  `reason`             VARCHAR(255) DEFAULT NULL COMMENT '命中原因，保证每条规则可解释',
  `created_at`         DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at`         DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_tbt_trade_tag` (`trade_id`, `tag_id`),
  KEY `idx_tbt_trade` (`trade_id`),
  KEY `idx_tbt_status` (`status`),
  CONSTRAINT `fk_tbt_trade` FOREIGN KEY (`trade_id`) REFERENCES `trade` (`id`) ON DELETE CASCADE,
  CONSTRAINT `fk_tbt_tag`   FOREIGN KEY (`tag_id`)   REFERENCES `behavior_tag` (`id`),
  CONSTRAINT `ck_tbt_source` CHECK (`source` IN ('MANUAL','RULE')),
  CONSTRAINT `ck_tbt_status` CHECK (`status` IN ('CONFIRMED','PENDING','IGNORED'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='交易-行为标签关联（含快照与确认状态）';

-- 4. 交易表增加计划项（布尔勾选）
ALTER TABLE `trade`
  ADD COLUMN `has_stop_loss`    TINYINT NOT NULL DEFAULT 0 COMMENT '计划项：有明确止损位',
  ADD COLUMN `has_target`       TINYINT NOT NULL DEFAULT 0 COMMENT '计划项：有目标位',
  ADD COLUMN `has_position_plan` TINYINT NOT NULL DEFAULT 0 COMMENT '计划项：有仓位计划';

-- 5. 标签枚举初始化（严格按文档，不增删、不修改）
INSERT INTO `behavior_tag` (`code`, `name`, `tag_group`, `direction`, `weight`, `dimension`, `description`, `sort_order`) VALUES
-- 2.1 决策依据 DECISION（买入必选1个，卖出可选）
('PLAN_BREAKOUT',   '计划内突破',   'DECISION',   'BUY',   3.0, 'PLAN',       '事前定好突破位，触发即执行', 10),
('PLAN_PULLBACK',   '计划内回踩',   'DECISION',   'BUY',   3.0, 'PLAN',       '等回踩支撑位再买入', 20),
('TREND_FOLLOW',    '趋势跟随',     'DECISION',   'BUY',   2.0, 'PLAN',       '顺中期趋势入场', 30),
('COUNTER_TREND',   '逆势抄底',     'DECISION',   'BUY',  -2.0, 'PLAN',       '下跌趋势中接飞刀', 40),
('NEWS_DRIVEN',     '消息驱动',     'DECISION',   'BOTH',  0.0, 'PLAN',       '因公告、新闻、研报入场', 50),
('HERD',            '跟风听人说',   'DECISION',   'BUY',  -3.0, 'PLAN',       '因他人推荐、群聊、大V入场', 60),
('TECH_SIGNAL',     '技术信号',     'DECISION',   'BOTH',  1.0, 'PLAN',       '按自定义指标或形态入场', 70),
('FUND_CHANGE',     '基本面变化',   'DECISION',   'BOTH',  1.0, 'PLAN',       '业绩或行业逻辑变化', 80),
('FOMO',            '情绪冲动追入', 'DECISION',   'BUY',  -4.0, 'PLAN',       '怕错过、看到大涨追入', 90),
('AVERAGE_DOWN',    '摊平成本',     'DECISION',   'BUY',  -4.0, 'PLAN',       '亏损中加仓摊低成本', 100),
-- 2.2 执行质量 EXECUTION（买卖各必选1个）
('AS_PLANNED',      '按计划执行',   'EXECUTION',  'BOTH',  4.0, 'DISCIPLINE', '价格、仓位、时机与预案一致', 110),
('EARLY_ENTRY',     '提前入场',     'EXECUTION',  'BUY',  -2.0, 'DISCIPLINE', '未到计划位就进', 120),
('CHASE_HIGH',      '追高',         'EXECUTION',  'BUY',  -3.0, 'DISCIPLINE', '当日涨幅已大仍追入', 130),
('PANIC_SELL',      '恐慌卖出',     'EXECUTION',  'SELL', -4.0, 'DISCIPLINE', '无逻辑依据，因下跌恐惧卖出', 140),
('DISCIPLINE_STOP', '纪律止损',     'EXECUTION',  'SELL',  4.0, 'DISCIPLINE', '触发止损位立即执行', 150),
('DISCIPLINE_TAKE', '纪律止盈',     'EXECUTION',  'SELL',  3.0, 'DISCIPLINE', '到目标位止盈', 160),
('TRAILING_TAKE',   '移动止盈',     'EXECUTION',  'SELL',  3.0, 'DISCIPLINE', '按移动止盈规则卖出', 170),
('HOLD_LOSS',       '扛单不止损',   'EXECUTION',  'SELL', -4.0, 'DISCIPLINE', '已破止损位仍持有后卖出', 180),
('BATCH_BUILD',     '分批建仓减仓', 'EXECUTION',  'BOTH',  2.0, 'DISCIPLINE', '按计划分批操作', 190),
-- 2.3 情绪状态 EMOTION（买卖各必选1个）
('CALM',            '平静',         'EMOTION',    'BOTH',  2.0, 'EMOTION',    '情绪稳定，按计划', 210),
('GREEDY',          '贪婪',         'EMOTION',    'BOTH', -2.0, 'EMOTION',    '想赚更多，加大仓位或推迟止盈', 220),
('FEARFUL',         '恐惧',         'EMOTION',    'BOTH', -2.0, 'EMOTION',    '怕亏损，过早卖出或不敢买', 230),
('ANXIOUS',         '焦虑',         'EMOTION',    'BOTH', -1.0, 'EMOTION',    '反复看盘、犹豫', 240),
('FOMO_EMO',        '怕错过',       'EMOTION',    'BOTH', -3.0, 'EMOTION',    '追涨情绪', 250),
('REVENGE',         '报复性交易',   'EMOTION',    'BOTH', -4.0, 'EMOTION',    '亏损后急于翻本', 260),
('OVERCONFIDENT',   '过度自信',     'EMOTION',    'BOTH', -2.0, 'EMOTION',    '连胜后放大仓位', 270),
('HESITANT',        '犹豫',         'EMOTION',    'BOTH', -1.0, 'EMOTION',    '信号出现不敢执行', 280),
-- 2.4 卖出原因 SELL_REASON（仅卖出必选1个）
('TARGET_HIT',      '目标达成',     'SELL_REASON','SELL',  3.0, 'DISCIPLINE', '到达目标价卖出', 310),
('STOP_HIT',        '止损触发',     'SELL_REASON','SELL',  2.0, 'DISCIPLINE', '到达止损位卖出', 320),
('LOGIC_BROKEN',    '逻辑破坏',     'SELL_REASON','SELL',  2.0, 'DISCIPLINE', '买入逻辑不再成立', 330),
('TIME_STOP',       '时间止损',     'SELL_REASON','SELL',  2.0, 'DISCIPLINE', '持有超预期时间未兑现', 340),
('SWITCH',          '换股',         'SELL_REASON','SELL',  0.0, 'DISCIPLINE', '有更好机会', 350),
('CASH_NEED',       '资金需求',     'SELL_REASON','SELL',  0.0, 'DISCIPLINE', '非交易原因', 360),
('NO_REASON',       '说不清',       'SELL_REASON','SELL', -3.0, 'DISCIPLINE', '临时起意卖出', 370),
-- 规则自动打标用到的自定义标签（按文档第 7 节归入现有分组，扣分由规则引擎给出）
('FREQUENT_REVERSE','频繁反向',     'EXECUTION',  'BOTH',  0.0, 'CONSISTENCY','24小时内同标的反向交易', 410),
('HEAVY_POSITION',  '重仓',         'EXECUTION',  'BOTH',  0.0, 'CONSISTENCY','单笔金额超过账户总资产30%', 420),
('OUTCOME_BIAS',    '事后偏差',     'EXECUTION',  'BOTH',  0.0, 'NONE',       '卖出后T+3涨幅超过5%，仅记录不扣分', 430);
