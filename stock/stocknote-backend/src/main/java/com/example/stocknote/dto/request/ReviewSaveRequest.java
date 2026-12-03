package com.example.stocknote.dto.request;

import javax.validation.constraints.*;
import lombok.Data;
import java.time.LocalDate;
import java.util.List;

@Data
public class ReviewSaveRequest {
    @NotNull private LocalDate reviewDate;
    private List<Long> tradeIds;

    @NotBlank @Size(max = 128) private String title;
    private String content;
    private String improvement;

    @Min(1) @Max(5) private Integer emotionScore;
    @Min(1) @Max(5) private Integer executionScore;

    private List<Long> attachmentIds;
}
