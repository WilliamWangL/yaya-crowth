package com.yaya.growth.product.affiliate;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 拼多多多多进宝客户端：pdd.ddk.goods.promotion.url.generate 转链。
 * custom_parameters 为官方透传归因参数，订单增量查询接口会原样返回；
 * generate_we_app=true 时返回 we_app_info 小程序跳转目标。
 */
@Component
public class PddDdkClient {

    private final UnionHttpClient http;
    private final ObjectMapper mapper;
    private final String clientId;
    private final String clientSecret;
    private final String pId;
    private final String gateway;

    public PddDdkClient(UnionHttpClient http,
                        ObjectMapper mapper,
                        @Value("${app.affiliate.pdd.client-id:}") String clientId,
                        @Value("${app.affiliate.pdd.client-secret:}") String clientSecret,
                        @Value("${app.affiliate.pdd.p-id:}") String pId,
                        @Value("${app.affiliate.pdd.gateway:https://gw-api.pinduoduo.com/api/router}") String gateway) {
        this.http = http;
        this.mapper = mapper;
        this.clientId = clientId;
        this.clientSecret = clientSecret;
        this.pId = pId;
        this.gateway = gateway;
    }

    public boolean enabled() {
        return clientId != null && !clientId.isBlank()
                && clientSecret != null && !clientSecret.isBlank()
                && pId != null && !pId.isBlank();
    }

    public PddPromotion promotion(String goodsSign, String customParameters) {
        if (!enabled()) {
            throw new IllegalStateException("多多进宝密钥或推广位未配置");
        }
        if (goodsSign == null || goodsSign.isBlank()) {
            throw new IllegalStateException("商品缺少拼多多 goods_sign，无法转链");
        }
        Map<String, String> params = new LinkedHashMap<>();
        params.put("type", "pdd.ddk.goods.promotion.url.generate");
        params.put("client_id", clientId);
        params.put("timestamp", String.valueOf(Instant.now().getEpochSecond()));
        params.put("data_type", "JSON");
        params.put("p_id", pId);
        params.put("goods_sign_list", writeJson(List.of(goodsSign.trim())));
        params.put("custom_parameters", customParameters);
        params.put("generate_we_app", "true");
        params.put("sign", UnionSigner.sign(clientSecret, params));

        JsonNode root;
        try {
            root = mapper.readTree(http.postForm(gateway, params));
        } catch (com.fasterxml.jackson.core.JsonProcessingException e) {
            throw new IllegalStateException("拼多多网关响应解析失败", e);
        }
        if (root.has("error_response")) {
            JsonNode error = root.path("error_response");
            throw new IllegalStateException("拼多多转链失败：" + error.path("error_msg").asText("")
                    + " " + error.path("sub_msg").asText(""));
        }
        JsonNode list = root.path("goods_promotion_url_generate_response").path("goods_promotion_url_list");
        if (!list.isArray() || list.isEmpty()) {
            throw new IllegalStateException("拼多多转链结果为空");
        }
        JsonNode first = list.get(0);
        JsonNode weApp = first.path("we_app_info");
        String url = first.path("mobile_url").asText(first.path("url").asText(""));
        if (url.isBlank()) {
            throw new IllegalStateException("拼多多转链结果为空");
        }
        return new PddPromotion(url,
                weApp.path("app_id").asText(null),
                weApp.path("page_path").asText(null));
    }

    private String writeJson(Object value) {
        try {
            return mapper.writeValueAsString(value);
        } catch (com.fasterxml.jackson.core.JsonProcessingException e) {
            throw new IllegalStateException("请求参数序列化失败", e);
        }
    }

    public record PddPromotion(String url, String weAppId, String weAppPath) {
    }
}