package com.example.stocknote.dto.request;

import lombok.Data;
import javax.validation.constraints.DecimalMin;
import javax.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
public class PositionClearRequest {
    @NotNull
    @DecimalMin(value = "0", inclusive = false)
    private BigDecimal price;

    @NotNull
    private LocalDateTime tradeTime;

    @DecimalMin(value = "0", inclusive = true)
    private BigDecimal fee = BigDecimal.ZERO;

    private String note;
    private List<Long> tagIds;
    private Boolean hasStopLoss;
    private Boolean hasTarget;
    private Boolean hasPositionPlan;
}
