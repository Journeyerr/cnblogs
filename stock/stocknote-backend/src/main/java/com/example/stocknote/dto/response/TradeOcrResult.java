package com.example.stocknote.dto.response;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class TradeOcrResult {
    private String direction;
    private String rawDirection;
    private String tradeTime;
    private BigDecimal price;
    private Integer quantity;
    private BigDecimal amount;
    private BigDecimal fee;
    private String instrumentCode;
    private String instrumentName;
    private String note;
}
