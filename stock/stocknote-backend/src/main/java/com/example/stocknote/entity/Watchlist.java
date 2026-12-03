package com.example.stocknote.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("watchlist")
public class Watchlist {
    @TableId(type = IdType.AUTO)
    private Long id;
    @TableField("user_id")
    private Long userId;
    @TableField("instrument_id")
    private Long instrumentId;
    @TableField("created_at")
    private LocalDateTime createdAt;
}
