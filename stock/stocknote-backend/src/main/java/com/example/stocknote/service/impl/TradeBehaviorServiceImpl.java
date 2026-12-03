package com.example.stocknote.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.example.stocknote.entity.*;
import com.example.stocknote.mapper.*;
import com.example.stocknote.security.UserContext;
import com.example.stocknote.service.TradeBehaviorService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class TradeBehaviorServiceImpl implements TradeBehaviorService {

    private static final BigDecimal BASE = new BigDecimal("60");
    private static final String[] DIMENSIONS = {"PLAN", "DISCIPLINE", "EMOTION", "CONSISTENCY"};

    private final TradeMapper tradeMapper;
    private final BehaviorTagMapper tagMapper;
    private final TradeBehaviorTagMapper tradeTagMapper;
    private final TradeScoreDetailMapper detailMapper;
    private final BehaviorRuleMapper ruleMapper;
    private final TradeRuleHitMapper hitMapper;

    public TradeBehaviorServiceImpl(TradeMapper tradeMapper,
                                    BehaviorTagMapper tagMapper,
                                    TradeBehaviorTagMapper tradeTagMapper,
                                    TradeScoreDetailMapper detailMapper,
                                    BehaviorRuleMapper ruleMapper,
                                    TradeRuleHitMapper hitMapper) {
        this.tradeMapper = tradeMapper;
        this.tagMapper = tagMapper;
        this.tradeTagMapper = tradeTagMapper;
        this.detailMapper = detailMapper;
        this.ruleMapper = ruleMapper;
        this.hitMapper = hitMapper;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void apply(Trade trade, List<Long> tagIds) {
        saveManualTags(trade, tagIds);
        evaluateRules(trade);
        recalc(trade.getId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void recalc(Long tradeId) {
        Trade trade = tradeMapper.selectById(tradeId);
        if (trade == null) return;

        Map<String, BigDecimal> delta = new HashMap<>();
        for (String d : DIMENSIONS) delta.put(d, BigDecimal.ZERO);
        List<TradeScoreDetail> details = new ArrayList<>();

        List<TradeBehaviorTag> tags = tradeTagMapper.selectByTradeId(tradeId).stream()
                .filter(t -> "CONFIRMED".equals(t.getStatus())).collect(Collectors.toList());
        Set<String> seen = new HashSet<>();
        for (TradeBehaviorTag t : tags) {
            String code = t.getTagCodeSnapshot();
            if (code == null || !seen.add(code)) continue;
            String dim = t.getDimensionSnapshot();
            BigDecimal w = t.getWeightSnapshot() == null ? BigDecimal.ZERO : t.getWeightSnapshot();
            add(delta, dim, w);
            details.add(detail(tradeId, dim, code, t.getTagNameSnapshot(), w, "TAG",
                    "行为标签【" + t.getTagNameSnapshot() + "】"));
        }

        BigDecimal planItems = BigDecimal.ZERO;
        if (Boolean.TRUE.equals(trade.getHasStopLoss())) {
            planItems = planItems.add(new BigDecimal("2"));
            details.add(detail(tradeId, "PLAN", "PLAN_STOP", "有明确止损位", new BigDecimal("2"), "PLAN", "交易前已设定止损位"));
        }
        if (Boolean.TRUE.equals(trade.getHasTarget())) {
            planItems = planItems.add(new BigDecimal("1"));
            details.add(detail(tradeId, "PLAN", "PLAN_TARGET", "有目标位", new BigDecimal("1"), "PLAN", "交易前已设定目标位"));
        }
        if (Boolean.TRUE.equals(trade.getHasPositionPlan())) {
            planItems = planItems.add(new BigDecimal("1"));
            details.add(detail(tradeId, "PLAN", "PLAN_POSITION", "有仓位计划", new BigDecimal("1"), "PLAN", "交易前已确定仓位"));
        }
        if (!Boolean.TRUE.equals(trade.getHasStopLoss()) && !Boolean.TRUE.equals(trade.getHasTarget())
                && !Boolean.TRUE.equals(trade.getHasPositionPlan())) {
            planItems = planItems.add(new BigDecimal("-3"));
            details.add(detail(tradeId, "PLAN", "PLAN_NONE", "三项全无", new BigDecimal("-3"), "PLAN", "交易前无任何预案"));
        }
        add(delta, "PLAN", planItems);

        List<TradeRuleHit> hits = hitMapper.selectByTradeId(tradeId).stream()
                .filter(h -> "CONFIRMED".equals(h.getStatus())).collect(Collectors.toList());
        for (TradeRuleHit h : hits) {
            BigDecimal d = h.getDeduction() == null ? BigDecimal.ZERO : h.getDeduction();
            add(delta, h.getDimension(), d);
            details.add(detail(tradeId, h.getDimension(), h.getRuleCode(), h.getRuleName(), d, "RULE", h.getReason()));
        }

        int plan = score(delta.get("PLAN"));
        int discipline = score(delta.get("DISCIPLINE"));
        int emotion = score(delta.get("EMOTION"));
        int consistency = score(delta.get("CONSISTENCY"));
        int process = new BigDecimal(plan).multiply(new BigDecimal("0.2"))
                .add(new BigDecimal(discipline).multiply(new BigDecimal("0.4")))
                .add(new BigDecimal(emotion).multiply(new BigDecimal("0.2")))
                .add(new BigDecimal(consistency).multiply(new BigDecimal("0.2")))
                .setScale(0, RoundingMode.HALF_UP).intValue();

        int result = calcResultScore(trade);

        detailMapper.deleteByTradeId(tradeId);
        if (!details.isEmpty()) for (TradeScoreDetail d : details) detailMapper.insert(d);

        tradeMapper.update(new LambdaUpdateWrapper<Trade>()
                .eq(Trade::getId, tradeId)
                .set(Trade::getPlanScore, BigDecimal.valueOf(plan))
                .set(Trade::getDisciplineScore, BigDecimal.valueOf(discipline))
                .set(Trade::getEmotionScore, BigDecimal.valueOf(emotion))
                .set(Trade::getConsistencyScore, BigDecimal.valueOf(consistency))
                .set(Trade::getProcessScore, BigDecimal.valueOf(process))
                .set(Trade::getResultScore, BigDecimal.valueOf(result)));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void confirm(Long tagRecordId, boolean confirm) {
        TradeBehaviorTag record = tradeTagMapper.selectById(tagRecordId);
        if (record == null) return;
        String status = confirm ? "CONFIRMED" : "IGNORED";
        tradeTagMapper.update(new LambdaUpdateWrapper<TradeBehaviorTag>()
                .eq(TradeBehaviorTag::getId, tagRecordId)
                .set(TradeBehaviorTag::getStatus, status));
        if (record.getRuleCode() != null) {
            hitMapper.update(new LambdaUpdateWrapper<TradeRuleHit>()
                    .eq(TradeRuleHit::getTradeId, record.getTradeId())
                    .eq(TradeRuleHit::getRuleCode, record.getRuleCode())
                    .set(TradeRuleHit::getStatus, status));
        }
        recalc(record.getTradeId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void removeAll(Long tradeId) {
        tradeTagMapper.deleteByTradeId(tradeId);
        hitMapper.deleteByTradeId(tradeId);
        detailMapper.deleteByTradeId(tradeId);
    }

    private void saveManualTags(Trade trade, List<Long> tagIds) {
        tradeTagMapper.deleteManualByTradeId(trade.getId());
        if (tagIds == null || tagIds.isEmpty()) return;
        List<Long> ids = tagIds.stream().distinct().collect(Collectors.toList());
        Map<Long, BehaviorTag> map = tagMapper.selectBatchIds(ids).stream()
                .collect(Collectors.toMap(BehaviorTag::getId, t -> t));
        for (Long id : ids) {
            BehaviorTag t = map.get(id);
            if (t == null) continue;
            TradeBehaviorTag rec = new TradeBehaviorTag();
            rec.setTradeId(trade.getId());
            rec.setTagId(id);
            rec.setSource("MANUAL");
            rec.setStatus("CONFIRMED");
            rec.setTagCodeSnapshot(t.getCode());
            rec.setTagNameSnapshot(t.getName());
            rec.setWeightSnapshot(t.getWeight());
            rec.setDimensionSnapshot(t.getDimension());
            tradeTagMapper.insert(rec);
        }
    }

    private void evaluateRules(Trade trade) {
        tradeTagMapper.deleteRuleByTradeId(trade.getId());
        hitMapper.deleteByTradeId(trade.getId());
        List<BehaviorRule> rules = ruleMapper.selectList(new LambdaQueryWrapper<BehaviorRule>()
                .eq(BehaviorRule::getEnabled, true)
                .eq(BehaviorRule::getImplemented, true));
        Set<String> manualCodes = tradeTagMapper.selectByTradeId(trade.getId()).stream()
                .filter(t -> "MANUAL".equals(t.getSource()))
                .map(TradeBehaviorTag::getTagCodeSnapshot).collect(Collectors.toSet());

        for (BehaviorRule rule : rules) {
            String reason = evaluate(rule.getCode(), trade);
            if (reason == null) continue;
            TradeRuleHit hit = new TradeRuleHit();
            hit.setTradeId(trade.getId());
            hit.setRuleCode(rule.getCode());
            hit.setRuleName(rule.getName());
            hit.setDimension(rule.getDimension());
            hit.setDeduction(rule.getDeduction());
            hit.setTagCode(rule.getTagCode());
            hit.setReason(reason);
            hit.setStatus(Boolean.TRUE.equals(rule.getNeedConfirm()) ? "PENDING" : "CONFIRMED");
            hitMapper.insert(hit);

            if (rule.getTagCode() != null && !manualCodes.contains(rule.getTagCode())) {
                BehaviorTag tag = tagMapper.selectOne(new LambdaQueryWrapper<BehaviorTag>()
                        .eq(BehaviorTag::getCode, rule.getTagCode()));
                if (tag == null) continue;
                TradeBehaviorTag rec = new TradeBehaviorTag();
                rec.setTradeId(trade.getId());
                rec.setTagId(tag.getId());
                rec.setSource("RULE");
                rec.setStatus(hit.getStatus());
                rec.setTagCodeSnapshot(tag.getCode());
                rec.setTagNameSnapshot(tag.getName());
                rec.setWeightSnapshot(tag.getWeight());
                rec.setDimensionSnapshot(tag.getDimension());
                rec.setRuleCode(rule.getCode());
                rec.setReason(reason);
                tradeTagMapper.insert(rec);
            }
        }
    }

    private String evaluate(String code, Trade trade) {
        if ("NO_STOP_LOSS".equals(code)) {
            return trade.getDirection() == Direction.BUY && !Boolean.TRUE.equals(trade.getHasStopLoss())
                    ? "买入时未勾选有明确止损位" : null;
        }
        if ("AVERAGE_DOWN_DETECT".equals(code)) {
            if (trade.getDirection() != Direction.BUY) return null;
            List<Trade> prior = tradeMapper.selectList(new LambdaQueryWrapper<Trade>()
                    .eq(Trade::getUserId, UserContext.currentUserId())
                    .eq(Trade::getInstrumentId, trade.getInstrumentId())
                    .eq(Trade::getDirection, Direction.BUY)
                    .lt(Trade::getTradeTime, trade.getTradeTime()));
            if (prior.isEmpty()) return null;
            BigDecimal avg = prior.stream().map(Trade::getPrice).filter(Objects::nonNull)
                    .reduce(BigDecimal.ZERO, BigDecimal::add)
                    .divide(BigDecimal.valueOf(prior.size()), 4, RoundingMode.HALF_UP);
            return trade.getPrice().compareTo(avg) < 0
                    ? "同标的有持仓且本次买入价低于平均成本" : null;
        }
        if ("FREQUENT_REVERSE".equals(code)) {
            LocalDateTime from = trade.getTradeTime().minusHours(24);
            Long count = tradeMapper.selectCount(new LambdaQueryWrapper<Trade>()
                    .eq(Trade::getUserId, UserContext.currentUserId())
                    .eq(Trade::getInstrumentId, trade.getInstrumentId())
                    .ne(Trade::getId, trade.getId())
                    .eq(Trade::getDirection, trade.getDirection() == Direction.BUY ? Direction.SELL : Direction.BUY)
                    .ge(Trade::getTradeTime, from)
                    .le(Trade::getTradeTime, trade.getTradeTime()));
            return count != null && count > 0 ? "24小时内同标的出现反向交易" : null;
        }
        if ("REVENGE_SUSPECT".equals(code)) {
            List<Trade> recent = tradeMapper.selectList(new LambdaQueryWrapper<Trade>()
                    .eq(Trade::getUserId, UserContext.currentUserId())
                    .ne(Trade::getId, trade.getId())
                    .lt(Trade::getTradeTime, trade.getTradeTime())
                    .orderByDesc(Trade::getTradeTime).last("LIMIT 3"));
            if (recent.size() < 3) return null;
            long loss = recent.stream().filter(t -> t.getRealizedPnl() != null
                    && t.getRealizedPnl().compareTo(BigDecimal.ZERO) < 0).count();
            if (loss < 2) return null;
            BigDecimal avgAmount = recent.stream()
                    .map(t -> t.getPrice().multiply(BigDecimal.valueOf(t.getQuantity())))
                    .reduce(BigDecimal.ZERO, BigDecimal::add)
                    .divide(BigDecimal.valueOf(recent.size()), 2, RoundingMode.HALF_UP);
            BigDecimal amount = trade.getPrice().multiply(BigDecimal.valueOf(trade.getQuantity()));
            return amount.compareTo(avgAmount.multiply(new BigDecimal("1.5"))) > 0
                    ? "最近3笔中亏损2笔以上，且本笔金额超过均值1.5倍" : null;
        }
        return null;
    }

    private int calcResultScore(Trade trade) {
        if (trade.getRealizedPnl() == null) return 50;
        BigDecimal amount = trade.getPrice().multiply(BigDecimal.valueOf(trade.getQuantity()));
        if (amount.compareTo(BigDecimal.ZERO) == 0) return 50;
        BigDecimal rate = trade.getRealizedPnl().divide(amount, 4, RoundingMode.HALF_UP)
                .multiply(BigDecimal.valueOf(100));
        BigDecimal score = BigDecimal.valueOf(50).add(rate);
        if (trade.getTradeTime() != null) {
            long days = java.time.temporal.ChronoUnit.DAYS.between(trade.getTradeTime().toLocalDate(),
                    java.time.LocalDate.now());
            if (days > 30) score = score.subtract(BigDecimal.valueOf(5));
            else if (days <= 3) score = score.add(BigDecimal.valueOf(3));
        }
        return clamp(score);
    }

    private void add(Map<String, BigDecimal> delta, String dim, BigDecimal value) {
        if (dim == null || value == null || "NONE".equals(dim)) return;
        delta.merge(dim, value, BigDecimal::add);
    }

    private int score(BigDecimal delta) {
        return clamp(BASE.add(delta == null ? BigDecimal.ZERO : delta));
    }

    private int clamp(BigDecimal v) {
        if (v.compareTo(BigDecimal.ZERO) < 0) return 0;
        if (v.compareTo(BigDecimal.valueOf(100)) > 0) return 100;
        return v.setScale(0, RoundingMode.HALF_UP).intValue();
    }

    private TradeScoreDetail detail(Long tradeId, String dim, String code, String name,
                                    BigDecimal change, String source, String reason) {
        TradeScoreDetail d = new TradeScoreDetail();
        d.setTradeId(tradeId);
        d.setDimension(dim);
        d.setItemCode(code);
        d.setItemName(name);
        d.setScoreChange(change);
        d.setSource(source);
        d.setReason(reason);
        return d;
    }
}
