package com.yaya.growth.product.affiliate;

import com.yaya.growth.product.AffiliateClick;
import com.yaya.growth.product.ProductInfo;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

/**
 * 淘宝客：微信内无法直接打开淘宝链接，也不支持任意自定义参数，
 * 只能按 adzone_id / relation_id 归因；mock 模式生成带推广位的占位链接。
 */
@Component
public class TaobaoAffiliateAdapter implements AffiliateAdapter {

    private final MiniProgramLinkResolver miniProgramResolver;
    private final Environment environment;
    private final String redirectBase;

    public TaobaoAffiliateAdapter(MiniProgramLinkResolver miniProgramResolver,
                                  Environment environment,
                                  @Value("${app.affiliate.demo-redirect-base}") String redirectBase) {
        this.miniProgramResolver = miniProgramResolver;
        this.environment = environment;
        this.redirectBase = redirectBase;
    }

    @Override
    public String platformCode() {
        return "TAOBAO";
    }

    @Override
    public PromotionLink generate(ProductInfo product, AffiliateClick click) {
        String adzoneId = environment.getProperty("app.affiliate.taobao.adzone-id", "");
        String relationId = environment.getProperty("app.affiliate.taobao.relation-id", "0");
        String redirectUrl = redirectBase + "/taobao?product_id=" + product.getId()
                + "&adzone_id=" + adzoneId + "&relation_id=" + relationId;
        MiniProgramTarget target = miniProgramResolver.resolve(platformCode(), product, click,
                redirectUrl, adzoneId);
        return new PromotionLink(redirectUrl, redirectUrl, "TB_ADZONE", adzoneId,
                target == null ? null : target.appId(),
                target == null ? null : target.path());
    }
}
