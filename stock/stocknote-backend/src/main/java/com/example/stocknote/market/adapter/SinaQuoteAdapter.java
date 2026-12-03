package com.example.stocknote.market.adapter;

import com.example.stocknote.market.HttpUtil;
import com.example.stocknote.market.KlinePoint;
import com.example.stocknote.market.MarketDataProvider;
import com.example.stocknote.market.Quote;
import com.example.stocknote.util.SymbolNormalizer;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.Charset;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Component
public class SinaQuoteAdapter implements MarketDataProvider {

    private static final Charset GBK = Charset.forName("GBK");
    private static final String URL = "https://hq.sinajs.cn/list=";

    @Override
    public Quote quote(String code) {
        String market = SymbolNormalizer.inferMarket(code);
        String prefix = "SH".equals(market) ? "sh" : "sz";
        try {
            String body = HttpUtil.get(URL + prefix + code,
                    Map.of("Referer", "https://finance.sina.com.cn"), GBK, 3000);
            int start = body.indexOf('"'), end = body.lastIndexOf('"');
            if (start < 0 || end <= start) return null;
            String[] a = body.substring(start + 1, end).split(",");
            if (a.length < 32) return null;
            BigDecimal price = new BigDecimal(a[3]);
            BigDecimal prev = new BigDecimal(a[2]);
            BigDecimal pct = prev.compareTo(BigDecimal.ZERO) == 0
                    ? BigDecimal.ZERO
                    : price.subtract(prev).multiply(BigDecimal.valueOf(100))
                        .divide(prev, 2, RoundingMode.HALF_UP);
            return new Quote(code, a[0], price, pct, Long.valueOf(a[8]),
                    LocalDateTime.now(), false);
        } catch (Exception e) {
            return null;
        }
    }

    @Override
    public List<KlinePoint> klines(String code, int limit) {
        throw new UnsupportedOperationException("sina adapter only supports quote");
    }

    @Override
    public String sourceName() { return "sina"; }
}
