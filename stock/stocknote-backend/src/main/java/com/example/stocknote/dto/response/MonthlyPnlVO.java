package com.example.stocknote.dto.response;

import lombok.Data;
import java.math.BigDecimal;

@Data
public class MonthlyPnlVO {
    private String month;
    private BigDecimal pnl;
}
