package com.example.stocknote.service.impl;

import com.example.stocknote.dto.request.TradeQuery;
import com.example.stocknote.dto.request.ReviewQuery;
import com.example.stocknote.dto.response.*;
import com.example.stocknote.mapper.DashboardMapper;
import com.example.stocknote.security.UserContext;
import com.example.stocknote.service.DashboardService;
import com.example.stocknote.service.PositionService;
import com.example.stocknote.service.ReviewService;
import com.example.stocknote.service.TradeService;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@Service
public class DashboardServiceImpl implements DashboardService {

    private static final DateTimeFormatter MONTH_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM");

    private final DashboardMapper dashboardMapper;
    private final TradeService tradeService;
    private final ReviewService reviewService;
    private final PositionService positionService;

    public DashboardServiceImpl(DashboardMapper dashboardMapper,
                                TradeService tradeService,
                                ReviewService reviewService,
                                PositionService positionService) {
        this.dashboardMapper = dashboardMapper;
        this.tradeService = tradeService;
        this.reviewService = reviewService;
        this.positionService = positionService;
    }

    @Override
    public DashboardSummaryVO summary() {
        DashboardSummaryVO vo = dashboardMapper.summary(UserContext.currentUserId());
        if (vo == null) vo = new DashboardSummaryVO();

        BigDecimal positionValue = BigDecimal.ZERO;
        BigDecimal floatPnl = BigDecimal.ZERO;
        for (PositionVO p : positionService.list()) {
            positionValue = positionValue.add(nvl(p.getMarketValue()));
            floatPnl = floatPnl.add(nvl(p.getFloatingPnl()));
        }
        positionValue = positionValue.setScale(2, RoundingMode.HALF_UP);
        floatPnl = floatPnl.setScale(2, RoundingMode.HALF_UP);

        vo.setPositionValue(positionValue);
        vo.setFloatPnl(floatPnl);
        vo.setRealizedPnl(nvl(vo.getRealizedPnl()).add(floatPnl).setScale(2, RoundingMode.HALF_UP));
        vo.setMonthPnl(nvl(vo.getMonthPnl()).add(floatPnl).setScale(2, RoundingMode.HALF_UP));
        return vo;
    }

    @Override
    public List<MonthlyPnlVO> monthlyPnl(Integer year) {
        List<MonthlyPnlVO> list = dashboardMapper.monthlyPnl(UserContext.currentUserId(), year);
        if (list == null) list = new ArrayList<>();

        LocalDate now = LocalDate.now();
        if (year == null || year.intValue() == now.getYear()) {
            String currentMonth = now.format(MONTH_FORMAT);
            MonthlyPnlVO current = list.stream()
                    .filter(v -> currentMonth.equals(v.getMonth()))
                    .findFirst().orElse(null);
            BigDecimal floatPnl = currentFloatPnl();
            if (current == null) {
                if (floatPnl.compareTo(BigDecimal.ZERO) == 0) return list;
                current = new MonthlyPnlVO();
                current.setMonth(currentMonth);
                current.setPnl(BigDecimal.ZERO);
                list.add(current);
                list.sort(Comparator.comparing(MonthlyPnlVO::getMonth));
            }
            current.setPnl(nvl(current.getPnl()).add(floatPnl)
                    .setScale(2, RoundingMode.HALF_UP));
        }
        return list;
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

    private BigDecimal currentFloatPnl() {
        BigDecimal floatPnl = BigDecimal.ZERO;
        for (PositionVO p : positionService.list()) {
            floatPnl = floatPnl.add(nvl(p.getFloatingPnl()));
        }
        return floatPnl.setScale(2, RoundingMode.HALF_UP);
    }

    private static BigDecimal nvl(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }
}
