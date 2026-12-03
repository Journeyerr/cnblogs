package com.example.stocknote.market.adapter;

import com.example.stocknote.market.HttpUtil;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Component
public class EastmoneySymbolSearchAdapter {

    private static final Logger log = LoggerFactory.getLogger(EastmoneySymbolSearchAdapter.class);

    private static final String URL =
            "https://searchapi.eastmoney.com/api/suggest/get" +
            "?input=%s&type=14&token=D43BF722C8E33BDC906FB84D85E326E8&count=%d";

    private final ObjectMapper objectMapper;

    public EastmoneySymbolSearchAdapter(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public List<SymbolHit> search(String keyword, int limit) {
        List<SymbolHit> result = new ArrayList<>();
        if (keyword == null || keyword.isBlank()) return result;
        try {
            String url = String.format(URL,
                    URLEncoder.encode(keyword.trim(), StandardCharsets.UTF_8.name()), limit);
            Map<String, String> headers = new HashMap<>();
            headers.put("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 Chrome/120.0 Safari/537.36");
            headers.put("Accept", "application/json, text/plain, */*");
            headers.put("Referer", "https://www.eastmoney.com/");
            String body = HttpUtil.get(url, headers, StandardCharsets.UTF_8, 5000);
            JsonNode data = objectMapper.readTree(body).path("QuotationCodeTable").path("Data");
            if (!data.isArray()) {
                log.warn("东方财富搜索返回格式异常, keyword={}, body={}", keyword, body.substring(0, Math.min(300, body.length())));
                return result;
            }
            for (JsonNode node : data) {
                String code = node.path("Code").asText();
                String name = node.path("Name").asText();
                if (!code.matches("\\d{6}") || name.isBlank()) continue;
                result.add(new SymbolHit(code, name, node.path("PinYin").asText()));
                if (result.size() >= limit) break;
            }
            log.debug("东方财富搜索 keyword={} 命中 {} 条", keyword, result.size());
        } catch (Exception e) {
            log.warn("东方财富标的搜索失败, keyword={}: {}", keyword, e.getMessage());
        }
        return result;
    }

    public static class SymbolHit {
        private final String code;
        private final String name;
        private final String pinyin;

        public SymbolHit(String code, String name, String pinyin) {
            this.code = code;
            this.name = name;
            this.pinyin = pinyin;
        }

        public String getCode() { return code; }
        public String getName() { return name; }
        public String getPinyin() { return pinyin; }
    }
}
