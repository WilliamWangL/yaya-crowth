package com.yaya.growth.product.affiliate;

import com.yaya.growth.product.AffiliateClick;
import com.yaya.growth.product.ProductInfo;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * 京东联盟转链：
 * - live 且已配置密钥：调用 jd.union.open.promotion.common.get，
 *   用返回的推广链接作为 spreadUrl 打开京东小程序；
 * - live 但密钥缺失：回退 mock 占位链接（便于未开通联盟时演示）；
 * - mock：用 subUnionId 模拟官方转链参数。
 */
@Component
public class JdAffiliateAdapter implements AffiliateAdapter {

    private static final Logger log = LoggerFactory.getLogger(JdAffiliateAdapter.class);

    private final MiniProgramLinkResolver miniProgramResolver;
    private final JdUnionClient jdUnionClient;
    private final String redirectBase;
    private final boolean liveMode;

    public JdAffiliateAdapter(MiniProgramLinkResolver miniProgramResolver,
                              JdUnionClient jdUnionClient,
                              @Value("${app.affiliate.demo-redirect-base}") String redirectBase,
                              @Value("${app.affiliate.mode:mock}") String mode) {
        this.miniProgramResolver = miniProgramResolver;
        this.jdUnionClient = jdUnionClient;
        this.redirectBase = redirectBase;
        this.liveMode = "live".equalsIgnoreCase(mode);
    }

    @Override
    public String platformCode() {
        return "JD";
    }

    @Override
    public PromotionLink generate(ProductInfo product, AffiliateClick click) {
        String trackingValue = click.getClickId();
        String redirectUrl;
        if (liveMode && jdUnionClient.enabled()) {
            JdUnionClient.JdPromotion promotion = jdUnionClient.promotion(
                    product.getExternalId(), product.getExternalUrl(), trackingValue);
            redirectUrl = promotion.clickUrl();
        } else {
            if (liveMode) {
                log.warn("京东联盟 live 模式但密钥未配置，回退 mock 链接, productId={}", product.getId());
            }
            redirectUrl = redirectBase + "/jd?product_id=" + product.getId()
                    + "&subUnionId=" + trackingValue;
        }
        MiniProgramTarget target = miniProgramResolver.resolve(platformCode(), product, click,
                redirectUrl, trackingValue);
        return new PromotionLink(redirectUrl, redirectUrl, "JD_SUB_UNION_ID", trackingValue,
                target == null ? null : target.appId(),
                target == null ? null : target.path());
    }
}