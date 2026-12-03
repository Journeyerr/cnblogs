package com.example.stocknote.dto.response;

import lombok.Data;

@Data
public class AiReviewResult {
    private String summary;
    private Integer tradeRating;
    private String tradeComment;

    public static AiReviewResult of(String summary) {
        AiReviewResult r = new AiReviewResult();
        r.setSummary(summary);
        return r;
    }
}
