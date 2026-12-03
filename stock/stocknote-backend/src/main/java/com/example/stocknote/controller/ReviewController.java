package com.example.stocknote.controller;

import com.example.stocknote.common.PageResult;
import com.example.stocknote.common.R;
import com.example.stocknote.dto.request.ReviewQuery;
import com.example.stocknote.dto.request.ReviewSaveRequest;
import com.example.stocknote.dto.response.ReviewVO;
import com.example.stocknote.service.ReviewService;
import javax.validation.Valid;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/reviews")
public class ReviewController {

    private final ReviewService reviewService;

    public ReviewController(ReviewService reviewService) {
        this.reviewService = reviewService;
    }

    @GetMapping
    public R<PageResult<ReviewVO>> page(@Valid ReviewQuery query) {
        return R.ok(reviewService.page(query));
    }

    @GetMapping("/{id}")
    public R<ReviewVO> get(@PathVariable Long id) {
        return R.ok(reviewService.getById(id));
    }

    @PostMapping
    public R<Long> create(@Valid @RequestBody ReviewSaveRequest request) {
        return R.ok(reviewService.create(request));
    }

    @PutMapping("/{id}")
    public R<Void> update(@PathVariable Long id,
                          @Valid @RequestBody ReviewSaveRequest request) {
        reviewService.update(id, request);
        return R.ok();
    }

    @DeleteMapping("/{id}")
    public R<Void> delete(@PathVariable Long id) {
        reviewService.delete(id);
        return R.ok();
    }
}
