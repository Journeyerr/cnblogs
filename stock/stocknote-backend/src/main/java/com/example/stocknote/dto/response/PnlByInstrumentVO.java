package com.example.stocknote.dto.response;

import lombok.Data;
import java.math.BigDecimal;

@Data
public class PnlByInstrumentVO {
    private String code;
    private String name;
    private BigDecimal pnl;
    private long tradeCount;
}
