package com.example.stocknote.dto.request;

import com.example.stocknote.entity.Direction;
import javax.validation.constraints.Max;
import javax.validation.constraints.Min;
import lombok.Data;
import java.time.LocalDateTime;

@Data
public class TradeQuery {
    @Min(1)
    private int page = 1;

    @Min(1)
    @Max(100)
    private int size = 20;

    private Long instrumentId;
    private String instrumentCode;
    private String keyword;
    private LocalDateTime start;
    private LocalDateTime end;
    private Direction direction;
}
