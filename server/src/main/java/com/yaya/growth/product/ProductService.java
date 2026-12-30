package com.yaya.growth.product;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.yaya.growth.common.BizException;
import com.yaya.growth.common.PageResult;
import com.yaya.growth.product.affiliate.AffiliateAdapter;
import com.yaya.growth.product.affiliate.AffiliateAdapterRegistry;
import com.yaya.growth.product.affiliate.PromotionLink;
import com.yaya.growth.product.mapper.AffiliateClickMapper;
import com.yaya.growth.product.mapper.AffiliatePlatformMapper;
import com.yaya.growth.product.mapper.ProductInfoMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

@Service
public class ProductService {

    private static final Logger log = LoggerFactory.getLogger(ProductService.class);
    private static final String DISCLOSURE = "通过本链接购买，我们可能获得平台佣金；返利金额以联盟结算为准，预计 30 天内到账。";

    private final ProductInfoMapper productMapper;
    private final AffiliatePlatformMapper platformMapper;
    private final AffiliateClickMapper clickMapper;
    private final AffiliateAdapterRegistry adapterRegistry;
    private final int attributionWindowHours;
    private final String trackBaseUrl;

    public ProductService(ProductInfoMapper productMapper,
                          AffiliatePlatformMapper platformMapper,
                          AffiliateClickMapper clickMapper,
                          AffiliateAdapterRegistry adapterRegistry,
                          @Value("${app.affiliate.attribution-window-hours:24}") int attributionWindowHours,
                          @Value("${app.web.public-base-url:http://localhost:18090}") String trackBaseUrl) {
        this.productMapper = productMapper;
        this.platformMapper = platformMapper;
        this.clickMapper = clickMapper;
        this.adapterRegistry = adapterRegistry;
        this.attributionWindowHours = attributionWindowHours;
        this.trackBaseUrl = trackBaseUrl.endsWith("/")
                ? trackBaseUrl.substring(0, trackBaseUrl.length() - 1) : trackBaseUrl;
    }

    public PageResult<ProductCard> list(String platformCode, String q, int page, int pageSize) {
        var query = Wrappers.<ProductInfo>lambdaQuery()
                .eq(ProductInfo::getStatus, "ON_SHELF")
                .orderByAsc(ProductInfo::getId);
        if (platformCode != null && !platformCode.isBlank() && !"ALL".equalsIgnoreCase(platformCode)) {
            AffiliatePlatform platform = platformMapper.selectOne(Wrappers.<AffiliatePlatform>lambdaQuery()
                    .eq(AffiliatePlatform::getCode, platformCode.trim().toUpperCase()));
            if (platform == null) {
                return PageResult.<ProductCard>of(List.of(), page, pageSize, 0);
            }
            query.eq(ProductInfo::getPlatformId, platform.getId());
        }
        if (q != null && !q.isBlank()) {
            query.like(ProductInfo::getTitle, q.trim());
        }
        IPage<ProductInfo> result = productMapper.selectPage(new Page<>(page, pageSize), query);
        List<ProductCard> cards = result.getRecords().stream().map(this::toCard).toList();
        return PageResult.of(cards, result.getCurrent(), result.getSize(), result.getTotal());
    }

    public ProductCard detail(long productId) {
        ProductInfo product = requireProduct(productId);
        return toCard(product);
    }

