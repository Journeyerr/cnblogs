package com.example.stocknote.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@TableName("review")
public class Review {
    @TableId(type = IdType.AUTO)
    private Long id;
    @TableField("user_id")
    private Long userId;
    @TableField("review_date")
    private LocalDate reviewDate;
    private String title;
    private String content;
    private String improvement;
    @TableField("image_urls")
    private String imageUrls;
    @TableField("ai_summary")
    private String aiSummary;
    @TableField("ai_trade_rating")
    private Integer aiTradeRating;
    @TableField("ai_trade_comment")
    private String aiTradeComment;
    @TableField("emotion_score")
    private Integer emotionScore;
    @TableField("execution_score")
    private Integer executionScore;
    @TableField("created_at")
    private LocalDateTime createdAt;
    @TableField("updated_at")
    private LocalDateTime updatedAt;
    @TableLogic
    private Integer deleted;
}
