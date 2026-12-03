-- =============================================================
-- 清空持仓、交易、复盘相关业务数据（不可恢复）
-- 保留：用户、标的、行为标签字典、规则字典、自选、行情缓存
-- 持仓由交易记录实时计算，清空交易后自动归零
-- =============================================================

DELETE FROM `trade_behavior_tag`;
DELETE FROM `trade_rule_hit`;
DELETE FROM `trade_score_detail`;
DELETE FROM `review_trade`;
DELETE FROM `attachment` WHERE `biz_type` IN ('TRADE', 'REVIEW');
DELETE FROM `review`;
DELETE FROM `trade`;
