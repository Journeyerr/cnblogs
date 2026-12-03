-- =============================================================
-- 移除复盘表的 instrument_id 字段
-- 复盘已通过「关联交易」关联标的，不再单独指定
-- =============================================================

ALTER TABLE `review` DROP FOREIGN KEY `fk_review_instrument`;
ALTER TABLE `review` DROP COLUMN `instrument_id`;
