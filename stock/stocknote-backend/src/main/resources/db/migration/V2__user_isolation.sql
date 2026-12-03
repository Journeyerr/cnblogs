-- =============================================================
-- 多用户数据隔离：为业务表增加 user_id
-- 历史数据全部归属 admin（按 username 查找）
-- instrument / tag / quote_cache 保持全局共享
-- =============================================================

ALTER TABLE `trade`
  ADD COLUMN `user_id` BIGINT NOT NULL DEFAULT 0 COMMENT '所属用户ID' AFTER `id`,
  ADD KEY `idx_trade_user` (`user_id`, `trade_time` DESC);

ALTER TABLE `review`
  ADD COLUMN `user_id` BIGINT NOT NULL DEFAULT 0 COMMENT '所属用户ID' AFTER `id`,
  ADD KEY `idx_review_user` (`user_id`, `review_date` DESC);

ALTER TABLE `watchlist`
  ADD COLUMN `user_id` BIGINT NOT NULL DEFAULT 0 COMMENT '所属用户ID' AFTER `id`;

-- uk_watchlist_instrument 被外键 fk_watchlist_instrument 引用，需先删外键再删索引
ALTER TABLE `watchlist` DROP FOREIGN KEY `fk_watchlist_instrument`;
ALTER TABLE `watchlist` DROP INDEX `uk_watchlist_instrument`;
ALTER TABLE `watchlist`
  ADD UNIQUE KEY `uk_watchlist_user_instrument` (`user_id`, `instrument_id`),
  ADD KEY `idx_watchlist_user` (`user_id`),
  ADD KEY `idx_watchlist_instrument` (`instrument_id`);
ALTER TABLE `watchlist`
  ADD CONSTRAINT `fk_watchlist_instrument` FOREIGN KEY (`instrument_id`) REFERENCES `instrument` (`id`);

ALTER TABLE `attachment`
  ADD COLUMN `user_id` BIGINT NOT NULL DEFAULT 0 COMMENT '所属用户ID' AFTER `id`,
  ADD KEY `idx_attachment_user` (`user_id`);

-- 历史数据归 admin
SET @admin_id = (SELECT id FROM `user` WHERE username = 'admin' LIMIT 1);
UPDATE `trade` SET `user_id` = @admin_id WHERE `user_id` = 0;
UPDATE `review` SET `user_id` = @admin_id WHERE `user_id` = 0;
UPDATE `watchlist` SET `user_id` = @admin_id WHERE `user_id` = 0;
UPDATE `attachment` SET `user_id` = @admin_id WHERE `user_id` = 0;

-- 添加外键（历史数据已归 admin，若 admin 不存在则跳过）

-- =============================================================
-- 注意：如果 INIT_ADMIN_USERNAME 配置的不是 admin，
-- 上面的 @admin_id 会为 NULL，历史数据仍为 0，需要手动执行：
--   UPDATE trade SET user_id = (SELECT id FROM user WHERE username='你的账号') WHERE user_id = 0;
--   对 review / watchlist / attachment 同样处理
-- =============================================================
