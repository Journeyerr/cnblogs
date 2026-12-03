package com.example.stocknote.controller;

import com.example.stocknote.common.R;
import com.example.stocknote.dto.request.WatchlistAddRequest;
import com.example.stocknote.dto.response.WatchlistItemVO;
import com.example.stocknote.service.WatchlistService;
import javax.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/watchlist")
public class WatchlistController {

    private final WatchlistService watchlistService;

    public WatchlistController(WatchlistService watchlistService) {
        this.watchlistService = watchlistService;
    }

    @GetMapping
    public R<List<WatchlistItemVO>> list() { return R.ok(watchlistService.list()); }

    @PostMapping
    public R<Void> add(@Valid @RequestBody WatchlistAddRequest request) {
        watchlistService.add(request.getInstrumentCode());
        return R.ok();
    }

    @DeleteMapping("/{id}")
    public R<Void> remove(@PathVariable Long id) {
        watchlistService.remove(id);
        return R.ok();
    }
}
