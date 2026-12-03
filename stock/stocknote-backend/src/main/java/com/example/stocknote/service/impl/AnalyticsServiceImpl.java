package com.example.stocknote.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.stocknote.dto.response.TradingStyleVO;
import com.example.stocknote.entity.*;
import com.example.stocknote.mapper.*;
import com.example.stocknote.security.UserContext;
import com.example.stocknote.service.AnalyticsService;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class AnalyticsServiceImpl implements AnalyticsService {

    private static final DateTimeFormatter MONTH = DateTimeFormatter.ofPattern("yyyy-MM");

    private final TradeMapper tradeMapper;
    private final TradeBehaviorTagMapper tagMapper;
    private final TradeRuleHitMapper hitMapper;
    private final BehaviorTagMapper dictMapper;

    public AnalyticsServiceImpl(TradeMapper tradeMapper,
                                TradeBehaviorTagMapper tagMapper,
                                TradeRuleHitMapper hitMapper,
                                BehaviorTagMapper dictMapper) {
        this.tradeMapper = tradeMapper;
        this.tagMapper = tagMapper;
        this.hitMapper = hitMapper;
        this.dictMapper = dictMapper;
    }

    @Override
    public TradingStyleVO tradingStyle() {
        Long userId = UserContext.currentUserId();
        List<Trade> trades = tradeMapper.selectList(new LambdaQueryWrapper<Trade>()
                .eq(Trade::getUserId, userId)
                .eq(Trade::getDeleted, 0)
                .orderByAsc(Trade::getTradeTime));
        Map<Long, Trade> tradeMap = trades.stream().collect(Collectors.toMap(Trade::getId, t -> t));
        List<TradeBehaviorTag> tags = tagMapper.selectConfirmedByUserId(userId);
        List<TradeRuleHit> hits = hitMapper.selectConfirmedByUserId(userId);
        Map<String, BehaviorTag> dict = dictMapper.selectList(null).stream()
                .collect(Collectors.toMap(BehaviorTag::getCode, t -> t, (a, b) -> a));

        TradingStyleVO vo = new TradingStyleVO();
        vo.setSummary(buildSummary(trades));
        vo.setProcessBands(buildBands(trades));
        vo.setTagStats(buildTagStats(tags, tradeMap, dict, null));
        vo.setEmotionStats(buildTagStats(tags, tradeMap, dict, "EMOTION"));
        vo.setSellReasonStats(buildTagStats(tags, tradeMap, dict, "SELL_REASON"));
        vo.setRuleStats(buildRuleStats(hits));
        vo.setQuadrants(buildQuadrants(trades));
        vo.setTrends(buildTrends(trades));
        return vo;
    }

    private TradingStyleVO.Summary buildSummary(List<Trade> trades) {
        TradingStyleVO.Summary s = new TradingStyleVO.Summary();
        s.setTotalTrades(trades.size());
        s.setAvgProcessScore(avg(trades, Trade::getProcessScore));
        s.setAvgPlanScore(avg(trades, Trade::getPlanScore));
        s.setAvgDisciplineScore(avg(trades, Trade::getDisciplineScore));
        s.setAvgEmotionScore(avg(trades, Trade::getEmotionScore));
        s.setAvgConsistencyScore(avg(trades, Trade::getConsistencyScore));
        s.setAvgResultScore(avg(trades, Trade::getResultScore));
        if (trades.isEmpty()) {
            s.setStyleLabel("暂无数据");
            s.setStyleDescription("记录更多交易并选择行为标签后，将自动生成行为分析");
            return s;
        }
        double p = s.getAvgProcessScore().doubleValue();
        if (p >= 85) {
            s.setStyleLabel("高度自律型");
            s.setStyleDescription("过程分优秀，行为一致性高，保持当前节奏");
        } else if (p >= 70) {
            s.setStyleLabel("稳健执行型");
            s.setStyleDescription("整体行为质量良好，仍有少量可优化点");
        } else if (p >= 50) {
            s.setStyleLabel("波动改进型");
            s.setStyleDescription("过程分中等，建议关注低分维度");
        } else {
            s.setStyleLabel("行为待整改");
            s.setStyleDescription("过程分偏低，重点复盘决策与纪律执行");
        }
        return s;
    }

    private List<TradingStyleVO.ProcessBand> buildBands(List<Trade> trades) {
        String[] labels = {"<50", "50~70", "70~85", ">85"};
        List<TradingStyleVO.ProcessBand> result = new ArrayList<>();
        int[][] idx = {{0, 50}, {50, 70}, {70, 85}, {85, 101}};
        for (int i = 0; i < labels.length; i++) {
            final int lo = idx[i][0], hi = idx[i][1];
            List<Trade> g = trades.stream().filter(t -> {
                double v = t.getProcessScore() == null ? 0 : t.getProcessScore().doubleValue();
                return v >= lo && v < hi;
            }).collect(Collectors.toList());
            TradingStyleVO.ProcessBand b = new TradingStyleVO.ProcessBand();
            b.setLabel(labels[i]);
            b.setTradeCount(g.size());
            b.setWinRate(winRate(g));
            b.setAvgResultScore(avg(g, Trade::getResultScore));
            result.add(b);
        }
        return result;
    }

    private List<TradingStyleVO.TagStat> buildTagStats(List<TradeBehaviorTag> tags,
                                                       Map<Long, Trade> tradeMap,
                                                       Map<String, BehaviorTag> dict,
                                                       String groupFilter) {
        Map<String, List<TradeBehaviorTag>> byCode = tags.stream()
                .filter(t -> groupFilter == null || groupFilter.equals(dict.getOrDefault(t.getTagCodeSnapshot(), new BehaviorTag()).getTagGroup()))
                .collect(Collectors.groupingBy(TradeBehaviorTag::getTagCodeSnapshot));
        List<TradingStyleVO.TagStat> result = new ArrayList<>();
        for (Map.Entry<String, List<TradeBehaviorTag>> e : byCode.entrySet()) {
            BehaviorTag d = dict.get(e.getKey());
            List<Trade> related = e.getValue().stream().map(t -> tradeMap.get(t.getTradeId()))
                    .filter(Objects::nonNull).collect(Collectors.toList());
            TradingStyleVO.TagStat s = new TradingStyleVO.TagStat();
            s.setCode(e.getKey());
            s.setName(d == null ? e.getKey() : d.getName());
            s.setTagGroup(d == null ? null : d.getTagGroup());
            s.setUseCount(e.getValue().size());
            s.setAvgProcessScore(avg(related, Trade::getProcessScore));
            s.setAvgResultScore(avg(related, Trade::getResultScore));
            result.add(s);
        }
        return result.stream().sorted((a, b) -> Integer.compare(b.getUseCount(), a.getUseCount()))
                .collect(Collectors.toList());
    }

    private List<TradingStyleVO.RuleStat> buildRuleStats(List<TradeRuleHit> hits) {
        Map<String, List<TradeRuleHit>> byCode = hits.stream()
                .collect(Collectors.groupingBy(TradeRuleHit::getRuleCode));
        List<TradingStyleVO.RuleStat> result = new ArrayList<>();
        for (Map.Entry<String, List<TradeRuleHit>> e : byCode.entrySet()) {
            TradingStyleVO.RuleStat s = new TradingStyleVO.RuleStat();
            s.setRuleCode(e.getKey());
            s.setRuleName(e.getValue().get(0).getRuleName());
            s.setHitCount(e.getValue().size());
            s.setAvgDeduction(e.getValue().stream().map(TradeRuleHit::getDeduction)
                    .filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add)
                    .divide(BigDecimal.valueOf(e.getValue().size()), 1, RoundingMode.HALF_UP));
            result.add(s);
        }
        return result.stream().sorted((a, b) -> Integer.compare(b.getHitCount(), a.getHitCount()))
                .collect(Collectors.toList());
    }

    private List<TradingStyleVO.Quadrant> buildQuadrants(List<Trade> trades) {
        String[] labels = {"高过程高结果-可复制", "高过程低结果-正常波动", "低过程高结果-危险运气", "低过程低结果-重点整改"};
        List<TradingStyleVO.Quadrant> result = new ArrayList<>();
        boolean[][] cond = {{true, true}, {true, false}, {false, true}, {false, false}};
        for (int i = 0; i < labels.length; i++) {
            final boolean hp = cond[i][0], hr = cond[i][1];
            List<Trade> g = trades.stream().filter(t -> {
                double p = t.getProcessScore() == null ? 0 : t.getProcessScore().doubleValue();
                double r = t.getResultScore() == null ? 50 : t.getResultScore().doubleValue();
                return (p >= 70) == hp && (r >= 60) == hr;
            }).collect(Collectors.toList());
            TradingStyleVO.Quadrant q = new TradingStyleVO.Quadrant();
            q.setLabel(labels[i]);
            q.setTradeCount(g.size());
            q.setAvgProcessScore(avg(g, Trade::getProcessScore));
            q.setAvgResultScore(avg(g, Trade::getResultScore));
            result.add(q);
        }
        return result;
    }

    private List<TradingStyleVO.Trend> buildTrends(List<Trade> trades) {
        Map<String, List<Trade>> byMonth = trades.stream().filter(t -> t.getTradeTime() != null)
                .collect(Collectors.groupingBy(t -> t.getTradeTime().format(MONTH), TreeMap::new, Collectors.toList()));
        List<TradingStyleVO.Trend> result = new ArrayList<>();
        for (Map.Entry<String, List<Trade>> e : byMonth.entrySet()) {
            TradingStyleVO.Trend t = new TradingStyleVO.Trend();
            t.setMonth(e.getKey());
            t.setTradeCount(e.getValue().size());
            t.setAvgProcessScore(avg(e.getValue(), Trade::getProcessScore));
            t.setAvgPlanScore(avg(e.getValue(), Trade::getPlanScore));
            t.setAvgDisciplineScore(avg(e.getValue(), Trade::getDisciplineScore));
            t.setAvgEmotionScore(avg(e.getValue(), Trade::getEmotionScore));
            t.setAvgConsistencyScore(avg(e.getValue(), Trade::getConsistencyScore));
            result.add(t);
        }
        return result;
    }

    private BigDecimal avg(List<Trade> trades, java.util.function.Function<Trade, BigDecimal> getter) {
        if (trades.isEmpty()) return BigDecimal.ZERO;
        return trades.stream().map(getter).filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .divide(BigDecimal.valueOf(trades.size()), 1, RoundingMode.HALF_UP);
    }

    private BigDecimal winRate(List<Trade> trades) {
        if (trades.isEmpty()) return BigDecimal.ZERO;
        long win = trades.stream().filter(t -> t.getRealizedPnl() != null
                && t.getRealizedPnl().compareTo(BigDecimal.ZERO) > 0).count();
        return BigDecimal.valueOf(win).divide(BigDecimal.valueOf(trades.size()), 2, RoundingMode.HALF_UP);
    }
}
