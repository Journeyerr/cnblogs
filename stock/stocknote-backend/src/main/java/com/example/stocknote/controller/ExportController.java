package com.example.stocknote.controller;

import com.example.stocknote.dto.request.ReviewQuery;
import com.example.stocknote.dto.request.TradeQuery;
import com.example.stocknote.dto.response.ReviewVO;
import com.example.stocknote.dto.response.TradeVO;
import com.example.stocknote.service.ReviewService;
import com.example.stocknote.service.TradeService;
import com.example.stocknote.util.CsvWriter;
import javax.servlet.http.HttpServletResponse;
import javax.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

@RestController
@RequestMapping("/api/export")
public class ExportController {

    private final TradeService tradeService;
    private final ReviewService reviewService;

    public ExportController(TradeService tradeService, ReviewService reviewService) {
        this.tradeService = tradeService;
        this.reviewService = reviewService;
    }

    @GetMapping("/trades.csv")
    public void trades(@Valid TradeQuery query, HttpServletResponse response) throws IOException {
        query.setPage(1);
        query.setSize(10000);
        List<String[]> rows = new ArrayList<>();
        for (TradeVO t : tradeService.page(query).getRecords()) {
            rows.add(new String[]{
                    str(t.getId()), str(t.getTradeTime()), str(t.getInstrumentCode()), str(t.getInstrumentName()),
                    str(t.getDirection()), str(t.getPrice()), str(t.getQuantity()), str(t.getFee()),
                    str(t.getRealizedPnl()), str(t.getCostBasisAfter()), str(t.getQuantityAfter()),
                    str(t.getHasStopLoss()), str(t.getHasTarget()), str(t.getHasPositionPlan()),
                    str(t.getPlanScore()), str(t.getDisciplineScore()), str(t.getEmotionScore()),
                    str(t.getConsistencyScore()), str(t.getProcessScore()), str(t.getResultScore()), str(t.getNote())
            });
        }
        CsvWriter.write(response, "trades.csv",
                new String[]{"id", "成交时间", "代码", "名称", "方向", "价格", "数量", "手续费",
                        "已实现盈亏", "持仓均价", "成交后持仓", "有止损位", "有目标位", "有仓位计划",
                        "计划分", "纪律分", "情绪分", "一致性分", "过程总分", "结果分", "备注"}, rows);
    }

    @GetMapping("/reviews.csv")
    public void reviews(@Valid ReviewQuery query, HttpServletResponse response) throws IOException {
        query.setPage(1);
        query.setSize(10000);
        List<String[]> rows = new ArrayList<>();
        for (ReviewVO r : reviewService.page(query).getRecords()) {
            rows.add(new String[]{
                    str(r.getId()), str(r.getReviewDate()), str(r.getTitle()),
                    str(r.getContent()), str(r.getImprovement()),
                    str(r.getEmotionScore()), str(r.getExecutionScore())
            });
        }
        CsvWriter.write(response, "reviews.csv",
                new String[]{"id", "日期", "标题", "正文", "改进计划",
                        "情绪评分", "执行评分"}, rows);
    }

    private static String str(Object o) { return o == null ? "" : o.toString(); }
}
