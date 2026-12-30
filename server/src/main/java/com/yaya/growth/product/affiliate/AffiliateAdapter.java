package com.yaya.growth.product.affiliate;

import com.yaya.growth.product.AffiliateClick;
import com.yaya.growth.product.ProductInfo;

/**
 * 联盟平台转链适配器。
 *
 * <p>mock 模式返回带 tracking 参数的占位链接；接入真实联盟后由各平台实现调用
 * 官方转链接口（如拼多多 custom_parameters、京东 subUnionId），返回真实推广链接
 * 与小程序跳转目标。</p>
 */
public interface AffiliateAdapter {

    String platformCode();

    PromotionLink generate(ProductInfo product, AffiliateClick click);
}
