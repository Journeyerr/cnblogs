package com.example.stocknote.market;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class Quote {
    private String code;
    private String name;
    private BigDecimal price;
    private BigDecimal changePercent;
    private Long volume;
    private LocalDateTime fetchedAt;
    private boolean stale;
}
