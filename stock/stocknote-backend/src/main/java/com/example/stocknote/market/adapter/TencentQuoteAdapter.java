package com.example.stocknote.market.adapter;

import com.example.stocknote.market.*;
import com.example.stocknote.util.SymbolNormalizer;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.nio.charset.Charset;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Component
public class TencentQuoteAdapter implements MarketDataProvider {

    private static final Charset GBK = Charset.forName("GBK");
    private static final String URL = "https://qt.gtimg.cn/q=";

    @Override
    public Quote quote(String code) {
        String prefix = "SH".equals(SymbolNormalizer.inferMarket(code)) ? "sh" : "sz";
        try {
            String body = HttpUtil.get(URL + prefix + code, Map.of(), GBK, 3000);
            int start = body.indexOf('"'), end = body.lastIndexOf('"');
            if (start < 0 || end <= start) return null;
            String[] a = body.substring(start + 1, end).split("~");
            if (a.length < 33) return null;
            BigDecimal price = new BigDecimal(a[3]);
            BigDecimal prev = new BigDecimal(a[4]);
            BigDecimal pct = new BigDecimal(a[32]);
            long volume = (long) (Double.parseDouble(a[6]) * 100);
            return new Quote(code, a[1], price, pct, volume, LocalDateTime.now(), false);
        } catch (Exception e) {
            return null;
        }
    }

    @Override
    public List<KlinePoint> klines(String code, int limit) {
        throw new UnsupportedOperationException("tencent adapter only supports quote");
    }

    @Override
    public String sourceName() { return "tencent"; }
}
