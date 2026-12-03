package com.example.stocknote.service.impl;

import com.example.stocknote.config.AppProperties;
import com.example.stocknote.dto.response.AiReviewResult;
import com.example.stocknote.dto.response.TradeOcrResult;
import com.example.stocknote.service.DeepSeekService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.*;

@Service
public class DeepSeekServiceImpl implements DeepSeekService {

    private static final Logger log = LoggerFactory.getLogger(DeepSeekServiceImpl.class);
    private static final ObjectMapper MAPPER = new ObjectMapper();

    private final AppProperties props;
    private final RestTemplate restTemplate;

    public DeepSeekServiceImpl(AppProperties props, RestTemplate restTemplate) {
        this.props = props;
        this.restTemplate = restTemplate;
    }

    @Override
    public AiReviewResult summarizeReview(String title, String content, String improvement,
                                          Integer emotionScore, Integer executionScore,
                                          List<String> imageUrls) {
        String apiKey = props.getDeepseekApiKey();
        if (apiKey == null || apiKey.isBlank()) return null;

        int imageCount = imageUrls == null ? 0 : (int) imageUrls.stream().filter(u -> u != null && !u.isBlank()).count();
        String prompt = buildPrompt(title, content, improvement, emotionScore, executionScore, imageCount);

        try {
            List<Object> contentBlocks = new ArrayList<>();
            Map<String, Object> textBlock = new LinkedHashMap<>();
            textBlock.put("type", "text");
            textBlock.put("text", prompt);
            contentBlocks.add(textBlock);

            if (imageUrls != null) {
                for (String url : imageUrls) {
                    if (url == null || url.isBlank()) continue;
                    Map<String, Object> imageUrlObj = new LinkedHashMap<>();
                    imageUrlObj.put("url", url);
                    imageUrlObj.put("detail", "low");
                    Map<String, Object> imageBlock = new LinkedHashMap<>();
                    imageBlock.put("type", "image_url");
                    imageBlock.put("image_url", imageUrlObj);
                    contentBlocks.add(imageBlock);
                }
            }

            Map<String, Object> userMessage = new LinkedHashMap<>();
            userMessage.put("role", "user");
            userMessage.put("content", contentBlocks);

            Map<String, Object> body = new LinkedHashMap<>();
            body.put("model", props.getDeepseekModel());
            body.put("messages", List.of(userMessage));
            body.put("temperature", 0.2);
            body.put("max_tokens", 2000);
            Map<String, Object> thinking = new LinkedHashMap<>();
            thinking.put("type", "disabled");
            body.put("thinking", thinking);

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.setBearerAuth(apiKey);

            String url = props.getDeepseekBaseUrl().replaceAll("/$", "") + "/chat/completions";
            ResponseEntity<String> resp = restTemplate.postForEntity(
                    url, new HttpEntity<>(MAPPER.writeValueAsString(body), headers), String.class);

            if (!resp.getStatusCode().is2xxSuccessful() || resp.getBody() == null) {
                log.warn("DeepSeek 返回异常状态: {}", resp.getStatusCode());
                return null;
            }
            JsonNode root = MAPPER.readTree(resp.getBody());
            JsonNode message = root.path("choices").path(0).path("message");
            JsonNode text = message.path("content");
            String raw = null;
            if (!text.isMissingNode() && !text.isNull() && !text.asText().isBlank()) {
                raw = text.asText();
            } else {
                JsonNode reasoning = message.path("reasoning_content");
                if (!reasoning.isMissingNode() && !reasoning.isNull() && !reasoning.asText().isBlank()) {
                    log.warn("DeepSeek 返回 content 为空，使用 reasoning_content 兜底");
                    raw = reasoning.asText();
                }
            }
            if (raw == null || raw.isBlank()) {
                log.warn("DeepSeek 返回内容为空，响应: {}", resp.getBody());
                return null;
            }
            return parseResult(raw, imageCount > 0);
        } catch (Exception e) {
            log.warn("DeepSeek 总结失败: {}", e.getMessage());
            return null;
        }
    }

