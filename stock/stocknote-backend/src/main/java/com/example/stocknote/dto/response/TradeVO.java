package com.example.stocknote.dto.response;

import com.example.stocknote.entity.Direction;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
public class TradeVO {
    private Long id;
    private String instrumentCode;
    private String instrumentName;
    private Direction direction;
    private LocalDateTime tradeTime;
    private BigDecimal price;
    private Integer quantity;
    private BigDecimal fee;
    private Boolean hasStopLoss;
    private Boolean hasTarget;
    private Boolean hasPositionPlan;
    private java.math.BigDecimal planScore;
    private java.math.BigDecimal disciplineScore;
    private java.math.BigDecimal emotionScore;
    private java.math.BigDecimal consistencyScore;
    private java.math.BigDecimal processScore;
    private java.math.BigDecimal resultScore;
    private String note;
    private List<BehaviorTagVO> tags;
    private List<ScoreDetailVO> scoreDetails;
    private List<RuleHitVO> ruleHits;
    private List<PendingTagVO> pendingTags;
    private List<Long> attachmentIds;
    private BigDecimal realizedPnl;
    private BigDecimal costBasisAfter;
    private Integer quantityAfter;
    private LocalDateTime createdAt;
}
