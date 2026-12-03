package com.example.stocknote.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("trade")
public class Trade {
    @TableId(type = IdType.AUTO)
    private Long id;
    @TableField("user_id")
    private Long userId;
    @TableField("instrument_id")
    private Long instrumentId;
    private Direction direction;
    @TableField("trade_time")
    private LocalDateTime tradeTime;
    private BigDecimal price;
    private Integer quantity;
    private BigDecimal fee;
    @TableField("has_stop_loss")
    private Boolean hasStopLoss;
    @TableField("has_target")
    private Boolean hasTarget;
    @TableField("has_position_plan")
    private Boolean hasPositionPlan;
    @TableField("plan_score")
    private BigDecimal planScore;
    @TableField("discipline_score")
    private BigDecimal disciplineScore;
    @TableField("emotion_score")
    private BigDecimal emotionScore;
    @TableField("consistency_score")
    private BigDecimal consistencyScore;
    @TableField("process_score")
    private BigDecimal processScore;
    @TableField("result_score")
    private BigDecimal resultScore;
    private String note;
    @TableField("realized_pnl")
    private BigDecimal realizedPnl;
    @TableField("cost_basis_after")
    private BigDecimal costBasisAfter;
    @TableField("quantity_after")
    private Integer quantityAfter;
    @TableField("created_at")
    private LocalDateTime createdAt;
    @TableField("updated_at")
    private LocalDateTime updatedAt;
    @TableLogic
    private Integer deleted;
}
