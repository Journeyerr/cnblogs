-- =============================================================
-- 1. review 表增加 image_urls 字段，直接存储 OSS 图片地址（JSON 数组）
-- 2. 移除复盘标签：交易已改用 trade_rule，复盘不再需要标签
-- =============================================================

ALTER TABLE `review` ADD COLUMN `image_urls` TEXT DEFAULT NULL COMMENT 'OSS 图片地址列表（JSON 数组）' AFTER `improvement`;

DROP TABLE IF EXISTS `review_tag`;
DROP TABLE IF EXISTS `tag`;
