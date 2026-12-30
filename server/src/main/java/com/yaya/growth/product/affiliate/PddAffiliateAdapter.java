package com.yaya.growth.product.affiliate;

import com.yaya.growth.product.AffiliateClick;
import com.yaya.growth.product.ProductInfo;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * 拼多多多多进宝转链：
 * - live 且已配置密钥：调用 pdd.ddk.goods.promotion.url.generate，
 *   优先使用返回的 we_app_info 作为小程序跳转目标；
 * - live 但密钥缺失：回退 mock 占位链接（便于未开通联盟时演示）；
 * - mock：用 custom_parameters 模拟官方转链参数。
 */
@Component
public class PddAffiliateAdapter implements AffiliateAdapter {

    private static final Logger log = LoggerFactory.getLogger(PddAffiliateAdapter.class);

    private final MiniProgramLinkResolver miniProgramResolver;
    private final PddDdkClient pddDdkClient;
    private final String redirectBase;
    private final boolean liveMode;

    public PddAffiliateAdapter(MiniProgramLinkResolver miniProgramResolver,
                               PddDdkClient pddDdkClient,
                               @Value("${app.affiliate.demo-redirect-base}") String redirectBase,
                               @Value("${app.affiliate.mode:mock}") String mode) {
        this.miniProgramResolver = miniProgramResolver;
        this.pddDdkClient = pddDdkClient;
        this.redirectBase = redirectBase;
        this.liveMode = "live".equalsIgnoreCase(mode);
    }

    @Override
    public String platformCode() {
        return "PDD";
    }

    @Override
    public PromotionLink generate(ProductInfo product, AffiliateClick click) {
        String trackingValue = "{\"click_id\":\"" + click.getClickId() + "\"}";
        String redirectUrl;
        MiniProgramTarget target;
        if (liveMode && pddDdkClient.enabled()) {
            PddDdkClient.PddPromotion promotion = pddDdkClient.promotion(
                    product.getExternalId(), trackingValue);
            redirectUrl = promotion.url();
            // 官方返回的小程序目标优先，缺失时回退本地配置模板
            target = promotion.weAppId() != null && !promotion.weAppId().isBlank()
                    && promotion.weAppPath() != null && !promotion.weAppPath().isBlank()
                    ? new MiniProgramTarget(promotion.weAppId(), promotion.weAppPath())
                    : miniProgramResolver.resolve(platformCode(), product, click, redirectUrl, trackingValue);
        } else {
            if (liveMode) {
                log.warn("多多进宝 live 模式但密钥未配置，回退 mock 链接, productId={}", product.getId());
            }
            redirectUrl = redirectBase + "/pdd?product_id=" + product.getId()
                    + "&custom_parameters=" + MiniProgramLinkResolver.encode(trackingValue);
            target = miniProgramResolver.resolve(platformCode(), product, click, redirectUrl, trackingValue);
        }
        return new PromotionLink(redirectUrl, redirectUrl, "PDD_CUSTOM_PARAMETERS", trackingValue,
                target == null ? null : target.appId(),
                target == null ? null : target.path());
    }
}