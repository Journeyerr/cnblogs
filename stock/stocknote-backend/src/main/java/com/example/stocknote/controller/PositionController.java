package com.example.stocknote.controller;

import com.example.stocknote.common.R;
import com.example.stocknote.dto.request.PositionClearRequest;
import com.example.stocknote.dto.response.PositionVO;
import com.example.stocknote.service.PositionService;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;
import java.util.List;

@RestController
@RequestMapping("/api/positions")
public class PositionController {

    private final PositionService positionService;

    public PositionController(PositionService positionService) {
        this.positionService = positionService;
    }

    @GetMapping
    public R<List<PositionVO>> list() {
        return R.ok(positionService.list());
    }

    @PostMapping("/{instrumentId}/clear")
    public R<Long> clear(@PathVariable Long instrumentId,
                         @Valid @RequestBody PositionClearRequest request) {
        return R.ok(positionService.clear(instrumentId, request));
    }
}
