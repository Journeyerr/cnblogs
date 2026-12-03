package com.example.stocknote.controller;

import com.example.stocknote.common.R;
import com.example.stocknote.dto.response.*;
import com.example.stocknote.service.DashboardService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/dashboard")
public class DashboardController {

    private final DashboardService dashboardService;

    public DashboardController(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    @GetMapping("/summary")
    public R<DashboardSummaryVO> summary() { return R.ok(dashboardService.summary()); }

    @GetMapping("/monthly-pnl")
    public R<List<MonthlyPnlVO>> monthly(@RequestParam(required = false) Integer year) {
        return R.ok(dashboardService.monthlyPnl(year));
    }

    @GetMapping("/pnl-by-instrument")
    public R<List<PnlByInstrumentVO>> byInstrument() { return R.ok(dashboardService.pnlByInstrument()); }

    @GetMapping("/recent")
    public R<RecentVO> recent(@RequestParam(defaultValue = "5") int limit) {
        return R.ok(dashboardService.recent(limit));
    }
}
