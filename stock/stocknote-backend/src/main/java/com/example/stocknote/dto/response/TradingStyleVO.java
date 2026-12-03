package com.example.stocknote.dto.response;

import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

@Data
public class TradingStyleVO {
    private Summary summary;
    private List<ProcessBand> processBands;
    private List<TagStat> tagStats;
    private List<TagStat> emotionStats;
    private List<TagStat> sellReasonStats;
    private List<RuleStat> ruleStats;
    private List<Quadrant> quadrants;
    private List<Trend> trends;

    @Data
    public static class Summary {
        private int totalTrades;
        private BigDecimal avgProcessScore;
        private BigDecimal avgPlanScore;
        private BigDecimal avgDisciplineScore;
        private BigDecimal avgEmotionScore;
        private BigDecimal avgConsistencyScore;
        private BigDecimal avgResultScore;
        private String styleLabel;
        private String styleDescription;
    }

    @Data
    public static class ProcessBand {
        private String label;
        private int tradeCount;
        private BigDecimal winRate;
        private BigDecimal avgResultScore;
    }

    @Data
    public static class TagStat {
        private String code;
        private String name;
        private String tagGroup;
        private int useCount;
        private BigDecimal avgProcessScore;
        private BigDecimal avgResultScore;
    }

    @Data
    public static class RuleStat {
        private String ruleCode;
        private String ruleName;
        private int hitCount;
        private BigDecimal avgDeduction;
    }

    @Data
    public static class Quadrant {
        private String label;
        private int tradeCount;
        private BigDecimal avgProcessScore;
        private BigDecimal avgResultScore;
    }

    @Data
    public static class Trend {
        private String month;
        private int tradeCount;
        private BigDecimal avgProcessScore;
        private BigDecimal avgPlanScore;
        private BigDecimal avgDisciplineScore;
        private BigDecimal avgEmotionScore;
        private BigDecimal avgConsistencyScore;
    }
}
