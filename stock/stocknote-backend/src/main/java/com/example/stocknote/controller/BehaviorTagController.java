package com.example.stocknote.controller;

import com.example.stocknote.common.R;
import com.example.stocknote.dto.response.BehaviorTagVO;
import com.example.stocknote.service.BehaviorTagService;
import org.springframework.web.bind.annotation.*;
import com.example.stocknote.service.TradeBehaviorService;

import java.util.List;

@RestController
@RequestMapping("/api/behavior-tags")
public class BehaviorTagController {

    private final BehaviorTagService behaviorTagService;
    private final TradeBehaviorService tradeBehaviorService;

    public BehaviorTagController(BehaviorTagService behaviorTagService,
                                 TradeBehaviorService tradeBehaviorService) {
        this.behaviorTagService = behaviorTagService;
        this.tradeBehaviorService = tradeBehaviorService;
    }

    @GetMapping
    public R<List<BehaviorTagVO>> list(@RequestParam(required = false) String direction) {
        return R.ok(behaviorTagService.list(direction));
    }

    @PostMapping("/records/{id}/confirm")
    public R<Void> confirm(@PathVariable Long id) {
        tradeBehaviorService.confirm(id, true);
        return R.ok();
    }

    @PostMapping("/records/{id}/ignore")
    public R<Void> ignore(@PathVariable Long id) {
        tradeBehaviorService.confirm(id, false);
        return R.ok();
    }
}
