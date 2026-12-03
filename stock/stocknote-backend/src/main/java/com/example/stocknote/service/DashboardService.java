package com.example.stocknote.service;

import com.example.stocknote.dto.response.*;
import java.util.List;

public interface DashboardService {
    DashboardSummaryVO summary();
    List<MonthlyPnlVO> monthlyPnl(Integer year);
    List<PnlByInstrumentVO> pnlByInstrument();
    RecentVO recent(int limit);
}
