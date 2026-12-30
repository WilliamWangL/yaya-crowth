package com.yaya.growth.admin;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.yaya.growth.audit.AuditService;
import com.yaya.growth.common.BizException;
import com.yaya.growth.common.PageResult;
import com.yaya.growth.product.AffiliatePlatform;
import com.yaya.growth.product.ProductInfo;
import com.yaya.growth.product.mapper.AffiliatePlatformMapper;
import com.yaya.growth.product.mapper.ProductInfoMapper;
import com.yaya.growth.security.CurrentAdmin;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class AdminCatalogService {

    private static final Set<String> STATUSES = Set.of("ON_SHELF", "OFF_SHELF", "PENDING_REVIEW", "INVALID");

    private final ProductInfoMapper productMapper;
    private final AffiliatePlatformMapper platformMapper;
    private final AuditService auditService;

    public AdminCatalogService(ProductInfoMapper productMapper,
                               AffiliatePlatformMapper platformMapper,
                               AuditService auditService) {
        this.productMapper = productMapper;
        this.platformMapper = platformMapper;
        this.auditService = auditService;
    }

    public PageResult<ProductRow> list(String platformCode, String status, String q, int page, int pageSize) {
        Map<Long, AffiliatePlatform> platforms = platformMapper.selectList(null).stream()
                .collect(Collectors.toMap(AffiliatePlatform::getId, Function.identity()));
        var query = Wrappers.<ProductInfo>lambdaQuery()
                .orderByDesc(ProductInfo::getUpdatedAt)
                .orderByDesc(ProductInfo::getId);
        if (platformCode != null && !platformCode.isBlank() && !"ALL".equalsIgnoreCase(platformCode)) {
            AffiliatePlatform platform = platformMapper.selectOne(Wrappers.<AffiliatePlatform>lambdaQuery()
                    .eq(AffiliatePlatform::getCode, platformCode.trim().toUpperCase()));
            if (platform == null) {
                return PageResult.of(List.of(), page, pageSize, 0);
            }
            query.eq(ProductInfo::getPlatformId, platform.getId());
        }
        if (status != null && !status.isBlank() && !"ALL".equalsIgnoreCase(status)) {
            query.eq(ProductInfo::getStatus, status.trim().toUpperCase());
        }
        if (q != null && !q.isBlank()) {
            query.like(ProductInfo::getTitle, q.trim());
        }
        IPage<ProductInfo> result = productMapper.selectPage(new Page<>(page, pageSize), query);
        List<ProductRow> rows = result.getRecords().stream()
                .map(product -> toRow(product, platforms.get(product.getPlatformId())))
                .toList();
        return PageResult.of(rows, result.getCurrent(), result.getSize(), result.getTotal());
    }

    public List<AffiliatePlatform> platforms() {
        return platformMapper.selectList(Wrappers.<AffiliatePlatform>lambdaQuery()
                .orderByAsc(AffiliatePlatform::getId));
    }

    @Transactional
    public ProductRow updateStatus(long productId, String status) {
        String normalized = status == null ? "" : status.trim().toUpperCase();
        if (!Set.of("ON_SHELF", "OFF_SHELF").contains(normalized)) {
            throw BizException.badRequest("商品状态仅支持上架或下架");
        }
        ProductInfo product = requireProduct(productId);
        product.setStatus(normalized);
        productMapper.updateById(product);
        auditService.record(CurrentAdmin.id(), "PRODUCT_STATUS", "product_info", String.valueOf(productId),
                "status=" + normalized);
        return toRow(product, platformMapper.selectById(product.getPlatformId()));
    }

    @Transactional
    public ProductRow create(ProductRequest request) {
        AffiliatePlatform platform = requirePlatform(request.platformCode());
        if (request.title() == null || request.title().isBlank()) {
            throw BizException.badRequest("商品标题不能为空");
        }
        if (request.price() == null || request.price().compareTo(BigDecimal.ZERO) <= 0) {
            throw BizException.badRequest("商品价格需大于 0");
        }
        ProductInfo product = new ProductInfo();
        product.setPlatformId(platform.getId());
        applyRequest(product, request);
        product.setStatus("ON_SHELF");
        productMapper.insert(product);
        auditService.record(CurrentAdmin.id(), "PRODUCT_CREATE", "product_info",
                String.valueOf(product.getId()), "title=" + product.getTitle());
        return toRow(product, platform);
    }

    @Transactional
    public ProductRow update(long productId, ProductRequest request) {
        ProductInfo product = requireProduct(productId);
        AffiliatePlatform platform = requirePlatform(request.platformCode());
        if (request.title() == null || request.title().isBlank()) {
            throw BizException.badRequest("商品标题不能为空");
        }
        if (request.price() == null || request.price().compareTo(BigDecimal.ZERO) <= 0) {
            throw BizException.badRequest("商品价格需大于 0");
        }
        product.setPlatformId(platform.getId());
        applyRequest(product, request);
        if (request.status() != null && !request.status().isBlank()) {
            String normalized = request.status().trim().toUpperCase();
            if (!STATUSES.contains(normalized)) {
                throw BizException.badRequest("商品状态不合法");
            }
            product.setStatus(normalized);
        }
        productMapper.updateById(product);
        auditService.record(CurrentAdmin.id(), "PRODUCT_UPDATE", "product_info",
                String.valueOf(productId), "title=" + product.getTitle());
        return toRow(product, platform);
    }

    private void applyRequest(ProductInfo product, ProductRequest request) {
        product.setTitle(request.title().trim());
        product.setSubtitle(request.subtitle());
        product.setPrice(request.price().setScale(2, RoundingMode.HALF_UP));
        product.setOriginPrice(request.originPrice() == null ? null
                : request.originPrice().setScale(2, RoundingMode.HALF_UP));
        BigDecimal rate = request.commissionRatePercent() == null ? BigDecimal.ZERO
                : request.commissionRatePercent();
        if (rate.compareTo(BigDecimal.ZERO) < 0 || rate.compareTo(BigDecimal.valueOf(100)) > 0) {
            throw BizException.badRequest("佣金率需在 0–100% 之间");
        }
        product.setCommissionRate(rate.divide(BigDecimal.valueOf(100), 4, RoundingMode.HALF_UP));
        product.setCategory(request.category());
        product.setTags(request.tags() == null ? null : String.join(",", request.tags()));
        product.setExternalId(blankToNull(request.externalId()));
        product.setExternalUrl(blankToNull(request.externalUrl()));
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private ProductInfo requireProduct(long productId) {
        ProductInfo product = productMapper.selectById(productId);
        if (product == null) {
            throw BizException.notFound("商品不存在");
        }
        return product;
    }

    private AffiliatePlatform requirePlatform(String code) {
        AffiliatePlatform platform = platformMapper.selectOne(Wrappers.<AffiliatePlatform>lambdaQuery()
                .eq(AffiliatePlatform::getCode, code == null ? "" : code.trim().toUpperCase()));
        if (platform == null) {
            throw BizException.badRequest("联盟平台不存在");
        }
        return platform;
    }

    private ProductRow toRow(ProductInfo product, AffiliatePlatform platform) {
        BigDecimal rate = product.getCommissionRate() == null ? BigDecimal.ZERO : product.getCommissionRate();
        BigDecimal percent = rate.multiply(BigDecimal.valueOf(100)).setScale(2, RoundingMode.HALF_UP);
        return new ProductRow(product.getId(), product.getTitle(), product.getSubtitle(),
                platform == null ? null : platform.getCode(),
                platform == null ? null : platform.getName(),
                product.getPrice(), product.getOriginPrice(), percent, percent,
                product.getCategory(), splitTags(product.getTags()), product.getStatus(),
                product.getExternalId(), product.getExternalUrl(),
                product.getUpdatedAt(), product.getCreatedAt());
    }

    private List<String> splitTags(String tags) {
        if (tags == null || tags.isBlank()) {
            return List.of();
        }
        return Arrays.stream(tags.split(",")).map(String::trim).filter(s -> !s.isEmpty()).toList();
    }

    public record ProductRow(Long id, String title, String subtitle, String platformCode, String platformName,
                             BigDecimal price, BigDecimal originPrice, BigDecimal commissionRatePercent,
                             BigDecimal rebateRatePercent, String category, List<String> tags, String status,
                             String externalId, String externalUrl,
                             java.time.LocalDateTime updatedAt, java.time.LocalDateTime createdAt) {
    }

    public record ProductRequest(String platformCode, String title, String subtitle, BigDecimal price,
                                 BigDecimal originPrice, BigDecimal commissionRatePercent, String category,
                                 List<String> tags, String status, String externalId, String externalUrl) {
    }
}
