package com.yaya.growth.product.affiliate;

import com.yaya.growth.product.AffiliateClick;
import com.yaya.growth.product.ProductInfo;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

/**
 * 根据平台配置生成小程序跳转目标，路径模板支持转链结果占位符。
 */
@Component
public class MiniProgramLinkResolver {

    private final Environment environment;

    public MiniProgramLinkResolver(Environment environment) {
        this.environment = environment;
    }

    public MiniProgramTarget resolve(String platformCode, ProductInfo product, AffiliateClick click,
                                     String redirectUrl, String trackingValue) {
        String prefix = "app.affiliate.mini-programs." + platformCode.toLowerCase() + ".";
        String appId = environment.getProperty(prefix + "app-id", "");
        String template = environment.getProperty(prefix + "path-template", "");
        if (appId == null || appId.isBlank() || template == null || template.isBlank()) {
            return null;
        }
        String path = template
                .replace("{redirectUrl}", encode(redirectUrl))
                .replace("{trackingValue}", encode(trackingValue))
                .replace("{clickId}", encode(click.getClickId()))
                .replace("{productId}", String.valueOf(product.getId()))
                .replace("{title}", encode(product.getTitle()));
        return new MiniProgramTarget(appId.trim(), path);
    }

    public static String encode(String value) {
        return value == null ? "" : URLEncoder.encode(value, StandardCharsets.UTF_8).replace("+", "%20");
    }
}
