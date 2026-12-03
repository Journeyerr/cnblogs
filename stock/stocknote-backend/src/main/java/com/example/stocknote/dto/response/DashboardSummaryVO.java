package com.example.stocknote.dto.response;

import lombok.Data;
import java.math.BigDecimal;

@Data
public class DashboardSummaryVO {
    private long tradeCount;
    private long sellCount;
    private BigDecimal winRate;
    private BigDecimal realizedPnl;
    private long monthTradeCount;
    private BigDecimal monthPnl;
    private BigDecimal positionValue;
    private BigDecimal floatPnl;
}
