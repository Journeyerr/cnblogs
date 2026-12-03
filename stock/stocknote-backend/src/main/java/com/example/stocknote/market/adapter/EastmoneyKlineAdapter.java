package com.example.stocknote.market.adapter;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.example.stocknote.market.*;
import com.example.stocknote.util.SymbolNormalizer;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Component
public class EastmoneyKlineAdapter implements MarketDataProvider {

    private static final String URL =
        "https://push2his.eastmoney.com/api/qt/stock/kline/get" +
        "?secid=%s&klt=101&fqt=1&lmt=%d&fields1=f1,f2,f3&fields2=f51,f52,f53,f54,f55,f56,f57,f58";

    private final ObjectMapper objectMapper;

    public EastmoneyKlineAdapter(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Override
    public Quote quote(String code) { return null; }

    @Override
    public List<KlinePoint> klines(String code, int limit) {
        String secid = ("SH".equals(SymbolNormalizer.inferMarket(code)) ? "1." : "0.") + code;
        try {
            String body = HttpUtil.get(String.format(URL, secid, limit),
                    Map.of("Referer", "https://quote.eastmoney.com/"),
                    StandardCharsets.UTF_8, 3000);
            JsonNode root = objectMapper.readTree(body);
            JsonNode klines = root.path("data").path("klines");
            if (!klines.isArray()) return List.of();
            List<KlinePoint> result = new ArrayList<>();
            for (JsonNode node : klines) {
                String[] a = node.asText().split(",");
                KlinePoint p = new KlinePoint();
                p.setDate(LocalDate.parse(a[0]));
                p.setOpen(new BigDecimal(a[1]));
                p.setClose(new BigDecimal(a[2]));
                p.setHigh(new BigDecimal(a[3]));
                p.setLow(new BigDecimal(a[4]));
                p.setVolume(Long.valueOf(a[5]));
                result.add(p);
            }
            return result;
        } catch (Exception e) {
            return List.of();
        }
    }

    @Override
    public String sourceName() { return "eastmoney"; }
}
