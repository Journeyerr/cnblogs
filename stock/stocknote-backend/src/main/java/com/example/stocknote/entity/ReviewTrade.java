package com.example.stocknote.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName("review_trade")
public class ReviewTrade {
    @TableField("review_id")
    private Long reviewId;
    @TableField("trade_id")
    private Long tradeId;
}
