package com.yaya.sync.job;

import com.yaya.sync.client.JdOrderClient;
import com.yaya.sync.client.PddOrderClient;
import com.yaya.sync.client.RemoteOrder;
import com.yaya.sync.entity.SyncState;
import com.yaya.sync.mapper.SyncStateMapper;
import com.yaya.sync.service.OrderSyncService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;

/**
 * 订单增量轮询：以「更新时间」为水位线，分片拉取。
 * - 每次从上次水位线回退 overlap 分钟重叠拉取，靠订单幂等 upsert 去重；
 * - 窗口结束时间距当前保留 lag 秒滞后，避免平台侧写入延迟漏单；
 * - 单个订单落库失败仅记日志，不阻断整批（重叠窗口可补救）。
 */
@Component
public class OrderSyncJob {

    private static final Logger log = LoggerFactory.getLogger(OrderSyncJob.class);
    private static final ZoneId ZONE = ZoneId.of("Asia/Shanghai");
    private static final int MAX_PAGES = 100;

    private final JdOrderClient jdClient;
    private final PddOrderClient pddClient;
    private final OrderSyncService syncService;
    private final SyncStateMapper stateMapper;
    private final int lookbackHours;
    private final int overlapMinutes;
    private final int lagSeconds;
    private final int jdWindowMinutes;
    private final int jdPageSize;
    private final int pddWindowMinutes;
    private final int pddPageSize;

    public OrderSyncJob(JdOrderClient jdClient,
                        PddOrderClient pddClient,
                        OrderSyncService syncService,
                        SyncStateMapper stateMapper,
                        @Value("${app.sync.lookback-hours:24}") int lookbackHours,
                        @Value("${app.sync.overlap-minutes:10}") int overlapMinutes,
                        @Value("${app.sync.lag-seconds:60}") int lagSeconds,
                        @Value("${app.sync.jd.window-minutes:5}") int jdWindowMinutes,
                        @Value("${app.sync.jd.page-size:100}") int jdPageSize,
                        @Value("${app.sync.pdd.window-minutes:30}") int pddWindowMinutes,
                        @Value("${app.sync.pdd.page-size:100}") int pddPageSize) {
        this.jdClient = jdClient;
        this.pddClient = pddClient;
        this.syncService = syncService;
        this.stateMapper = stateMapper;
        this.lookbackHours = lookbackHours;
        this.overlapMinutes = overlapMinutes;
        this.lagSeconds = lagSeconds;
        this.jdWindowMinutes = jdWindowMinutes;
        this.jdPageSize = jdPageSize;
        this.pddWindowMinutes = pddWindowMinutes;
        this.pddPageSize = pddPageSize;
    }

    @Scheduled(fixedDelayString = "${app.sync.fixed-delay-ms:300000}",
            initialDelayString = "${app.sync.initial-delay-ms:30000}")
    public void syncJd() {
        if (!jdClient.enabled()) {
            return;
        }
        run("JD", jdWindowMinutes, jdPageSize,
                (start, end, page) -> PageResult.from(jdClient.queryOrders(start, end, page, jdPageSize)));
    }

    @Scheduled(fixedDelayString = "${app.sync.fixed-delay-ms:300000}",
            initialDelayString = "${app.sync.initial-delay-ms:45000}")
    public void syncPdd() {
        if (!pddClient.enabled()) {
            return;
        }
        run("PDD", pddWindowMinutes, pddPageSize,
                (start, end, page) -> PageResult.from(pddClient.queryOrders(start, end, page, pddPageSize)));
    }

    private void run(String platformCode, int windowMinutes, int pageSize, PageFetcher fetcher) {
        LocalDateTime end = LocalDateTime.now(ZONE).minusSeconds(lagSeconds);
        SyncState state = stateMapper.selectById(platformCode);
        LocalDateTime start = state == null
                ? end.minusHours(lookbackHours)
                : state.getLastEnd().minusMinutes(overlapMinutes);
        if (!start.isBefore(end)) {
            return;
        }
        log.info("开始同步 {} 订单 [{}, {}]", platformCode, start, end);
        int total = 0;
        while (start.isBefore(end)) {
            LocalDateTime chunkEnd = start.plusMinutes(windowMinutes);
            if (chunkEnd.isAfter(end)) {
                chunkEnd = end;
            }
            total += syncChunk(platformCode, start, chunkEnd, pageSize, fetcher);
            saveState(platformCode, chunkEnd);
            start = chunkEnd;
        }
        log.info("完成同步 {} 订单，共 {} 行", platformCode, total);
    }

    private int syncChunk(String platformCode, LocalDateTime start, LocalDateTime end,
                          int pageSize, PageFetcher fetcher) {
        int count = 0;
        for (int page = 1; page <= MAX_PAGES; page++) {
            List<RemoteOrder> orders;
            boolean hasMore;
            try {
                var result = fetcher.fetch(start, end, page);
                orders = result.orders();
                hasMore = result.hasMore();
            } catch (RuntimeException e) {
                log.error("拉取 {} 订单失败 [{}, {}] page={}", platformCode, start, end, page, e);
                break;
            }
            for (RemoteOrder order : orders) {
                try {
                    syncService.apply(platformCode, order);
                    count++;
                } catch (RuntimeException e) {
                    log.error("订单落库失败 platform={}, orderNo={}",
                            platformCode, order.platformOrderId(), e);
                }
            }
            if (!hasMore || orders.size() < pageSize) {
                break;
            }
        }
        return count;
    }

    private void saveState(String platformCode, LocalDateTime lastEnd) {
        SyncState state = stateMapper.selectById(platformCode);
        if (state == null) {
            SyncState created = new SyncState();
            created.setPlatformCode(platformCode);
            created.setLastEnd(lastEnd);
            stateMapper.insert(created);
        } else {
            state.setLastEnd(lastEnd);
            stateMapper.updateById(state);
        }
    }

    @FunctionalInterface
    private interface PageFetcher {
        PageResult fetch(LocalDateTime start, LocalDateTime end, int page);
    }

    /** 统一两平台分页返回结构 */
    private record PageResult(List<RemoteOrder> orders, boolean hasMore) {
        static PageResult from(JdOrderClient.OrderPage page) {
            return new PageResult(page.orders(), page.hasMore());
        }

        static PageResult from(PddOrderClient.OrderPage page) {
            return new PageResult(page.orders(), page.hasMore());
        }
    }
}