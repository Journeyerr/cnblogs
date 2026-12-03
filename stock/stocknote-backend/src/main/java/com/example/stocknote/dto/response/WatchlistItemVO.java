package com.example.stocknote.dto.response;

import lombok.Data;
import java.math.BigDecimal;

@Data
public class WatchlistItemVO {
    private Long id;
    private String code;
    private String name;
    private BigDecimal lastPrice;
    private BigDecimal changePercent;
    private boolean stale;
}
