package com.yaya.growth.product.affiliate;

/**
 * 一次点击对应的推广落地信息。
 */
public record PromotionLink(String redirectUrl, String copyText, String trackingType,
                            String trackingValue, String miniAppId, String miniPath) {
}
