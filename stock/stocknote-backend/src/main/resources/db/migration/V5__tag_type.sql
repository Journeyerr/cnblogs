-- =============================================================
-- tag 表增加类型区分：REASON=买入理由，EMOTION=交易情绪
-- 已有理由标签通过默认值自动归为 REASON
-- =============================================================

ALTER TABLE `tag`
  ADD COLUMN `type` VARCHAR(16) NOT NULL DEFAULT 'REASON'
  COMMENT '标签类型：REASON=买入理由，EMOTION=交易情绪' AFTER `color`;

-- 交易情绪种子数据（来自公开交易心理资料整理）
INSERT IGNORE INTO `tag` (`name`, `color`, `type`) VALUES
('贪婪',       '#F56C6C', 'EMOTION'),
('恐惧',       '#409EFF', 'EMOTION'),
('踏空FOMO',   '#E6A23C', 'EMOTION'),
('报复性交易', '#F56C6C', 'EMOTION'),
('过度自信',   '#909399', 'EMOTION');
