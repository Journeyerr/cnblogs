-- =============================================================
-- 复盘表增加 AI 交易评价与评分字段
-- 有图片时，DeepSeek 识别图片内容后给出 1-5 分评分和交易评价
-- =============================================================

ALTER TABLE `review` ADD COLUMN `ai_trade_rating` TINYINT DEFAULT NULL COMMENT 'DeepSeek AI 交易评分(1-5，仅有图片时生成)' AFTER `ai_summary`;
ALTER TABLE `review` ADD COLUMN `ai_trade_comment` TEXT DEFAULT NULL COMMENT 'DeepSeek AI 交易评价(仅有图片时生成)' AFTER `ai_trade_rating`;
