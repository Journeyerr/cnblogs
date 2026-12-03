package com.example.stocknote.controller;

import com.example.stocknote.common.PageResult;
import com.example.stocknote.common.R;
import com.example.stocknote.dto.request.TradeQuery;
import com.example.stocknote.dto.request.TradeSaveRequest;
import com.example.stocknote.common.BusinessException;
import com.example.stocknote.common.ResultCode;
import com.example.stocknote.dto.response.ReviewVO;
import com.example.stocknote.dto.response.TradeOcrResult;
import com.example.stocknote.dto.response.TradeVO;
import com.example.stocknote.service.DeepSeekService;
import com.example.stocknote.service.ReviewService;
import com.example.stocknote.service.TradeService;
import java.util.Map;
import javax.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/trades")
public class TradeController {

    private final TradeService tradeService;
    private final ReviewService reviewService;
    private final DeepSeekService deepSeekService;

    public TradeController(TradeService tradeService, ReviewService reviewService,
                           DeepSeekService deepSeekService) {
        this.tradeService = tradeService;
        this.reviewService = reviewService;
        this.deepSeekService = deepSeekService;
    }

    @GetMapping
    public R<PageResult<TradeVO>> page(@Valid TradeQuery query) {
        return R.ok(tradeService.page(query));
    }

    @GetMapping("/{id}")
    public R<TradeVO> get(@PathVariable Long id) {
        return R.ok(tradeService.getById(id));
    }

    @PostMapping
    public R<Long> create(@Valid @RequestBody TradeSaveRequest request) {
        return R.ok(tradeService.create(request));
    }

    @PutMapping("/{id}")
    public R<Void> update(@PathVariable Long id,
                          @Valid @RequestBody TradeSaveRequest request) {
        tradeService.update(id, request);
        return R.ok();
    }

    @DeleteMapping("/{id}")
    public R<Void> delete(@PathVariable Long id) {
        tradeService.delete(id);
        return R.ok();
    }

    @GetMapping("/{id}/reviews")
    public R<List<ReviewVO>> reviews(@PathVariable Long id) {
        return R.ok(reviewService.listByTradeId(id));
    }

    @PostMapping("/recognize")
    public R<TradeOcrResult> recognize(@RequestBody Map<String, String> body) {
        String imageUrl = body.get("imageUrl");
        if (imageUrl == null || imageUrl.isBlank()) {
            throw new BusinessException(ResultCode.INVALID_BUSINESS, "请先上传截图");
        }
        TradeOcrResult result = deepSeekService.recognizeTradeImage(imageUrl);
        if (result == null) {
            throw new BusinessException(ResultCode.INVALID_BUSINESS, "识别失败，请检查图片或稍后重试");
        }
        return R.ok(result);
    }
}
