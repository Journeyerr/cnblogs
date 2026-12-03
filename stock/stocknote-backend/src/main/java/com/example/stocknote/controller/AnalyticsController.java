package com.example.stocknote.controller;

import com.example.stocknote.common.R;
import com.example.stocknote.dto.response.TradingStyleVO;
import com.example.stocknote.service.AnalyticsService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/analytics")
public class AnalyticsController {

    private final AnalyticsService analyticsService;

    public AnalyticsController(AnalyticsService analyticsService) {
        this.analyticsService = analyticsService;
    }

    @GetMapping("/trading-style")
    public R<TradingStyleVO> tradingStyle() {
        return R.ok(analyticsService.tradingStyle());
    }
}
