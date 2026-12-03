package com.example.stocknote.service;

import com.example.stocknote.dto.response.AiReviewResult;
import com.example.stocknote.dto.response.TradeOcrResult;

import java.util.List;

public interface DeepSeekService {
    AiReviewResult summarizeReview(String title, String content, String improvement,
                                   Integer emotionScore, Integer executionScore,
                                   List<String> imageUrls);

    TradeOcrResult recognizeTradeImage(String imageUrl);
}