    @Override
    public TradeOcrResult recognizeTradeImage(String imageUrl) {
        if (imageUrl == null || imageUrl.isBlank()) return null;
        String prompt = "你是一个交易截图识别助手。请仔细识别图片中的交易记录，只输出一个 JSON 对象，不要输出任何解释文字或 Markdown 代码块。\n"
                + "JSON 格式：{\"direction\":\"BUY\",\"rawDirection\":\"买入\",\"tradeTime\":\"2026-12-01T15:00:00\",\"price\":19.7,\"quantity\":600,\"amount\":11820.00,\"fee\":5.12,\"instrumentCode\":null,\"instrumentName\":null,\"note\":\"\"}\n"
                + "字段要求：\n"
                + "1. direction：买入/建仓/加仓/申购 => BUY，卖出/清仓/减仓/赎回 => SELL；\n"
                + "2. rawDirection：图片上显示的原始文字；\n"
                + "3. tradeTime：成交时间，格式 yyyy-MM-ddTHH:mm:ss；图片上没写年份时按当前年份补全；\n"
                + "4. price：成交价格，纯数字；quantity：成交数量（股），纯整数；amount：成交金额，纯数字；fee：费用，纯数字；\n"
                + "5. instrumentCode：6 位股票代码，图片上没有就填 null；instrumentName：股票名称，没有就填 null；\n"
                + "6. note：如果图片上还有无法归类的关键信息（如订单号），简短写在这里，否则空字符串；\n"
                + "7. 如果图片中有多笔交易，只取最上面那一笔。\n"
                + "注意：只输出识别到的准确数字，不要猜测；识别不到的字段填 null。";
        try {
            List<Object> contentBlocks = new ArrayList<>();
            Map<String, Object> textBlock = new LinkedHashMap<>();
            textBlock.put("type", "text");
            textBlock.put("text", prompt);
            contentBlocks.add(textBlock);
            Map<String, Object> imageUrlObj = new LinkedHashMap<>();
            imageUrlObj.put("url", imageUrl);
            imageUrlObj.put("detail", "high");
            Map<String, Object> imageBlock = new LinkedHashMap<>();
            imageBlock.put("type", "image_url");
            imageBlock.put("image_url", imageUrlObj);
            contentBlocks.add(imageBlock);

            Map<String, Object> userMessage = new LinkedHashMap<>();
            userMessage.put("role", "user");
            userMessage.put("content", contentBlocks);
            Map<String, Object> body = new LinkedHashMap<>();
            body.put("model", props.getDeepseekModel());
            body.put("messages", List.of(userMessage));
            body.put("temperature", 0.1);
            body.put("max_tokens", 1000);
            Map<String, Object> thinking = new LinkedHashMap<>();
            thinking.put("type", "disabled");
            body.put("thinking", thinking);

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.setBearerAuth(props.getDeepseekApiKey());
            String url = props.getDeepseekBaseUrl().replaceAll("/$", "") + "/chat/completions";
            ResponseEntity<String> resp = restTemplate.postForEntity(
                    url, new HttpEntity<>(MAPPER.writeValueAsString(body), headers), String.class);
            if (!resp.getStatusCode().is2xxSuccessful() || resp.getBody() == null) {
                log.warn("DeepSeek OCR 返回异常状态: {}", resp.getStatusCode());
                return null;
            }
            JsonNode root = MAPPER.readTree(resp.getBody());
            JsonNode msg = root.path("choices").path(0).path("message");
            String raw = msg.path("content").asText(null);
            if (raw == null || raw.isBlank()) raw = msg.path("reasoning_content").asText(null);
            if (raw == null || raw.isBlank()) {
                log.warn("DeepSeek OCR 返回内容为空: {}", resp.getBody());
                return null;
            }
            return parseTradeOcr(raw);
        } catch (Exception e) {
            log.warn("DeepSeek OCR 失败: {}", e.getMessage());
            return null;
        }
    }

