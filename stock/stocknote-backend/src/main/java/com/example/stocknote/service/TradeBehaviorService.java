package com.example.stocknote.service;

import com.example.stocknote.entity.Trade;

import java.util.List;

public interface TradeBehaviorService {

    void apply(Trade trade, List<Long> tagIds);

    void recalc(Long tradeId);

    void confirm(Long tagRecordId, boolean confirm);

    void removeAll(Long tradeId);
}
