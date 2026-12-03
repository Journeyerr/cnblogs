package com.example.stocknote.dto.response;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class ScoreDetailVO {
    private String dimension;
    private String itemCode;
    private String itemName;
    private BigDecimal scoreChange;
    private String source;
    private String reason;
}
