package com.example.stocknote.service;

import com.example.stocknote.common.PageResult;
import com.example.stocknote.dto.request.TradeQuery;
import com.example.stocknote.dto.request.TradeSaveRequest;
import com.example.stocknote.dto.response.TradeVO;

public interface TradeService {
    PageResult<TradeVO> page(TradeQuery query);
    TradeVO getById(Long id);
    Long create(TradeSaveRequest request);
    void update(Long id, TradeSaveRequest request);
    void delete(Long id);
}
