package com.example.stocknote.controller;

import com.example.stocknote.common.BusinessException;
import com.example.stocknote.common.R;
import com.example.stocknote.common.ResultCode;
import com.example.stocknote.dto.response.InstrumentVO;
import com.example.stocknote.dto.response.KlineVO;
import com.example.stocknote.service.InstrumentService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/instruments")
public class InstrumentController {

    private final InstrumentService instrumentService;

    public InstrumentController(InstrumentService instrumentService) {
        this.instrumentService = instrumentService;
    }

    @GetMapping("/search")
    public R<List<InstrumentVO>> search(@RequestParam String q,
                                        @RequestParam(defaultValue = "20") int limit) {
        if (limit < 1 || limit > 50) {
            throw new BusinessException(ResultCode.VALIDATION_ERROR, "limit 需在 1-50 之间");
        }
        return R.ok(instrumentService.search(q, limit));
    }

    @GetMapping("/{code}")
    public R<InstrumentVO> detail(@PathVariable String code) {
        return R.ok(instrumentService.detail(code));
    }

    @GetMapping("/{code}/klines")
    public R<KlineVO> klines(@PathVariable String code,
                             @RequestParam(defaultValue = "day") String period,
                             @RequestParam(defaultValue = "120") int limit) {
        if (!"day".equals(period)) {
            throw new BusinessException(ResultCode.VALIDATION_ERROR, "目前仅支持 period=day");
        }
        if (limit < 1 || limit > 250) {
            throw new BusinessException(ResultCode.VALIDATION_ERROR, "limit 需在 1-250 之间");
        }
        return R.ok(instrumentService.klines(code, limit));
    }
}
