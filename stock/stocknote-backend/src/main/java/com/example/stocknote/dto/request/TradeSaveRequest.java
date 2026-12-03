package com.example.stocknote.dto.request;

import com.example.stocknote.entity.Direction;
import javax.validation.constraints.*;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
public class TradeSaveRequest {
    @NotBlank
    @Pattern(regexp = "^\\d{6}$", message = "代码必须为 6 位数字")
    private String instrumentCode;

    @NotNull
    private Direction direction;

    @NotNull
    private LocalDateTime tradeTime;

    @NotNull
    @DecimalMin(value = "0", inclusive = false)
    private BigDecimal price;

    @NotNull
    @Min(1)
    private Integer quantity;

    @DecimalMin(value = "0", inclusive = true)
    private BigDecimal fee = BigDecimal.ZERO;

    private String note;

    private List<Long> tagIds;

    private Boolean hasStopLoss;

    private Boolean hasTarget;

    private Boolean hasPositionPlan;

    private List<Long> attachmentIds;
}
