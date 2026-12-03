package com.example.stocknote.dto.response;

import lombok.Data;
import java.time.LocalDate;
import java.util.List;

@Data
public class ReviewVO {
    private Long id;
    private LocalDate reviewDate;
    private List<Long> tradeIds;
    private String title;
    private String content;
    private String improvement;
    private Integer emotionScore;
    private Integer executionScore;
    private List<Long> attachmentIds;
    private List<String> imageUrls;
    private String aiSummary;
    private Integer aiTradeRating;
    private String aiTradeComment;
}