    @Transactional
    public Promotion promotionClick(long userId, long productId, String source, String scene,
                                    String clientRequestId) {
        ProductInfo product = requireProduct(productId);
        AffiliatePlatform platform = requirePlatform(product.getPlatformId());

        AffiliateClick click = null;
        String requestId = clientRequestId == null || clientRequestId.isBlank()
                ? null : clientRequestId.trim();
        if (requestId != null) {
            click = clickMapper.selectOne(Wrappers.<AffiliateClick>lambdaQuery()
                    .eq(AffiliateClick::getUserId, userId)
                    .eq(AffiliateClick::getClientRequestId, requestId)
                    .last("LIMIT 1"));
            if (click != null && "READY".equals(click.getStatus())) {
                return toPromotion(click, platform);
            }
        }

        if (click == null) {
            click = new AffiliateClick();
            click.setClickId("clk_" + UUID.randomUUID().toString().replace("-", "").substring(0, 24));
            click.setUserId(userId);
            click.setProductId(productId);
            click.setPlatformId(product.getPlatformId());
            click.setSource(source);
            click.setScene(scene);
            click.setClientRequestId(requestId);
            click.setStatus("CREATED");
            click.setRedirectUrl("");
            click.setExpiresAt(LocalDateTime.now().plusHours(attributionWindowHours));
            clickMapper.insert(click);
        } else {
            // 同一请求编号的重试：复用点击，重新转链
            click.setStatus("CREATED");
            click.setErrorMsg(null);
            clickMapper.updateById(click);
        }

        try {
            AffiliateAdapter adapter = adapterRegistry.require(platform.getCode());
            PromotionLink link = adapter.generate(product, click);
            if (link == null || link.redirectUrl() == null || link.redirectUrl().isBlank()) {
                throw new IllegalStateException("转链结果为空");
            }
            click.setRedirectUrl(link.redirectUrl());
            click.setCopyText(link.copyText() == null ? link.redirectUrl() : link.copyText());
            click.setTrackingType(link.trackingType());
            click.setTrackingValue(link.trackingValue());
            click.setMiniAppId(link.miniAppId());
            click.setMiniPath(link.miniPath());
            click.setJumpType(link.miniAppId() == null || link.miniAppId().isBlank()
                    ? "H5" : "MINI_PROGRAM");
            click.setStatus("READY");
            click.setErrorMsg(null);
        } catch (RuntimeException e) {
            click.setStatus("FAILED");
            click.setJumpType(null);
            String message = e.getMessage() == null ? "转链失败" : e.getMessage();
            click.setErrorMsg(message.substring(0, Math.min(250, message.length())));
            log.warn("promotion link generate failed, clickId={}, platform={}",
                    click.getClickId(), platform.getCode(), e);
        }
        clickMapper.updateById(click);
        return toPromotion(click, platform);
    }

    private Promotion toPromotion(AffiliateClick click, AffiliatePlatform platform) {
        MiniProgram miniProgram = null;
        if (click.getMiniAppId() != null && !click.getMiniAppId().isBlank()
                && click.getMiniPath() != null && !click.getMiniPath().isBlank()) {
            miniProgram = new MiniProgram(click.getMiniAppId(), click.getMiniPath());
        }
        String copyText = click.getCopyText() == null ? click.getRedirectUrl() : click.getCopyText();
        // Web 端不直接跳到联盟域名，而是经 /go/{clickId} 302 中转，便于统计与后续链接治理
        String jumpUrl = trackBaseUrl + "/go/" + click.getClickId();
        return new Promotion(click.getClickId(), platform.getCode(), click.getRedirectUrl(),
                copyText, jumpUrl, miniProgram, click.getExpiresAt(), DISCLOSURE, click.getStatus());
    }

    private ProductInfo requireProduct(long productId) {
        ProductInfo product = productMapper.selectById(productId);
        if (product == null || !"ON_SHELF".equals(product.getStatus())) {
            throw BizException.notFound("商品不存在或已下架");
        }
        return product;
    }

    private AffiliatePlatform requirePlatform(long platformId) {
        AffiliatePlatform platform = platformMapper.selectById(platformId);
        if (platform == null) {
            throw new BizException(com.yaya.growth.common.ErrorCode.THIRD_PARTY, "联盟平台配置缺失");
        }
        return platform;
    }

    private ProductCard toCard(ProductInfo product) {
        AffiliatePlatform platform = platformMapper.selectById(product.getPlatformId());
        BigDecimal rate = product.getCommissionRate() == null ? BigDecimal.ZERO : product.getCommissionRate();
        BigDecimal commission = product.getPrice() == null ? BigDecimal.ZERO
                : product.getPrice().multiply(rate).setScale(2, RoundingMode.HALF_UP);
        return new ProductCard(product.getId(),
                platform == null ? null : platform.getCode(),
                platform == null ? null : platform.getName(),
                product.getTitle(), product.getSubtitle(), product.getImageUrl(),
                product.getPrice(), product.getOriginPrice(),
                rate.multiply(BigDecimal.valueOf(100)).setScale(2, RoundingMode.HALF_UP),
                commission, product.getCategory(), splitTags(product.getTags()));
    }

    private List<String> splitTags(String tags) {
        if (tags == null || tags.isBlank()) {
            return List.of();
        }
        return Arrays.stream(tags.split(",")).map(String::trim).filter(s -> !s.isEmpty()).toList();
    }

    public record ProductCard(Long id, String platformCode, String platformName, String title, String subtitle,
                              String imageUrl, BigDecimal price, BigDecimal originPrice,
                              BigDecimal commissionRatePercent, BigDecimal commissionAmount,
                              String category, List<String> tags) {
    }

    public record Promotion(String clickId, String platform, String redirectUrl, String copyText,
                            String jumpUrl, MiniProgram miniProgram, LocalDateTime expiresAt, String disclosure,
                            String status) {
    }

    public record MiniProgram(String appId, String path) {
    }
}
