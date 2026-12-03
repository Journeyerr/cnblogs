package com.example.stocknote.dto.response;

import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class PositionVO {
    private Long instrumentId;
    private String instrumentCode;
    private String instrumentName;
    private Integer quantity;
    private BigDecimal costBasis;
    private BigDecimal costAmount;
    private BigDecimal lastPrice;
    private BigDecimal marketValue;
    private BigDecimal floatingPnl;
    private BigDecimal realizedPnl;
    private Integer holdDays;
    private LocalDateTime firstBuyTime;
    private LocalDateTime lastTradeTime;
    private boolean stale;
}
