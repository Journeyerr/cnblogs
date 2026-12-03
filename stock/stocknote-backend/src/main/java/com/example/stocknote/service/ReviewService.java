package com.example.stocknote.service;

import com.example.stocknote.common.PageResult;
import com.example.stocknote.dto.request.ReviewQuery;
import com.example.stocknote.dto.request.ReviewSaveRequest;
import com.example.stocknote.dto.response.ReviewVO;
import com.example.stocknote.entity.Review;

import java.util.List;

public interface ReviewService extends IBaseService<Review> {

    PageResult<ReviewVO> page(ReviewQuery query);

    ReviewVO getById(Long id);

    List<ReviewVO> listByTradeId(Long tradeId);

    Long create(ReviewSaveRequest request);

    void update(Long id, ReviewSaveRequest request);

    void delete(Long id);
}
