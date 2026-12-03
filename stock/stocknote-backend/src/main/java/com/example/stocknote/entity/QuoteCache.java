package com.example.stocknote.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("quote_cache")
public class QuoteCache {
    @TableId(value = "cache_key", type = IdType.INPUT)
    private String cacheKey;
    @TableField("payload_json")
    private String payloadJson;
    private String source;
    @TableField("fetched_at")
    private LocalDateTime fetchedAt;
    @TableField("expires_at")
    private LocalDateTime expiresAt;
}
