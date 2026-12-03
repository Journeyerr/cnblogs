package com.example.stocknote.dto.response;

import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class InstrumentVO {
    private Long id;
    private String code;
    private String name;
    private String market;
    private String type;
    private BigDecimal lastPrice;
    private BigDecimal changePercent;
    private Long volume;
    private boolean stale;
    private LocalDateTime fetchedAt;
}
