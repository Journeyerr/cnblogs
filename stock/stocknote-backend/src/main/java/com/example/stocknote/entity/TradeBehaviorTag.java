package com.example.stocknote.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("trade_behavior_tag")
public class TradeBehaviorTag {
    @TableId(type = IdType.AUTO)
    private Long id;
    @TableField("trade_id")
    private Long tradeId;
    @TableField("tag_id")
    private Long tagId;
    private String source;
    private String status;
    @TableField("tag_code_snapshot")
    private String tagCodeSnapshot;
    @TableField("tag_name_snapshot")
    private String tagNameSnapshot;
    @TableField("weight_snapshot")
    private BigDecimal weightSnapshot;
    @TableField("dimension_snapshot")
    private String dimensionSnapshot;
    @TableField("rule_code")
    private String ruleCode;
    private String reason;
    @TableField("created_at")
    private LocalDateTime createdAt;
    @TableField("updated_at")
    private LocalDateTime updatedAt;
}
