package com.example.stocknote.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;

@Data
@TableName("trade_score_detail")
public class TradeScoreDetail {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long tradeId;
    private String dimension;
    private String itemCode;
    private String itemName;
    private BigDecimal scoreChange;
    private String source;
    private String reason;
}
