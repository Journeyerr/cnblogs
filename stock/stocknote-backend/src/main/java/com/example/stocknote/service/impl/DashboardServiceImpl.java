package com.example.stocknote.service.impl;

import com.example.stocknote.dto.request.TradeQuery;
import com.example.stocknote.dto.request.ReviewQuery;
import com.example.stocknote.dto.response.*;
import com.example.stocknote.mapper.DashboardMapper;
import com.example.stocknote.security.UserContext;
import com.example.stocknote.service.DashboardService;
import com.example.stocknote.service.ReviewService;
import com.example.stocknote.service.TradeService;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class DashboardServiceImpl implements DashboardService {

    private final DashboardMapper dashboardMapper;
    private final TradeService tradeService;
    private final ReviewService reviewService;

    public DashboardServiceImpl(DashboardMapper dashboardMapper,
                                TradeService tradeService,
                                ReviewService reviewService) {
        this.dashboardMapper = dashboardMapper;
        this.tradeService = tradeService;
        this.reviewService = reviewService;
    }

    @Override
    public DashboardSummaryVO summary() {
        return dashboardMapper.summary(UserContext.currentUserId());
    }

    @Override
    public List<MonthlyPnlVO> monthlyPnl(Integer year) {
        return dashboardMapper.monthlyPnl(UserContext.currentUserId(), year);
    }

    @Override
    public List<PnlByInstrumentVO> pnlByInstrument() {
        return dashboardMapper.pnlByInstrument(UserContext.currentUserId());
    }

    @Override
    public RecentVO recent(int limit) {
        TradeQuery tq = new TradeQuery();
        tq.setPage(1);
        tq.setSize(limit);
        ReviewQuery rq = new ReviewQuery();
        rq.setPage(1);
        rq.setSize(limit);
        RecentVO vo = new RecentVO();
        vo.setTrades(tradeService.page(tq).getRecords());
        vo.setReviews(reviewService.page(rq).getRecords());
        return vo;
    }
}
