package com.yaya.growth.product.affiliate;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 京东联盟开放平台客户端：jd.union.open.promotion.common.get 转链。
 * subUnionId 为官方支持的自定义归因位，订单行查询接口会原样返回。
 */
@Component
public class JdUnionClient {

    private static final DateTimeFormatter TIMESTAMP = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final ZoneId ZONE = ZoneId.of("Asia/Shanghai");

    private final UnionHttpClient http;
    private final ObjectMapper mapper;
    private final String appKey;
    private final String secretKey;
    private final String gateway;

    public JdUnionClient(UnionHttpClient http,
                         ObjectMapper mapper,
                         @Value("${app.affiliate.jd.app-key:}") String appKey,
                         @Value("${app.affiliate.jd.secret-key:}") String secretKey,
                         @Value("${app.affiliate.jd.gateway:https://api.jd.com/routerjson}") String gateway) {
        this.http = http;
        this.mapper = mapper;
        this.appKey = appKey;
        this.secretKey = secretKey;
        this.gateway = gateway;
    }

    public boolean enabled() {
        return appKey != null && !appKey.isBlank() && secretKey != null && !secretKey.isBlank();
    }

    /**
     * 生成推广链接：优先 skuId，其次商品（券）链接。
     */
    public JdPromotion promotion(String skuId, String couponUrl, String subUnionId) {
        if (!enabled()) {
            throw new IllegalStateException("京东联盟密钥未配置");
        }
        Map<String, Object> goodsReq = new LinkedHashMap<>();
        if (skuId != null && !skuId.isBlank()) {
            goodsReq.put("skuIds", List.of(skuId.trim()));
        } else if (couponUrl != null && !couponUrl.isBlank()) {
            goodsReq.put("couponUrl", couponUrl.trim());
        } else {
            throw new IllegalStateException("商品缺少京东 skuId 或商品链接，无法转链");
        }
        goodsReq.put("subUnionId", subUnionId);

        Map<String, String> params = new LinkedHashMap<>();
        params.put("method", "jd.union.open.promotion.common.get");
        params.put("app_key", appKey);
        params.put("format", "json");
        params.put("v", "1.0");
        params.put("sign_method", "md5");
        params.put("timestamp", LocalDateTime.now(ZONE).format(TIMESTAMP));
        params.put("param_json", writeJson(Map.of("goodsReqDTO", goodsReq)));
        params.put("sign", UnionSigner.sign(secretKey, params));

        JsonNode result = parseResult(http.postForm(gateway, params),
                "jd_union_open_promotion_common_get_responce");
        if (result.path("code").asInt() != 200) {
            throw new IllegalStateException("京东转链失败：" + result.path("message").asText("未知错误"));
        }
        JsonNode data = result.path("data");
        String clickUrl = data.path("clickURL").asText("");
        String shortUrl = data.path("shortURL").asText("");
        if (clickUrl.isBlank() && shortUrl.isBlank()) {
            throw new IllegalStateException("京东转链结果为空");
        }
        return new JdPromotion(clickUrl.isBlank() ? shortUrl : clickUrl, shortUrl);
    }

    /**
     * 网关响应外层 code 为字符串 "0"，业务结果在 result 字段（可能是 JSON 字符串）。
     */
    private JsonNode parseResult(String body, String responseKey) {
        try {
            JsonNode root = mapper.readTree(body);
            if (root.has("error_response")) {
                JsonNode error = root.path("error_response");
                throw new IllegalStateException("京东网关错误：" + error.path("code").asText()
                        + " " + error.path("zh_desc").asText(""));
            }
            JsonNode result = root.path(responseKey).path("result");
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

    public record JdPromotion(String clickUrl, String shortUrl) {
    }
}