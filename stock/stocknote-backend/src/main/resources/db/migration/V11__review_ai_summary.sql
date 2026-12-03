-- =============================================================
-- 复盘表增加 AI 总结字段
-- 提交复盘时调用 DeepSeek 分析标题/正文/改进/评分/图片，结果写入此列
-- =============================================================

ALTER TABLE `review` ADD COLUMN `ai_summary` TEXT DEFAULT NULL COMMENT 'DeepSeek AI 复盘总结' AFTER `image_urls`;
