package com.yaya.sync.client;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 平台无关的联盟订单行。
 *
 * @param trackingValue 归因参数：京东 subUnionId / 拼多多 custom_parameters 中的 click_id
 * @param status        统一状态：PENDING / CONFIRMED / SETTLED / INVALID
 */
public record RemoteOrder(String platformOrderId, String trackingValue, String title,
                          BigDecimal orderAmount, BigDecimal commissionAmount, String status,
                          LocalDateTime orderedAt, LocalDateTime confirmedAt, LocalDateTime settledAt) {
}