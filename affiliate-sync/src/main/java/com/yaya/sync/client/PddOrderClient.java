package com.yaya.sync.client;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 多多进宝订单增量查询：pdd.ddk.order.list.increment.get（按更新时间）。
 * custom_parameters 原样带回（JSON，含 click_id）用于归因；金额单位为分。
 */
@Component
public class PddOrderClient {

    private static final ZoneId ZONE = ZoneId.of("Asia/Shanghai");
    private static final BigDecimal FEN = BigDecimal.valueOf(100);

    private final UnionHttpClient http;
    private final ObjectMapper mapper;
    private final String clientId;
    private final String clientSecret;
    private final String gateway;

    public PddOrderClient(UnionHttpClient http,
                          ObjectMapper mapper,
                          @Value("${app.sync.pdd.client-id:}") String clientId,
                          @Value("${app.sync.pdd.client-secret:}") String clientSecret,
                          @Value("${app.sync.pdd.gateway:https://gw-api.pinduoduo.com/api/router}") String gateway) {
        this.http = http;
        this.mapper = mapper;
        this.clientId = clientId;
        this.clientSecret = clientSecret;
        this.gateway = gateway;
    }

    public boolean enabled() {
        return clientId != null && !clientId.isBlank() && clientSecret != null && !clientSecret.isBlank();
    }

    public OrderPage queryOrders(LocalDateTime start, LocalDateTime end, int page, int pageSize) {
        Map<String, String> params = new LinkedHashMap<>();
        params.put("type", "pdd.ddk.order.list.increment.get");
        params.put("client_id", clientId);
        params.put("timestamp", String.valueOf(Instant.now().getEpochSecond()));
        params.put("data_type", "JSON");
        params.put("start_update_time", String.valueOf(start.atZone(ZONE).toEpochSecond()));
        params.put("end_update_time", String.valueOf(end.atZone(ZONE).toEpochSecond()));
        params.put("page", String.valueOf(page));
        params.put("page_size", String.valueOf(pageSize));
        params.put("sign", UnionSigner.sign(clientSecret, params));

        JsonNode root;
        try {
            root = mapper.readTree(http.postForm(gateway, params));
        } catch (com.fasterxml.jackson.core.JsonProcessingException e) {
            throw new IllegalStateException("拼多多网关响应解析失败", e);
        }
        if (root.has("error_response")) {
            JsonNode error = root.path("error_response");
            throw new IllegalStateException("拼多多订单查询失败：" + error.path("error_msg").asText("")
                    + " " + error.path("sub_msg").asText(""));
        }
        JsonNode response = root.path("order_list_increment_get_response");
        List<RemoteOrder> orders = new ArrayList<>();
        for (JsonNode row : response.path("order_list")) {
            orders.add(toOrder(row));
        }
        long total = response.path("total_count").asLong(orders.size());
        boolean hasMore = (long) page * pageSize < total;
        return new OrderPage(orders, hasMore);
    }

    private RemoteOrder toOrder(JsonNode row) {
        // order_status：0 已支付 / 1 已成团 / 2 确认收货 / 3 审核成功 / 5 已结算，其余无效
        int orderStatus = row.path("order_status").asInt(-1);
        String status = switch (orderStatus) {
            case 0, 1 -> "PENDING";
            case 2, 3 -> "CONFIRMED";
            case 5 -> "SETTLED";
            default -> "INVALID";
        };
        BigDecimal goodsPrice = BigDecimal.valueOf(row.path("goods_price").asLong(0));
        long quantity = row.path("goods_quantity").asLong(1);
        BigDecimal orderAmount = goodsPrice.multiply(BigDecimal.valueOf(quantity))
                .divide(FEN, 2, RoundingMode.HALF_UP);
        BigDecimal commission = BigDecimal.valueOf(row.path("promotion_amount").asLong(0))
                .divide(FEN, 2, RoundingMode.HALF_UP);
        return new RemoteOrder(row.path("order_sn").asText(""),
                extractClickId(row.path("custom_parameters").asText(null)),
                row.path("goods_name").asText(null),
                orderAmount, commission, status,
                epoch(row.path("order_create_time").asLong(0)),
                "PENDING".equals(status) || "INVALID".equals(status)
                        ? null : epoch(row.path("order_verify_time").asLong(0)),
                "SETTLED".equals(status) ? epoch(row.path("order_settle_time").asLong(0)) : null);
    }

    /** custom_parameters 为转链时透传的 JSON：{"click_id":"clk_xxx"} */
    private String extractClickId(String customParameters) {
        if (customParameters == null || customParameters.isBlank()) {
            return null;
        }
        try {
            JsonNode node = mapper.readTree(customParameters);
            String clickId = node.path("click_id").asText(null);
            return clickId == null || clickId.isBlank() ? null : clickId;
        } catch (com.fasterxml.jackson.core.JsonProcessingException e) {
            // 非 JSON 时按裸 clickId 兜底
            return customParameters.startsWith("clk_") ? customParameters : null;
        }
    }

    private LocalDateTime epoch(long seconds) {
        return seconds <= 0 ? null : LocalDateTime.ofInstant(Instant.ofEpochSecond(seconds), ZONE);
    }

    public record OrderPage(List<RemoteOrder> orders, boolean hasMore) {
    }
}