package com.example.stocknote.market;

import java.util.List;

public interface MarketDataProvider {
    Quote quote(String code);
    List<KlinePoint> klines(String code, int limit);
    String sourceName();
}
