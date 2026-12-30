package com.yaya.sync.client;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 京东联盟订单行查询：jd.union.open.order.row.query（type=3 按更新时间）。
 * 返回行级订单（拆单后每个 SKU 一行），subUnionId 原样带回用于归因。
 */
@Component
public class JdOrderClient {

    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final ZoneId ZONE = ZoneId.of("Asia/Shanghai");

    private final UnionHttpClient http;
    private final ObjectMapper mapper;
    private final String appKey;
    private final String secretKey;
    private final String gateway;

    public JdOrderClient(UnionHttpClient http,
                         ObjectMapper mapper,
                         @Value("${app.sync.jd.app-key:}") String appKey,
                         @Value("${app.sync.jd.secret-key:}") String secretKey,
                         @Value("${app.sync.jd.gateway:https://api.jd.com/routerjson}") String gateway) {
        this.http = http;
        this.mapper = mapper;
        this.appKey = appKey;
        this.secretKey = secretKey;
        this.gateway = gateway;
    }

    public boolean enabled() {
        return appKey != null && !appKey.isBlank() && secretKey != null && !secretKey.isBlank();
    }

    public OrderPage queryOrders(LocalDateTime start, LocalDateTime end, int pageIndex, int pageSize) {
        Map<String, Object> orderReq = new LinkedHashMap<>();
        orderReq.put("pageIndex", pageIndex);
        orderReq.put("pageSize", pageSize);
        orderReq.put("type", 3);
        orderReq.put("startTime", start.format(TIME));
        orderReq.put("endTime", end.format(TIME));

        Map<String, String> params = new LinkedHashMap<>();
        params.put("method", "jd.union.open.order.row.query");
        params.put("app_key", appKey);
        params.put("format", "json");
        params.put("v", "1.0");
        params.put("sign_method", "md5");
        params.put("timestamp", LocalDateTime.now(ZONE).format(TIME));
        params.put("param_json", writeJson(Map.of("orderReq", orderReq)));
        params.put("sign", UnionSigner.sign(secretKey, params));

        JsonNode result = parseResult(http.postForm(gateway, params));
        if (result.path("code").asInt() != 200) {
            throw new IllegalStateException("京东订单查询失败：" + result.path("message").asText("未知错误"));
        }
        List<RemoteOrder> orders = new ArrayList<>();
        for (JsonNode row : result.path("data")) {
            orders.add(toOrder(row));
        }
        return new OrderPage(orders, result.path("hasMore").asBoolean(false));
    }

    private RemoteOrder toOrder(JsonNode row) {
        // 行级唯一：订单号 + skuId（京东拆单后同一订单多行）
        String orderId = row.path("orderId").asText("");
        String skuId = row.path("skuId").asText("");
        String platformOrderId = skuId.isBlank() ? orderId : orderId + "-" + skuId;

        BigDecimal estimatePrice = row.path("estimateCosPrice").decimalValue();
        BigDecimal actualPrice = row.path("actualCosPrice").decimalValue();
        BigDecimal estimateFee = row.path("estimateFee").decimalValue();
        BigDecimal actualFee = row.path("actualFee").decimalValue();

        // validCode：16 已付款 / 17 已完成 / 18 已结算，其余视为无效
        int validCode = row.path("validCode").asInt(0);
        String status = switch (validCode) {
            case 16 -> "PENDING";
            case 17 -> "CONFIRMED";
            case 18 -> "SETTLED";
            default -> "INVALID";
        };
        LocalDateTime orderedAt = parseTime(row.path("orderTime").asText(null));
        LocalDateTime finishTime = parseTime(row.path("finishTime").asText(null));
        LocalDateTime modifyTime = parseTime(row.path("modifyTime").asText(null));
        return new RemoteOrder(platformOrderId,
                row.path("subUnionId").asText(null),
                row.path("skuName").asText(null),
                actualPrice.compareTo(BigDecimal.ZERO) > 0 ? actualPrice : estimatePrice,
                actualFee.compareTo(BigDecimal.ZERO) > 0 ? actualFee : estimateFee,
                status,
                orderedAt == null ? LocalDateTime.now(ZONE) : orderedAt,
                "PENDING".equals(status) || "INVALID".equals(status) ? null : finishTime,
                "SETTLED".equals(status) ? (modifyTime == null ? finishTime : modifyTime) : null);
    }

    private LocalDateTime parseTime(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return LocalDateTime.parse(value, TIME);
        } catch (java.time.format.DateTimeParseException e) {
            return null;
        }
    }

    private JsonNode parseResult(String body) {
        try {
            JsonNode root = mapper.readTree(body);
            if (root.has("error_response")) {
                JsonNode error = root.path("error_response");
                throw new IllegalStateException("京东网关错误：" + error.path("code").asText()
                        + " " + error.path("zh_desc").asText(""));
            }
            JsonNode result = root.path("jd_union_open_order_row_query_responce").path("result");
            return result.isTextual() ? mapper.readTree(result.asText()) : result;
        } catch (com.fasterxml.jackson.core.JsonProcessingException e) {
            throw new IllegalStateException("京东网关响应解析失败", e);
        }
    }

    private String writeJson(Object value) {
        try {
            return mapper.writeValueAsString(value);
        } catch (com.fasterxml.jackson.core.JsonProcessingException e) {
            throw new IllegalStateException("请求参数序列化失败", e);
        }
    }

    public record OrderPage(List<RemoteOrder> orders, boolean hasMore) {
    }
}