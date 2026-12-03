package com.example.stocknote.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("trade_rule_hit")
public class TradeRuleHit {
    @TableId(type = IdType.AUTO)
    private Long id;
    @TableField("trade_id")
    private Long tradeId;
    @TableField("rule_code")
    private String ruleCode;
    @TableField("rule_name")
    private String ruleName;
    private String dimension;
    private BigDecimal deduction;
    @TableField("tag_code")
    private String tagCode;
    private String reason;
    private String status;
    @TableField("created_at")
    private LocalDateTime createdAt;
}
