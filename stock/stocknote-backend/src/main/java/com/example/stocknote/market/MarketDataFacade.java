package com.example.stocknote.market;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.stocknote.entity.Instrument;
import com.example.stocknote.entity.QuoteCache;
import com.example.stocknote.mapper.InstrumentMapper;
import com.example.stocknote.mapper.QuoteCacheMapper;
import com.example.stocknote.market.adapter.EastmoneyKlineAdapter;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Semaphore;

@Service
public class MarketDataFacade {

    private static class Cached<T> {
        private final T value;
        private final LocalDateTime fetchedAt;
        private final boolean stale;

        Cached(T value, LocalDateTime fetchedAt, boolean stale) {
            this.value = value;
            this.fetchedAt = fetchedAt;
            this.stale = stale;
        }

        T value() { return value; }
        LocalDateTime fetchedAt() { return fetchedAt; }
        boolean stale() { return stale; }
    }

    private final List<MarketDataProvider> quoteProviders;
    private final EastmoneyKlineAdapter klineAdapter;
    private final QuoteCacheMapper quoteCacheMapper;
    private final InstrumentMapper instrumentMapper;
    private final ObjectMapper objectMapper;

    private final Cache<String, Cached<Quote>> quoteCache = Caffeine.newBuilder()
            .expireAfterWrite(Duration.ofSeconds(30)).maximumSize(2000).build();
    private final Cache<String, Cached<List<KlinePoint>>> klineCache = Caffeine.newBuilder()
            .expireAfterWrite(Duration.ofMinutes(30)).maximumSize(500).build();
    private final Semaphore permits = new Semaphore(5);

    public MarketDataFacade(List<MarketDataProvider> quoteProviders,
                            EastmoneyKlineAdapter klineAdapter,
                            QuoteCacheMapper quoteCacheMapper,
                            InstrumentMapper instrumentMapper,
                            ObjectMapper objectMapper) {
        this.quoteProviders = quoteProviders;
        this.klineAdapter = klineAdapter;
        this.quoteCacheMapper = quoteCacheMapper;
        this.instrumentMapper = instrumentMapper;
        this.objectMapper = objectMapper;
    }

    public Quote quote(String code) {
        Cached<Quote> hit = quoteCache.getIfPresent("q:" + code);
        if (hit != null) return hit.value();

        Quote fresh = null;
        String source = "fallback";
        if (permits.tryAcquire()) {
            try {
                for (MarketDataProvider p : quoteProviders) {
                    if ("eastmoney".equals(p.sourceName())) continue;
                    Quote q = p.quote(code);
                    if (q != null && q.getPrice() != null && q.getPrice().compareTo(BigDecimal.ZERO) > 0) {
                        fresh = q;
                        source = p.sourceName();
                        break;
                    }
                }
            } finally {
                permits.release();
            }
        }

        if (fresh != null) {
            enrichName(fresh);
            saveDb("q:" + code, fresh, source, 60);
            quoteCache.put("q:" + code, new Cached<>(fresh, LocalDateTime.now(), false));
            return fresh;
        }

        Quote stale = loadStaleQuote(code);
        quoteCache.put("q:" + code, new Cached<>(stale, LocalDateTime.now(), true));
        return stale;
    }

    public List<KlinePoint> klines(String code, int limit) {
        String key = "k:" + code + ":" + limit;
        Cached<List<KlinePoint>> hit = klineCache.getIfPresent(key);
        if (hit != null) return hit.value();

        List<KlinePoint> fresh = List.of();
        if (permits.tryAcquire()) {
            try {
                fresh = klineAdapter.klines(code, limit);
            } finally {
                permits.release();
            }
        }
        if (!fresh.isEmpty()) {
            computeMa(fresh);
            saveDb(key, fresh, "eastmoney", 1800);
            klineCache.put(key, new Cached<>(fresh, LocalDateTime.now(), false));
            return fresh;
        }

        List<KlinePoint> stale = loadStaleKlines(key);
        computeMa(stale);
        klineCache.put(key, new Cached<>(stale, LocalDateTime.now(), true));
        return stale;
    }

    private void computeMa(List<KlinePoint> points) {
        BigDecimal s5 = BigDecimal.ZERO, s10 = BigDecimal.ZERO, s20 = BigDecimal.ZERO;
        for (int i = 0; i < points.size(); i++) {
            BigDecimal close = points.get(i).getClose();
            s5 = s5.add(close);
            s10 = s10.add(close);
            s20 = s20.add(close);
            if (i >= 5)  s5  = s5.subtract(points.get(i - 5).getClose());
            if (i >= 10) s10 = s10.subtract(points.get(i - 10).getClose());
            if (i >= 20) s20 = s20.subtract(points.get(i - 20).getClose());
            points.get(i).setMa5(scale(s5, Math.min(i + 1, 5)));
            points.get(i).setMa10(scale(s10, Math.min(i + 1, 10)));
            points.get(i).setMa20(i >= 19 ? scale(s20, 20) : null);
        }
    }

    private BigDecimal scale(BigDecimal v, int n) {
        return n == 0 ? null : v.divide(BigDecimal.valueOf(n), 4, RoundingMode.HALF_UP);
    }

    private void enrichName(Quote quote) {
        Instrument ins = instrumentMapper.selectOne(new LambdaQueryWrapper<Instrument>()
                .eq(Instrument::getCode, quote.getCode()));
        if (ins != null && quote.getName() != null && !quote.getName().equals(ins.getName())) {
            ins.setName(quote.getName());
            instrumentMapper.updateById(ins);
        }
    }

    private void saveDb(String key, Object value, String source, int ttlSeconds) {
        try {
            QuoteCache row = new QuoteCache();
            row.setCacheKey(key);
            row.setPayloadJson(objectMapper.writeValueAsString(value));
            row.setSource(source);
            row.setFetchedAt(LocalDateTime.now());
            row.setExpiresAt(LocalDateTime.now().plusSeconds(ttlSeconds));
            quoteCacheMapper.insertOrUpdate(row);
        } catch (Exception ignored) {
        }
    }

    private Quote loadStaleQuote(String code) {
        try {
            QuoteCache row = quoteCacheMapper.selectById("q:" + code);
            if (row == null) return new Quote(code, code, null, null, null, LocalDateTime.now(), true);
            Quote q = objectMapper.readValue(row.getPayloadJson(), Quote.class);
            q.setStale(true);
            return q;
        } catch (Exception e) {
            return new Quote(code, code, null, null, null, LocalDateTime.now(), true);
        }
    }

    private List<KlinePoint> loadStaleKlines(String key) {
        try {
            QuoteCache row = quoteCacheMapper.selectById(key);
            if (row == null) return new ArrayList<>();
            return objectMapper.readValue(row.getPayloadJson(),
                    new TypeReference<List<KlinePoint>>() {});
        } catch (Exception e) {
            return new ArrayList<>();
        }
    }
}