    private TradeOcrResult parseTradeOcr(String raw) {
        try {
            String json = raw.trim();
            int start = json.indexOf('{'), end = json.lastIndexOf('}');
            if (start < 0 || end <= start) return null;
            JsonNode node = MAPPER.readTree(json.substring(start, end + 1));
            TradeOcrResult r = new TradeOcrResult();
            JsonNode direction = field(node, "direction");
            if (direction != null) {
                String d = direction.asText().toUpperCase();
                if (d.contains("SELL")) r.setDirection("SELL");
                else if (d.contains("BUY")) r.setDirection("BUY");
            }
            JsonNode rawDirection = field(node, "rawDirection", "directionText");
            if (rawDirection != null) r.setRawDirection(rawDirection.asText());
            JsonNode time = field(node, "tradeTime", "time");
            if (time != null) r.setTradeTime(time.asText());
            JsonNode price = field(node, "price");
            if (price != null && price.isNumber()) r.setPrice(price.decimalValue());
            JsonNode qty = field(node, "quantity", "shares");
            if (qty != null && qty.isNumber()) r.setQuantity(qty.asInt());
            JsonNode amount = field(node, "amount");
            if (amount != null && amount.isNumber()) r.setAmount(amount.decimalValue());
            JsonNode fee = field(node, "fee");
            if (fee != null && fee.isNumber()) r.setFee(fee.decimalValue());
            JsonNode code = field(node, "instrumentCode", "code");
            if (code != null && !code.isNull()) r.setInstrumentCode(code.asText());
            JsonNode name = field(node, "instrumentName", "name");
            if (name != null && !name.isNull()) r.setInstrumentName(name.asText());
            JsonNode note = field(node, "note");
            if (note != null && !note.isNull()) r.setNote(note.asText());
            return r;
        } catch (Exception e) {
            log.warn("解析 DeepSeek OCR 结果失败: {}", e.getMessage());
            return null;
        }
    }

    private AiReviewResult parseResult(String raw, boolean hasImages) {
        try {
            String json = raw.trim();
            int start = json.indexOf('{');
            int end = json.lastIndexOf('}');
            if (start >= 0 && end > start) {
                JsonNode node = MAPPER.readTree(json.substring(start, end + 1));
                AiReviewResult r = new AiReviewResult();
                JsonNode summary = field(node, "summary", "aiSummary", "总结");
                if (summary != null && !summary.asText().isBlank()) r.setSummary(summary.asText());
                JsonNode rating = field(node, "tradeRating", "rating", "score", "评分");
                if (hasImages && rating != null) {
                    int v = rating.asInt();
                    if (v >= 1 && v <= 5) r.setTradeRating(v);
                }
                JsonNode comment = field(node, "tradeComment", "comment", "评价");
                if (comment != null && !comment.asText().isBlank()) r.setTradeComment(comment.asText());
                if (r.getSummary() != null || r.getTradeComment() != null) return r;
            }
        } catch (Exception e) {
            log.warn("解析 DeepSeek JSON 结果失败，改用纯文本: {}", e.getMessage());
        }
        return AiReviewResult.of(raw);
    }

    private JsonNode field(JsonNode node, String... names) {
        for (String n : names) {
            JsonNode v = node.get(n);
            if (v != null && !v.isNull()) return v;
        }
        return null;
    }

    private String buildPrompt(String title, String content, String improvement,
                               Integer emotionScore, Integer executionScore, int imageCount) {
        StringBuilder sb = new StringBuilder();
        sb.append("你是一位专业的A股交易复盘分析师。请分析下面的复盘记录，只输出一个 JSON 对象，不要输出任何解释文字或 Markdown 代码块。\n");
        sb.append("JSON 格式：{\"summary\":\"...\",\"tradeRating\":数字,\"tradeComment\":\"...\"}\n");
        sb.append("字段要求：\n");
        sb.append("1. summary：精简的复盘要点，用「• 」开头分成 3-5 条短句，每条不超过 30 字，突出核心结论、关键问题和可执行的改进，不写长段落；\n");
        sb.append("2. tradeRating：仅当提供了图片时填写，1-5 的整数，评价本次交易决策与执行质量；没有图片时填 null；\n");
        sb.append("3. tradeComment：仅当提供了图片时填写，先用一句话说明从图片识别到的关键交易信息（股票、买卖方向、价格、数量、盈亏等），再用一句话给出交易评价；没有图片时填空字符串。\n\n");
        if (imageCount > 0) sb.append("注意：本次附有 ").append(imageCount).append(" 张图片，请仔细识别图中文字和数据，并纳入评分与评价。\n\n");
        sb.append("--- 复盘信息 ---\n");
        sb.append("标题：").append(title == null ? "-" : title).append("\n");
        sb.append("正文：").append(content == null ? "-" : content).append("\n");
        sb.append("改进计划：").append(improvement == null ? "-" : improvement).append("\n");
        sb.append("情绪评分：").append(emotionScore == null ? "-" : emotionScore).append("/5\n");
        sb.append("执行评分：").append(executionScore == null ? "-" : executionScore).append("/5\n");
        return sb.toString();
    }
}
