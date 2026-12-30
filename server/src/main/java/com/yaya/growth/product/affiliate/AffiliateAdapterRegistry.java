package com.yaya.growth.product.affiliate;

import com.yaya.growth.common.BizException;
import com.yaya.growth.common.ErrorCode;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Component
public class AffiliateAdapterRegistry {

    private final Map<String, AffiliateAdapter> adapters;

    public AffiliateAdapterRegistry(List<AffiliateAdapter> adapters) {
        this.adapters = adapters.stream()
                .collect(Collectors.toMap(adapter -> adapter.platformCode().toUpperCase(),
                        Function.identity(), (first, ignored) -> first));
    }

    public AffiliateAdapter require(String platformCode) {
        AffiliateAdapter adapter = adapters.get(platformCode == null ? "" : platformCode.toUpperCase());
        if (adapter == null) {
            throw new BizException(ErrorCode.THIRD_PARTY, "暂不支持该联盟平台转链");
        }
        return adapter;
    }
}
